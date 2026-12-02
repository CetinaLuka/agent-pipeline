#!/usr/bin/env bash
# K PR doda komentar s povzetkom padlih funkcijskih testov in posnetki zaslona.
# Posnetke shrani v vejo »ci-posnetki«, da se v komentarju prikažejo kot slike.
# Uporaba: komentar-posnetki.sh <mapa z artefaktom funkcijski-testi> <številka PR> <sha revizije>
set -euo pipefail
FT="$1"; PR="$2"; SHA="$3"
REZ="$FT/e2e/rezultati"
RUN_URL="${GITHUB_SERVER_URL}/${GITHUB_REPOSITORY}/actions/runs/${GITHUB_RUN_ID}"
MAPA="pr-${PR}/run-${GITHUB_RUN_ID}"

slike=()
if [ -s "$REZ/posnetki.txt" ]; then
  workdir=$(mktemp -d)
  git -C "$workdir" init -q
  git -C "$workdir" remote add origin "https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"
  if git -C "$workdir" fetch -q --depth 1 origin ci-posnetki 2>/dev/null; then
    git -C "$workdir" checkout -q -b ci-posnetki FETCH_HEAD
  else
    git -C "$workdir" checkout -q --orphan ci-posnetki
  fi
  mkdir -p "$workdir/$MAPA"
  i=0
  while read -r pot; do
    [ -z "$pot" ] && continue
    lokalno="$REZ/${pot##*e2e/rezultati/}"
    [ -f "$lokalno" ] || continue
    i=$((i + 1))
    cp "$lokalno" "$workdir/$MAPA/posnetek-$i.png"
    slike+=("${GITHUB_SERVER_URL}/${GITHUB_REPOSITORY}/blob/ci-posnetki/${MAPA}/posnetek-$i.png?raw=true")
  done < "$REZ/posnetki.txt"
  if [ "$i" -gt 0 ]; then
    git -C "$workdir" add "$MAPA"
    git -C "$workdir" -c user.name="github-actions[bot]" -c user.email="github-actions[bot]@users.noreply.github.com" \
      commit -q -m "Posnetki zaslona za PR #${PR} (run ${GITHUB_RUN_ID})"
    git -C "$workdir" push -q origin ci-posnetki
  fi
fi

{
  echo "<!-- ci-funkcijski-testi -->"
  echo "## 🔴 Izid za agenta · revizija \`${SHA:0:7}\`"
  echo
  echo "Padli so funkcijski testi v brskalniku. Spodaj je, kaj je padlo, zakaj in kako je bilo videti."
  echo
  echo "### Kaj je padlo in zakaj"
  if [ -f "$REZ/povzetek.md" ]; then sed 's/^### /**/; s/uspešnih$/uspešnih**/' "$REZ/povzetek.md"; else echo "Povzetka ni (testi se niso zagnali). Poglej dnevnik v artefaktu."; fi
  echo
  if [ "${#slike[@]}" -gt 0 ]; then
    echo "### Posnetek zaslona ob padcu"
    for url in "${slike[@]}"; do echo "<img src=\"$url\" width=\"640\" alt=\"posnetek zaslona ob padcu\">"; echo; done
  fi
  echo "### Kako ponoviti"
  echo '```bash'
  echo '# aplikacijo zgradi kot v koraku »Gradnja« in jo zaženi na vratih 8000, nato:'
  echo 'cd e2e && npm ci && npx playwright install chromium'
  echo 'BASE_URL=http://localhost:8000 npx playwright test'
  echo '```'
  echo "Celoten izid, sled (trace) in dnevnik aplikacije: [zagon cevovoda]($RUN_URL) → artefakt \`funkcijski-testi\`."
  echo
  echo "### Omejitve"
  echo "- Popravi kodo, ne testa - razen če test nasprotuje SPEC.md."
  echo "- Datotek v \`.github/\` in \`scripts/\` ne spreminjaj, testov ne izklapljaj, pragov ne nižaj."
} > komentar.md

gh pr comment "$PR" --body-file komentar.md
