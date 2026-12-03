#!/usr/bin/env bash
# Deterministično pravilo nad agentovo presojo. Spreminja ga samo lastnik (CODEOWNERS).
# Rezultat zapiše kot commit status »Vrata skladnosti« na reviziji PR.
set -uo pipefail

# ---- pravila, ki jih nastavi ekipa (kot pragovi v quality gatu) ----
# Za spremembe agenta veljajo strožja pravila kot za spremembe človeka.
OBCUTLJIVO_AGENT='^(\.github/|scripts/)|(pom\.xml|package(-lock)?\.json)$|(SecurityConfig\.java|application\.properties)$|/model/'
OBCUTLJIVO_CLOVEK='^(\.github/|scripts/)'
MAX_DATOTEK_AGENT=15           # večje spremembe agenta vedno pregleda človek
MAX_DATOTEK_CLOVEK=40
OBCUTLJIVO_ZAHTEVA_CLOVEKA=1   # občutljive spremembe zahtevajo človeški pregled
AGENT_VZOREC='agent@|\[bot\]|copilot|codex'

# workflow_run iz forka nima pull_requests - poiščemo PR po veji
if [ -z "${PR:-}" ] && [ -n "${VEJA:-}" ]; then
  PR=$(gh pr list --head "$VEJA" --state open --json number --jq '.[0].number // empty')
fi
[ -z "${PR:-}" ] && { echo "Ni PR-ja za to revizijo."; exit 0; }
podatki=$(gh pr view "$PR" --json headRefOid,baseRefName,labels,reviews)
SHA=$(echo "$podatki" | jq -r .headRefOid)     # vedno zadnja revizija PR
BAZA=$(echo "$podatki" | jq -r .baseRefName)

stanje() {  # stanje <success|failure|pending> <kratek opis> <podrobnosti>
  gh api -X POST "repos/${GITHUB_REPOSITORY}/statuses/${SHA}" \
    -f state="$1" -f context="Vrata skladnosti" -f description="${2:0:140}" \
    -f target_url="${GITHUB_SERVER_URL}/${GITHUB_REPOSITORY}/actions/runs/${GITHUB_RUN_ID}" > /dev/null
  { echo "### Vrata skladnosti: $2"; echo; echo "$3"; } >> "$GITHUB_STEP_SUMMARY"
  echo "$1: $2"
  exit 0
}

# Nova revizija: prejšnja presoja agenta ne velja več.
case "$DOGODEK" in
  pull_request/opened|pull_request/synchronize|pull_request/reopened)
    for o in skladnost-ok skladnost-ni-ok pregledal-clovek za-pregled; do gh pr edit "$PR" --remove-label "$o" >/dev/null 2>&1 || true; done
    stanje pending "Čakam na agentni pregled" "Nova revizija ${SHA::7}." ;;
esac

oznake=" $(echo "$podatki" | jq -r '[.labels[].name] | join(" ")') "
if [[ "$oznake" == *" skladnost-ni-ok "* ]]; then
  # Agentni pregled je našel neskladje: zanka popravkov pozove agenta (če ima PR oznako agent-popravlja).
  GH_TOKEN="${AGENT_PAT:-}" bash scripts/poziv-agentu.sh "$PR" \
    "Agentni pregled je našel neskladje s SPEC.md." \
    "pregled **»Agentni pregled«**: tabelo kriterijev in komentarje na vrsticah." || true
  stanje failure "Agent: ni skladno s SPEC.md" "Glej komentar »Agentni pregled«. Človek lahko presojo preglasi z oznako skladnost-ok."
fi
[[ "$oznake" != *" skladnost-ok "* ]] && \
  stanje pending "Čakam na agentni pregled" "Agentni pregled teče, ko so CI, zaščita cevovoda in testi zeleni."

# Kdo je dodal oznako? Človek lahko presojo agenta preglasi - to je zavestna odločitev, zato jo zabeležimo.
kdo=$(gh api "repos/${GITHUB_REPOSITORY}/issues/${PR}/events" --paginate \
  --jq '[.[] | select(.event=="labeled" and .label.name=="skladnost-ok")] | last | .actor.login')

# Avtor: agent ali človek (enako kot v scripts/zascita.sh)
agentnih=$(gh api "repos/${GITHUB_REPOSITORY}/pulls/${PR}/commits" --paginate | jq -s --arg v "$AGENT_VZOREC" \
  '[.[][] | select((.commit.author.email + " " + .commit.author.name + " " + .commit.message) | test($v; "i"))] | length')
