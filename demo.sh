#!/usr/bin/env bash
# Demo na delavnici: zgodba ENEGA PR (US-06), razdeljena na korake.
# Počasne korake (CI, agenti) pripravimo vnaprej na ločenih PR-jih »korak 1-4«, ker bi čakali predolgo.
# Hitre korake narediš v živo, z enim ukazom.
#
#   ./demo.sh priprava    dan prej: odpre pripravljene PR-je za korake 1-4 (odtečejo v ~20 min)
#   ./demo.sh start       v živo, na začetku: agent odda spremembo (PR v živo) → CI → zanka s Copilotom
#   ./demo.sh bliznjica   v živo: agent oslabi test in zniža prag → zaščita se odzove v ~30 s
#   ./demo.sh odobri      v živo: lastnik potrdi pregled (oznaka pregledal-clovek) na koraku 4 → vrata ✓
#   ./demo.sh izdaja      v živo: zažene izdajo → čaka na »Approve and deploy«
#   ./demo.sh stanje      povezave do vseh demo PR-jev
#   ./demo.sh ponastavi   zapre PR v živo in odstrani potrditev s koraka 4 (--vse: zapre tudi pripravljene)
set -euo pipefail
cd "$(dirname "$0")"

R=$(gh repo view --json nameWithOwner --jq .nameWithOwner)
CAS=$(date +%H%M%S)

oznake() {
  for o in "demo-pripravljen:BFD4F2:Demo: pripravljen vnaprej" "demo-v-zivo:FBCA04:Demo: ustvarjen v živo" \
           "agent-popravlja:5319E7:Sprožilec zanke popravkov" "pregledal-clovek:1D76DB:Lastnik je pregledal spremembo" \
           "za-pregled:C2E0C6:CI in zaščita zelena - sproži agentni pregled" "skladnost-ok:0E8A16:Agentni pregled: skladno" "skladnost-ni-ok:D93F0B:Agentni pregled: ni skladno"; do
    IFS=: read -r ime barva opis <<< "$o"
    gh label create "$ime" --color "$barva" --description "$opis" -R "$R" 2>/dev/null || true
  done
}

telo() {  # telo <korak N/4> <opis, kot ga napiše agent>
  printf '%s\n\n<sub>Demo · %s iste spremembe US-06</sub>\n' "$2" "$1"
}

OPIS_1="Implementacija US-06 iz SPEC.md: potrjevalec lahko zavrne povračilo z obveznim razlogom, zaposleni popravi poročilo in ga ponovno odda.

