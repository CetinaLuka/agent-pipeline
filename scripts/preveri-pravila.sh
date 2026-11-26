#!/usr/bin/env bash
# Pravila iz AGENTS.md, ki jih je najlažje preveriti z grep. Napake izpiše v obliki
# GitHub opomb (::error), da so vidne v PR-ju in berljive za agenta.
set -uo pipefail
napake=0
opozori() { echo "::error file=$1,line=$2::$3"; napake=$((napake + 1)); }

# Testov ne izklapljamo, da bi bil cevovod zelen.
while IFS=: read -r f l _; do opozori "$f" "$l" "Izklopljen test (@Disabled) ni dovoljen (AGENTS.md › Prepovedi)."; done \
  < <(grep -rn "@Disabled" backend/src/test 2>/dev/null)
while IFS=: read -r f l _; do opozori "$f" "$l" "test.only / test.skip ni dovoljen v funkcijskih testih."; done \
  < <(grep -rnE "test\.(only|skip)\(" e2e/testi 2>/dev/null)

# Spletna konzola H2 mora biti izklopljena.
if ! grep -q "^spring.h2.console.enabled=false" backend/src/main/resources/application.properties; then
  opozori backend/src/main/resources/application.properties 1 "Spletna konzola H2 mora biti izklopljena (AGENTS.md › Tehnologije)."
fi

# V repozitoriju ne puščamo dnevnikov, posnetkov in lokalnih predpomnilnikov.
while read -r f; do opozori "$f" 1 "Datoteka ne sodi v repozitorij (AGENTS.md › Prepovedi)."; done \
  < <(git ls-files | grep -E '(\.log$|\.png$|(^|/)\.m2/|(^|/)\.npm/|(^|/)\.cache/)' | grep -v '^docs/')

if [ "$napake" -gt 0 ]; then
  echo "Kršitev pravil projekta: $napake"
  exit 1
fi
echo "Pravila projekta: brez kršitev."
