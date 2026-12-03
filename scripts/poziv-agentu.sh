#!/usr/bin/env bash
# Poziv agentu za popravek (zanka popravkov). Uporabita ga Agentna zanka (CI je padel) in
# Pravila ekipe (agentni pregled je našel neskladje).
# Uporaba: poziv-agentu.sh <PR> <razlog> <kaj naj agent prebere>
# Okolje: GH_TOKEN (osebni žeton lastnika - samo omemba lastnika sproži agenta), SHA, VEJA,
#         AGENT (privzeto copilot), SIMULACIJA (1 = komentar brez sprožitve agenta)
#
# Varovalke: sprožilec (oznaka agent-popravlja), omejitev poskusov (3), en poziv na revizijo.
set -uo pipefail
PR="$1"; RAZLOG="$2"; PREBERI="$3"
R="$GITHUB_REPOSITORY"; AGENT="${AGENT:-copilot}"; MAX=3

[ -z "${GH_TOKEN:-}" ] && { echo "Ni AGENT_KOMENTAR_TOKEN - poziva ne objavim."; exit 0; }
podatki=$(gh pr view "$PR" -R "$R" --json labels,comments)
echo "$podatki" | jq -e '.labels | map(.name) | index("agent-popravlja")' > /dev/null \
  || { echo "PR #$PR nima oznake agent-popravlja (sprožilec)."; exit 0; }
echo "$podatki" | jq -e --arg s "sha=${SHA:0:7}" '[.comments[].body | select(contains($s))] | length > 0' > /dev/null \
  && { echo "Za revizijo ${SHA:0:7} je poziv že objavljen."; exit 0; }

N=$(echo "$podatki" | jq '[.comments[] | select(.body | startswith("<!-- samodejni-popravek"))] | length')
if [ "$N" -ge "$MAX" ]; then
  gh pr comment "$PR" -R "$R" --body "### 🛑 Omejitev poskusov
Agent je popravljal ${MAX}-krat, pravila še vedno niso izpolnjena. **Odloči človek.**"
  gh pr edit "$PR" -R "$R" --remove-label agent-popravlja > /dev/null
  exit 0
fi
P=$((N + 1))
OMEMBA="@${AGENT}"
[ "${SIMULACIJA:-}" = 1 ] && OMEMBA="@$(printf '​')${AGENT}"   # simulacija: videti enako, agenta ne sproži

cat > poziv.md <<EOT
<!-- samodejni-popravek ${P}/${MAX} sha=${SHA:0:7} -->
### 🔁 Zanka popravkov · poskus ${P}/${MAX}

${OMEMBA} ${RAZLOG}

1. Preberi ${PREBERI}
2. Popravi kodo v veji \`${VEJA}\`, da izpolnjuje SPEC.md. Commite pushni na to vejo.
3. Ne spreminjaj \`.github/\` in \`scripts/\`, ne oslabi testov in ne nižaj pragov.

<sub>Zanko ustaviš z odstranitvijo oznake \`agent-popravlja\`.</sub>
EOT
gh pr comment "$PR" -R "$R" --body-file poziv.md
echo "### Poziv agentu ${P}/${MAX} na PR #${PR}" >> "$GITHUB_STEP_SUMMARY"
