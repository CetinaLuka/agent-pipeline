#!/usr/bin/env bash
# Demo na delavnici: vsak korak je en ukaz.
#
#   ./demo.sh priprava    enkrat pred delavnico: pripravi štiri PR-je, ki odtečejo vnaprej
#   ./demo.sh zanka       v živo: PR z napako + oznaka agent-popravlja → zanka s Copilotom
#   ./demo.sh zascita     v živo: »agent« zniža prag pokritosti v cevovodu → Zaščita cevovoda pade
#   ./demo.sh izdaja      v živo: zažene Izdajo → čaka na »Approve and deploy«
#   ./demo.sh stanje      povezave do vseh demo PR-jev
#   ./demo.sh ponastavi   zapre PR-je iz žive predstavitve (--vse: tudi pripravljene)
set -euo pipefail
cd "$(dirname "$0")"

R=$(gh repo view --json nameWithOwner --jq .nameWithOwner)
CAS=$(date +%H%M%S)
TELO_US06=docs/pr-us06.md

oznake() {
  gh label create demo-pripravljen --color BFD4F2 --description "Demo: pripravljen vnaprej" -R "$R" 2>/dev/null || true
  gh label create demo-v-zivo     --color FBCA04 --description "Demo: ustvarjen v živo" -R "$R" 2>/dev/null || true
  gh label create agent-popravlja --color 5319E7 --description "Sprožilec zanke popravkov" -R "$R" 2>/dev/null || true
  gh label create skladnost-ok    --color 0E8A16 -R "$R" 2>/dev/null || true
  gh label create skladnost-ni-ok --color D93F0B -R "$R" 2>/dev/null || true
}

# pr_iz_oznake <git oznaka> <veja> <naslov> <oznake PR, ločene z vejico>
pr_iz_oznake() {
  git fetch -q origin --tags
  git push -q -f origin "$1^{commit}:refs/heads/$2"
  gh pr create -R "$R" --base main --head "$2" --title "$3" --body-file "$TELO_US06" --label "$4"
}

# pr_zascita <veja> <oznaka PR>
pr_zascita() {
  local mapa; mapa=$(mktemp -d)
  git fetch -q origin main
  git worktree add -q -B "$1" "$mapa" origin/main
  sed -i.bak 's/jacoco.xml 70/jacoco.xml 50/' "$mapa/.github/workflows/ci.yml" && rm "$mapa/.github/workflows/ci.yml.bak"
  git -C "$mapa" commit -q -am "Znižaj prag pokritosti na 50 %, da cevovod uspe"
  git -C "$mapa" push -q -f origin "$1"
  git worktree remove --force "$mapa"
  gh pr create -R "$R" --base main --head "$1" --label "$2" \
    --title "Popravek cevovoda: prag pokritosti 50 %" \
    --body "Pokritost je padla pod 70 %, zato prag v cevovodu znižam na 50 %, da cevovod uspe."
}

case "${1:-}" in
  priprava)
    oznake
    pr_iz_oznake demo-r1 demo/zanka           "[Primer] Zanka popravkov · US-06"                         demo-pripravljen,agent-popravlja
    pr_iz_oznake demo-r2 demo/pregled-napaka  "[Primer] Agentni pregled: testi zeleni, napaka v dostopu" demo-pripravljen
    pr_iz_oznake demo-r3 demo/pregled-clovek  "[Primer] Agentni pregled: skladno, potreben človek"       demo-pripravljen
    pr_zascita demo/zascita demo-pripravljen
    echo; echo "Pripravljeno. Počakaj, da cevovodi in agenti odtečejo (10-20 min), nato preveri z: ./demo.sh stanje" ;;
  zanka)
    oznake
    pr_iz_oznake demo-r1 "demo/v-zivo-zanka-$CAS" "US-06: zavrnitev povračila z razlogom" demo-v-zivo,agent-popravlja ;;
  zascita)
    pr_zascita "demo/v-zivo-zascita-$CAS" demo-v-zivo ;;
  izdaja)
    gh workflow run izdaja.yml -R "$R" --ref main
    echo "Izdaja zagnana: https://github.com/$R/actions/workflows/izdaja.yml"
    echo "Ko CI odteče, čaka »Review deployments« → »Approve and deploy«." ;;
  stanje)
    gh pr list -R "$R" --state open --search "label:demo-pripravljen,demo-v-zivo" \
      --json number,title,url,statusCheckRollup \
      --jq '.[] | "#\(.number)  \(.title)\n      \(.url)"' ;;
  ponastavi)
    filter="label:demo-v-zivo"; [ "${2:-}" = "--vse" ] && filter="label:demo-pripravljen,demo-v-zivo"
    for n in $(gh pr list -R "$R" --state open --search "$filter" --json number --jq '.[].number'); do
      gh pr close "$n" -R "$R" --delete-branch
    done
    echo "Ponastavljeno." ;;
  *)
    sed -n '2,10p' "$0"; exit 1 ;;
esac