if [ "${agentnih:-0}" -gt 0 ]; then
  AVTOR="agent"; OBCUTLJIVO="$OBCUTLJIVO_AGENT"; MAX_DATOTEK=$MAX_DATOTEK_AGENT
else
  AVTOR="človek"; OBCUTLJIVO="$OBCUTLJIVO_CLOVEK"; MAX_DATOTEK=$MAX_DATOTEK_CLOVEK
fi

git fetch -q origin "$BAZA"
spremembe=$(git diff --name-only "origin/${BAZA}...${SHA}")
stevilo=$(echo "$spremembe" | grep -c . || true)
obcutljive=$(echo "$spremembe" | grep -E "$OBCUTLJIVO" | paste -sd, - | sed 's/,/, /g')
odobritve=$(echo "$podatki" | jq '[.reviews[] | select(.state=="APPROVED")] | length')

# Človeški pregled lahko potrdi tudi lastnik z oznako »pregledal-clovek« (avtor PR svojega PR ne more
# odobriti). Šteje samo, če je oznako dodal lastnik iz CODEOWNERS na glavni veji - agent tega ne more.
if [[ "$oznake" == *" pregledal-clovek "* ]]; then
  lastniki=$(git show "origin/${BAZA}:.github/CODEOWNERS" 2>/dev/null | grep -oE '@[A-Za-z0-9_-]+' | tr -d '@' | sort -u)
  dodal=$(gh api "repos/${GITHUB_REPOSITORY}/issues/${PR}/events" --paginate \
    --jq '[.[] | select(.event=="labeled" and .label.name=="pregledal-clovek")] | last | .actor.login')
  if echo "$lastniki" | grep -qx "$dodal"; then
    odobritve=$((odobritve + 1))
    kdo="${kdo}; pregledal: ${dodal}"
  fi
fi

if [ "$stevilo" -gt "$MAX_DATOTEK" ] && [ "$odobritve" -eq 0 ]; then
  stanje failure "Avtor ${AVTOR} · potreben človek: ${stevilo} datotek" "Meja je ${MAX_DATOTEK} datotek. Potrebna je človeška odobritev PR ali oznaka pregledal-clovek (lastnik)."
fi
if [ -n "$obcutljive" ] && [ "$OBCUTLJIVO_ZAHTEVA_CLOVEKA" = 1 ] && [ "$odobritve" -eq 0 ]; then
  {
    echo "<!-- vrata-skladnosti -->"
    echo "### 🚦 Vrata skladnosti · potreben človek"
    echo
    echo "| | |"
    echo "|---|---|"
    echo "| Ocena agenta | ✓ skladno s SPEC.md |"
    echo "| Avtor spremembe | ${AVTOR} |"
    echo "| Občutljive spremembe | ${obcutljive} |"
    echo
    echo "Pravilo ekipe: občutljive spremembe, ki jih pripravi ${AVTOR}, pregleda človek."
    echo "Lastnik potrdi z oznako \`pregledal-clovek\` ali z odobritvijo PR."
  } > vrata.md
  bash scripts/lepljivi-komentar.sh "$PR" vrata-skladnosti vrata.md
  stanje failure "Avtor ${AVTOR} · potreben človek: občutljive spremembe" "Občutljive spremembe: ${obcutljive}. Potrebna je človeška odobritev PR ali oznaka pregledal-clovek (lastnik)."
fi
if gh api "repos/${GITHUB_REPOSITORY}/issues/${PR}/comments" --paginate --jq '.[].body' | grep -q '^<!-- vrata-skladnosti -->'; then
  printf '<!-- vrata-skladnosti -->\n### ✅ Vrata skladnosti · odprta\n\nOcena agenta: skladno · pregledal človek: %s · revizija `%s`\n' \
    "${dodal:-odobritev PR}" "${SHA:0:7}" > vrata.md
  bash scripts/lepljivi-komentar.sh "$PR" vrata-skladnosti vrata.md
fi
stanje success "Avtor ${AVTOR} · skladno, pravila izpolnjena" "Avtor: ${AVTOR}. Datotek: ${stevilo}, človeških odobritev: ${odobritve}. Oznako skladnost-ok dodal: ${kdo}."
