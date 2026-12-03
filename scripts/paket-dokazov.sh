#!/usr/bin/env bash
# Paket dokazov za odločitev človeka: pred mergem (način »pr«) ali pred izdajo (način »izdaja«).
# Pripravi ga cevovod, ne agent, ki je pisal kodo. Vsak razdelek ima oznako vira:
#   [izvedeno]       - cevovod je to dejansko pognal ali izračunal (git, testi, gradnja)
#   [trditev agenta] - presoja jezikovnega modela; preveri vzorčno, ne verjemi na slepo
#   [človek]         - kaj je pregledal človek
# Na vrhu so »Najprej poglej« - izjeme, ki zahtevajo pozornost.
# Uporaba: paket-dokazov.sh <mapa z artefakti> <pr|izdaja>
set -uo pipefail
ART="${1:-artefakti}"
NACIN="${2:-izdaja}"
OBCUTLJIVO='^(\.github/|scripts/)|(pom\.xml|package(-lock)?\.json)$|(SecurityConfig\.java|application\.properties)$|/model/|^(SPEC|AGENTS)\.md$'

if [ "$NACIN" = "pr" ]; then
  git fetch -q origin "${BAZA:-main}" 2>/dev/null || true
  OBSEG="origin/${BAZA:-main}...HEAD"
  PRS="${PR:-}"
  NASLOV="PR #${PR:-?}"
  POVRATEK="ni potreben (sprememba še ni v main)"
else
  PREJ=$(git describe --tags --abbrev=0 --match 'izdaja-*' HEAD 2>/dev/null || git rev-list --max-parents=0 HEAD | tail -1)
  OBSEG="${PREJ}..HEAD"
  PRS=$(git log --pretty='%s %b' "$OBSEG" | grep -oE '#[0-9]+' | tr -d '#' | sort -un)
  NASLOV="izdaja \`${GITHUB_SHA::7}\`"
  POVRATEK="ponovni deploy oznake \`${PREJ}\`"
fi

spremembe=$(git diff --name-only "$OBSEG")
stevilo=$(echo "$spremembe" | grep -c . || true)
obcutljive=$(echo "$spremembe" | grep -E "$OBCUTLJIVO" || true)
izjeme=()

# --- rezultati cevovoda ---
cevovod=""
if [ -n "${REZULTATI:-}" ]; then
  while IFS=$'\t' read -r job rezultat; do
    znak="✓"; [ "$rezultat" = "success" ] || znak="✗"
    [ "$rezultat" = "skipped" ] && znak="–"
    cevovod+="- ${znak} ${job}: ${rezultat}"$'\n'
    [ "$rezultat" = "failure" ] && izjeme+=("Faza **${job}** ni uspela.")
  done < <(echo "$REZULTATI" | jq -r 'to_entries[] | "\(.key)\t\(.value.result)"')
fi
testi=$(python3 scripts/povzetek-testov.py "$ART/porocila-enotski-testi/surefire-reports" "Enotski testi" 2>/dev/null | head -1)
pokritost=""
[ -f "$ART/porocila-enotski-testi/site/jacoco/jacoco.xml" ] && \
  pokritost=$(python3 scripts/pokritost.py "$ART/porocila-enotski-testi/site/jacoco/jacoco.xml" 70 | head -1)
funkcijski=""
[ -f "$ART/funkcijski-testi/e2e/rezultati/povzetek.md" ] && funkcijski=$(head -1 "$ART/funkcijski-testi/e2e/rezultati/povzetek.md")

# --- presoja agenta in človeški pregled ---
agent=""; clovek=""
for pr in $PRS; do
  podatki=$(gh pr view "$pr" --json author,reviews,comments,labels 2>/dev/null) || continue
  skladnost=$(echo "$podatki" | jq -r '[(.comments[], .reviews[]) | select(.body | contains("## 🤖 Agentni pregled"))] | last | .body // empty')
  oznake=$(echo "$podatki" | jq -r '[.labels[].name] | join(", ")')
  if [ -n "$skladnost" ]; then
    agent+="PR #${pr} (oznake: ${oznake:-brez})"$'\n\n'
    agent+="$(echo "$skladnost" | sed -n '/^|/p')"$'\n\n'
    if echo "$skladnost" | grep -qE '✗|NEPREVERJENO'; then
      izjeme+=("Pregled skladnosti ima **✗ ali NEPREVERJENO** (PR #${pr}).")
    fi
  else
    agent+="PR #${pr}: pregleda skladnosti **ni** (še teče ali ni nastavljen)."$'\n'
    izjeme+=("Pregleda skladnosti za PR #${pr} ni.")
  fi
  odobritve=$(echo "$podatki" | jq -r '[.reviews[] | select(.state=="APPROVED") | .author.login] | unique | join(", ")')
  clovek+="- PR #${pr}: avtor $(echo "$podatki" | jq -r .author.login), človeški pregled kode: ${odobritve:-**nihče**}"$'\n'
done
[ -n "$obcutljive" ] && izjeme+=("Občutljive spremembe: $(echo "$obcutljive" | sed 's/^/`/; s/$/`/' | paste -sd, - | sed 's/,/, /g').")
[ "$stevilo" -gt 20 ] && izjeme+=("Velika sprememba: ${stevilo} datotek.")

# --- izpis ---
echo "<!-- paket-dokazov -->"
echo "## 📦 Paket dokazov · ${NASLOV}"
echo
echo "### Najprej poglej"
if [ ${#izjeme[@]} -eq 0 ]; then
  echo "Ni izjem. To ne pomeni, da je vse prav - pomeni, da pravila niso našla ničesar."
else
  for i in "${izjeme[@]}"; do echo "- ⚠️ $i"; done
fi
echo
echo "### Kaj se spreminja \`[izvedeno]\`"
echo "${stevilo} datotek. Commiti:"
git log --no-merges --pretty='- %s (%an)' "$OBSEG" | head -20
echo
echo "### Rezultati cevovoda \`[izvedeno]\`"
[ -n "$cevovod" ] && echo -n "$cevovod"
[ -n "$testi" ] && echo "- $testi" | sed 's/### //'
[ -n "$pokritost" ] && echo "- $pokritost" | sed 's/### //'
[ -n "$funkcijski" ] && echo "- $funkcijski" | sed 's/### //'
echo
echo "### Presoja agenta \`[trditev agenta]\`"
echo "_Jezikovni model se lahko zmoti. Preveri vsaj eno ✓ trditev (vzorčno) in vsako ✗._"
echo
echo -n "${agent:-Ni podatkov.}"
echo
echo "### Človeški pregled \`[človek]\`"
echo -n "${clovek:-- ni podatkov}"
echo
echo "### Povratek"
echo "${POVRATEK}"
