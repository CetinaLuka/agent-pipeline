#!/usr/bin/env bash
# Paket dokazov za odločitev »Odobri«: pripravi ga cevovod, ne agent, ki je pisal kodo.
# Uporaba: paket-dokazov.sh <mapa z artefakti cevovoda>
set -uo pipefail
ART="${1:-artefakti}"
PREJ=$(git describe --tags --abbrev=0 --match 'izdaja-*' HEAD 2>/dev/null || git rev-list --max-parents=0 HEAD | tail -1)
OBSEG="${PREJ}..HEAD"

echo "## Paket dokazov · \`${GITHUB_SHA::7}\`"
echo
echo "Primerjava s prejšnjo izdajo: \`${PREJ}\` (to je tudi točka za povratek)."

echo; echo "### Kaj se spreminja"
git log --no-merges --pretty='- %s (%an)' "$OBSEG" | head -30
PRS=$(git log --pretty='%s %b' "$OBSEG" | grep -oE '#[0-9]+' | tr -d '#' | sort -un)

echo; echo "### Občutljive spremembe"
spremembe=$(git diff --name-only "$OBSEG")
oznaci() {
  local ime="$1" vzorec="$2" najdeno
  najdeno=$(echo "$spremembe" | grep -E "$vzorec" || true)
  if [ -n "$najdeno" ]; then
    echo "- ⚠️ **${ime}:** $(echo "$najdeno" | sed 's/^/`/; s/$/`/' | paste -sd, - | sed 's/,/, /g')"
  else
    echo "- ✓ ${ime}: brez sprememb"
  fi
}
oznaci "Cevovod in skripte" '^(\.github/|scripts/)'
oznaci "Odvisnosti" '(pom\.xml|package(-lock)?\.json)$'
oznaci "Varnost in nastavitve" '(SecurityConfig\.java|application\.properties)$'
oznaci "Podatkovni model" '/model/'
oznaci "Specifikacija in pravila" '^(SPEC|AGENTS)\.md$'

echo; echo "### Preverjanje v cevovodu"
python3 scripts/povzetek-testov.py "$ART/porocila-enotski-testi/surefire-reports" "Enotski testi" || true
if [ -f "$ART/porocila-enotski-testi/site/jacoco/jacoco.xml" ]; then
  python3 scripts/pokritost.py "$ART/porocila-enotski-testi/site/jacoco/jacoco.xml" 70 || true
fi
if [ -f "$ART/funkcijski-testi/e2e/rezultati/povzetek.md" ]; then
  cat "$ART/funkcijski-testi/e2e/rezultati/povzetek.md"
fi

for pr in $PRS; do
  podatki=$(gh pr view "$pr" --json title,author,reviews,comments 2>/dev/null) || continue
  echo; echo "### PR #${pr}: $(echo "$podatki" | jq -r .title)"
  echo "- Avtor: $(echo "$podatki" | jq -r .author.login)"
  odobritve=$(echo "$podatki" | jq -r '[.reviews[] | select(.state=="APPROVED") | .author.login] | unique | join(", ")')
  echo "- Človeški pregled kode: ${odobritve:-**nihče**}"
  skladnost=$(echo "$podatki" | jq -r '[.comments[] | select(.body | contains("Skladnost s SPEC.md"))] | last | .body // empty')
  if [ -n "$skladnost" ]; then
    echo; echo "#### Zadnji pregled skladnosti (agent)"
    echo "$skladnost" | sed -n '/^|/p'
    echo
    echo "$skladnost" | grep -E 'NEPREVERJENO|✗' >/dev/null && echo "⚠️ V pregledu skladnosti so ✗ ali NEPREVERJENO postavke." || true
  else
    echo "- Pregled skladnosti: **ga ni**"
  fi
done

echo; echo "### Ne odobri, če …"
echo "- je spremenjen cevovod ali skripte brez pregleda lastnika (CODEOWNERS),"
echo "- je kateri kriterij ✗ ali NEPREVERJENO brez razloga,"
echo "- so nove odvisnosti ali pravice brez pregleda,"
echo "- ne veš, kako bi izdajo razveljavil (zgoraj: \`${PREJ}\`)."
