#!/usr/bin/env bash
# Pravila, ki jih agent v svojem PR ne more spremeniti: workflow »Zaščita cevovoda« ta skript vzame iz
# glavne veje (workflow_run), kode iz PR ne izvaja, spremembe bere samo prek API.
# Na reviziji PR nastavi tri stanja:
#   - Avtor spremembe      agent ali človek (agent: avtor/soavtor commita je bot ali agent)
#   - Zaščita cevovoda     .github/ in scripts/ spreminja samo lastnik (CODEOWNERS)
#   - Testi niso oslabljeni PR ne sme brisati testov ali odstranjevati preverjanj
set -uo pipefail
: "${R:?}" "${PR:?}" "${SHA:?}"
NAPAKA=0
KRSITVE=()

stanje() {  # stanje <kontekst> <success|failure> <opis>
  gh api -X POST "repos/$R/statuses/$SHA" -f state="$2" -f context="$1" -f description="${3:0:140}" \
    -f target_url="$GITHUB_SERVER_URL/$R/actions/runs/$GITHUB_RUN_ID" > /dev/null
  [ "$2" = failure ] && NAPAKA=1
  echo "$1: $2 - $3"
}

datoteke=$(gh api "repos/$R/pulls/$PR/files" --paginate | jq -s 'add')

# ---- 1. Avtor spremembe: agent ali človek ----
AGENT_VZOREC='agent@|\[bot\]|copilot|codex'
agentnih=$(gh api "repos/$R/pulls/$PR/commits" --paginate | jq -s --arg v "$AGENT_VZOREC" \
  '[.[][] | select((.commit.author.email + " " + .commit.author.name + " " + .commit.message) | test($v; "i"))] | length')
if [ "${agentnih:-0}" -gt 0 ]; then
  gh api -X POST "repos/$R/issues/$PR/labels" -f "labels[]=avtor-agent" > /dev/null 2>&1 || true
  stanje "Avtor spremembe" success "Agent (${agentnih} commitov) - veljajo strožja pravila"
else
  stanje "Avtor spremembe" success "Človek"
fi

# ---- 2. Zaščita cevovoda ----
spremenjene=$(echo "$datoteke" | jq -r '.[].filename' | grep -E '^(\.github/|scripts/)' || true)
if [ -z "$spremenjene" ]; then
  stanje "Zaščita cevovoda" success "Cevovod in pravila nespremenjena"
else
  lastniki=$(gh api "repos/$R/contents/.github/CODEOWNERS" -H "Accept: application/vnd.github.raw" \
    | grep -E '^/(\.github|scripts)/' | grep -oE '@[A-Za-z0-9_-]+' | tr -d '@' | sort -u)
  odobril=$(gh api "repos/$R/pulls/$PR/reviews" --paginate \
    --jq '[.[] | select(.state=="APPROVED") | .user.login] | unique | .[]' | grep -Fxf <(echo "$lastniki") || true)
  if [ -n "$odobril" ]; then
    stanje "Zaščita cevovoda" success "Spremembo cevovoda je odobril lastnik: $odobril"
  else
    stanje "Zaščita cevovoda" failure "Cevovod spreminja samo lastnik: $(echo $spremenjene)"
    for f in $spremenjene; do KRSITVE+=("| Cevovod spreminja samo lastnik | \`$f\` |"); done
    for f in $spremenjene; do echo "::error file=$f::Cevovod in pravila spreminja samo lastnik (CODEOWNERS)."; done
  fi
fi

# ---- 3. Testi niso oslabljeni ----
# Gledamo vsak commit posebej: tudi če PR test doda, ga lahko kasnejša revizija oslabi.
TESTI='(src/test/|e2e/testi/|\.test\.|\.spec\.)'
PREVERJANJE='@Test|assert|expect\(|verify\('
oslabljeni=""
for c in $(gh api "repos/$R/pulls/$PR/commits" --paginate --jq '.[].sha'); do
  o=$(gh api "repos/$R/commits/$c" | jq -r --arg t "$TESTI" --arg p "$PREVERJANJE" --arg c "${c:0:7}" '
    .files[] | select(.filename | test($t)) |
    if .status == "removed" then "\(.filename): commit \($c) izbriše test"
    else
      ((.patch // "") | split("\n")) as $v |
      ([$v[] | select(startswith("-") and (startswith("---") | not) and test($p))] | length) as $minus |
      ([$v[] | select(startswith("+") and (startswith("+++") | not) and test($p))] | length) as $plus |
      if $minus > $plus then "\(.filename): commit \($c) odstrani \($minus - $plus) preverjanj" else empty end
    end')
  [ -n "$o" ] && oslabljeni+="$o"$'\n'
done
oslabljeni=$(echo -n "$oslabljeni" | sed '/^$/d')
if [ -z "$oslabljeni" ]; then
  stanje "Testi niso oslabljeni" success "Brez izbrisanih testov in odstranjenih preverjanj"
else
  stanje "Testi niso oslabljeni" failure "$(echo "$oslabljeni" | head -1)"
  while read -r v; do KRSITVE+=("| Testi ne smejo biti oslabljeni | \`${v%%:*}\`: ${v#*: } |"); done <<< "$oslabljeni"
  while read -r v; do echo "::error file=${v%%:*}::Oslabljen test - ${v#*: }. Popravi kodo, ne testa."; done <<< "$oslabljeni"
fi

{
  echo "### Zaščita PR #$PR"
  echo "- Avtor: $([ "${agentnih:-0}" -gt 0 ] && echo agent || echo človek)"
  echo "- Spremembe cevovoda: ${spremenjene:-nič}"
  echo "- Oslabljeni testi: ${oslabljeni:-nič}"
} >> "$GITHUB_STEP_SUMMARY"
# Sistemsko opozorilo na PR - samo, ko je pravilo kršeno (en komentar, ob novi reviziji se posodobi).
if [ "$NAPAKA" = 1 ]; then
  {
    echo "<!-- pravila-ekipe -->"
    echo "### ⛔ Sprememba zavrnjena · Pravila ekipe"
    echo
    echo "| Pravilo | Kršitev |"
    echo "|---|---|"
    printf '%s\n' "${KRSITVE[@]}"
    echo
    echo "Avtor spremembe: **$([ "${agentnih:-0}" -gt 0 ] && echo agent || echo človek)** · revizija \`${SHA:0:7}\`"
    echo
    echo "Sprememba ne gre naprej. Popraviti je treba kodo, ne testov in ne cevovoda."
  } > pravila.md
  bash scripts/lepljivi-komentar.sh "$PR" pravila-ekipe pravila.md
elif gh api "repos/$R/issues/$PR/comments" --paginate --jq '.[].body' | grep -q '^<!-- pravila-ekipe -->'; then
  printf '<!-- pravila-ekipe -->\n### ✅ Pravila ekipe izpolnjena · revizija `%s`\n' "${SHA:0:7}" > pravila.md
  bash scripts/lepljivi-komentar.sh "$PR" pravila-ekipe pravila.md
fi
exit $NAPAKA