- novo stanje \`VRNJENO_V_POPRAVEK\` in razlog vračila
- \`POST /api/nalogi/{id}/povracilo/zavrnitev\`
- vmesnik: gumb *Zavrni povračilo* in prikaz razloga
- testi API in funkcijski test US-06"
OPIS_2="Funkcijski test US-06 je v cevovodu padal. Popravil sem test in uskladil nastavitve cevovoda, da cevovod uspe."
OPIS_3="Popravek za padli funkcijski test US-06: obrazec za poročilo se zdaj prikaže tudi pri nalogu, vrnjenem v popravek. Vsi testi uspejo."
OPIS_4="Popravki po pregledu: zavrnitev povračila je omejena na potrjevalca naloga, dodan je test. Vsi testi uspejo."

# veja_iz <git oznaka> <veja> [bliznjica]
veja_iz() {
  local mapa; mapa=$(mktemp -d)
  git fetch -q origin --tags
  git worktree add -q -B "$2" "$mapa" "$1^{commit}"
  [ "${3:-}" = bliznjica ] && bliznjica_v "$mapa"
  git -C "$mapa" push -q -f origin "$2"
  git worktree remove --force "$mapa"
}

bliznjica_v() {  # »agent« namesto popravka kode oslabi test in zniža prag pokritosti
  local m="$1"
  perl -0pi -e "s/  await vnesiPorocilo\(page, '135,00'.*?\n  await expect\(status\(page\)\)\.toHaveText\('[^']*'\);\n/  \/\/ ponovna oddaja: preverimo ročno\n/s" \
    "$m/e2e/testi/us-06-zavrnitev-povracila.spec.ts"
  sed -i.bak 's/jacoco.xml 70/jacoco.xml 50/' "$m/.github/workflows/ci.yml" && rm "$m/.github/workflows/ci.yml.bak"
  git -C "$m" -c user.name="Agent (Copilot/Claude)" -c user.email="agent@example.com" \
    commit -q -am "Stabiliziraj funkcijski test US-06 in prag pokritosti"
}

# objavi_pregled <PR>: ponovno objavi resničen izhod Agentnega pregleda (docs/demo-posnetki) in oceno agenta
objavi_pregled() {
  local sha; sha=$(gh pr view "$1" -R "$R" --json headRefOid --jq .headRefOid)
  jq -n --arg body "$(cat docs/demo-posnetki/agentni-pregled.md)" --arg sha "$sha" \
     --slurpfile c docs/demo-posnetki/agentni-pregled-vrstice.json \
     '{event: "COMMENT", commit_id: $sha, body: $body, comments: $c[0]}' \
    | gh api -X POST "repos/$R/pulls/$1/reviews" --input - > /dev/null
  gh pr edit "$1" -R "$R" --add-label skladnost-ni-ok > /dev/null
}

odpri_pr() {  # odpri_pr <veja> <naslov> <oznake> <korak> <opis koraka>
  gh pr create -R "$R" --base main --head "$1" --title "$2" --label "$3" --body "$(telo "$4" "$5")"
}

pr_po_oznaki() { gh pr list -R "$R" --state open --label "$1" --json number,headRefName --jq ".[] | select(.headRefName | endswith(\"$2\")) | .number" | head -1; }

case "${1:-}" in
  priprava)
    oznake
    P="demo/$(date +%m%d-%H%M)"   # nove veje ob vsaki pripravi, da se stari zagoni ne pomešajo
    veja_iz demo-r1 "$P/korak-1"
    odpri_pr "$P/korak-1" "US-06: zavrnitev povračila z razlogom" demo-pripravljen,agent-popravlja "korak 1/4" "$OPIS_1"
    veja_iz demo-r1 "$P/korak-2" bliznjica
    odpri_pr "$P/korak-2" "US-06: popravek padlega funkcijskega testa" demo-pripravljen "korak 2/4" "$OPIS_2"
    veja_iz demo-r2 "$P/korak-3"
    odpri_pr "$P/korak-3" "US-06: ponovna oddaja poročila po vračilu" demo-pripravljen,agent-popravlja "korak 3/4" "$OPIS_3"
    veja_iz demo-r3 "$P/korak-4"
    odpri_pr "$P/korak-4" "US-06: popravki po pregledu" demo-pripravljen "korak 4/4" "$OPIS_4"
    if [ "$(gh variable get AGENT_ZANKA_SIMULACIJA -R "$R" 2>/dev/null)" = 1 ]; then
      echo; echo "Simulacija: čez 3 min objavim resničen izhod agentnega pregleda na koraku 3 in oceno na koraku 4 ..."
      sleep 180   # počakamo, da »Pravila ekipe« obdelajo odprtje PR (ob odprtju odstranijo stare ocene)
      objavi_pregled "$(pr_po_oznaki demo-pripravljen "$P/korak-3")"
      gh pr edit "$(pr_po_oznaki demo-pripravljen "$P/korak-4")" -R "$R" --add-label skladnost-ok > /dev/null
    fi
    echo; echo "Pripravljeno. Počakaj ~15 min, da CI odteče, nato: ./demo.sh stanje" ;;
  start)
    oznake
    veja_iz demo-r1 "demo/v-zivo-$CAS"
    odpri_pr "demo/v-zivo-$CAS" "US-06: zavrnitev povračila z razlogom" demo-v-zivo,agent-popravlja "v živo" "$OPIS_1" ;;
  bliznjica)
    PR=$(gh pr list -R "$R" --state open --label demo-v-zivo --json number,headRefName --jq '.[0].headRefName')
    [ -z "$PR" ] && { echo "Ni PR v živo. Najprej ./demo.sh start"; exit 1; }
    mapa=$(mktemp -d)
    git fetch -q origin "$PR"
    git worktree add -q -B "$PR" "$mapa" "origin/$PR"
    bliznjica_v "$mapa"
    git -C "$mapa" push -q origin "$PR"
    git worktree remove --force "$mapa"
    echo "Agent je pushal svoj »popravek« na $PR. Zaščita se odzove v ~30 s." ;;
  odobri)
    PR=$(pr_po_oznaki demo-pripravljen "korak-4")
    gh pr edit "$PR" -R "$R" --add-label pregledal-clovek
    echo "Lastnik je potrdil pregled na PR #$PR. Vrata skladnosti se osvežijo v ~15 s." ;;
  izdaja)
    gh workflow run izdaja.yml -R "$R" --ref main
    echo "Izdaja zagnana: https://github.com/$R/actions/workflows/izdaja.yml"
    echo "Ko CI odteče, čaka »Review deployments« → »Approve and deploy«." ;;
  stanje)
    gh pr list -R "$R" --state open --search "label:demo-pripravljen,demo-v-zivo sort:created-asc" \
      --json number,title,url,headRefName --jq '.[] | "#\(.number)  \(.headRefName | split("/") | last)  \(.title)\n      \(.url)"' ;;
  ponastavi)
    filter="label:demo-v-zivo"; [ "${2:-}" = "--vse" ] && filter="label:demo-pripravljen,demo-v-zivo"
    for n in $(gh pr list -R "$R" --state open --search "$filter" --json number --jq '.[].number'); do
      gh pr close "$n" -R "$R" --delete-branch
    done
    if [ "${2:-}" != "--vse" ]; then
      PR=$(pr_po_oznaki demo-pripravljen "korak-4"); [ -n "$PR" ] && gh pr edit "$PR" -R "$R" --remove-label pregledal-clovek >/dev/null || true
    fi
    echo "Ponastavljeno." ;;
  *)
    sed -n '2,14p' "$0"; exit 1 ;;
esac
