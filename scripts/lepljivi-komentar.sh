#!/usr/bin/env bash
# Objavi ali posodobi en sam komentar v PR, prepoznan po oznaki <!-- ime -->.
# Uporaba: lepljivi-komentar.sh <številka PR> <ime oznake> <datoteka z vsebino>
set -euo pipefail
PR="$1"; IME="$2"; DATOTEKA="$3"
id=$(gh api "repos/${GITHUB_REPOSITORY}/issues/${PR}/comments" --paginate \
  --jq "[.[] | select(.body | startswith(\"<!-- ${IME} -->\"))] | last | .id // empty")
if [ -n "$id" ]; then
  gh api -X PATCH "repos/${GITHUB_REPOSITORY}/issues/comments/${id}" -F body=@"$DATOTEKA" > /dev/null
else
  gh pr comment "$PR" --body-file "$DATOTEKA"
fi
