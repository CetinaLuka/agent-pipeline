#!/usr/bin/env bash
# Enkratna priprava dema. Vse izpiše tudi v priprava.log, da ga lahko prebere Claude.
# Uporaba: ./pripravi-demo.sh
cd "$(dirname "$0")"
exec > >(tee priprava.log) 2>&1
korak() { echo; echo "===== $* ====="; }
stop()  { echo; echo "!!!!! USTAVLJENO: $* !!!!!"; exit 1; }

korak "1. git pull"
git pull --rebase --autostash || stop "git pull"

korak "2. gh aw"
gh aw version || gh extension install github/gh-aw || stop "namestitev gh-aw"
gh aw compile || stop "gh aw compile"

korak "3. commit in push"
git add -A
git diff --cached --quiet || git commit -m "gh aw compile: agentni pregled in analiza neuspeha"
git push || stop "git push"

korak "4. pospravi star PR in čakajoče izdaje"
gh pr close 1 --delete-branch 2>/dev/null || echo "PR #1 je že zaprt"
for id in $(gh run list --workflow izdaja.yml --status waiting --json databaseId --jq '.[].databaseId'); do
  gh run cancel "$id" || true
done

korak "5. skrivnosti in spremenljivke"
gh secret list
gh variable list

korak "6. workflowi na GitHubu"
gh workflow list --all

korak "7. demo: ponastavi in pripravi"
./demo.sh ponastavi --vse
./demo.sh priprava || stop "demo.sh priprava"

korak "KONEC"
echo "Počakaj ~20 min, nato ./demo.sh stanje"
