#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
v="${1:-$(cat VERSION)}"
apk="releases/plain-$v.apk"
[[ -f "$apk" ]] || { echo "$apk is missing. Run ./release.sh first." >&2; exit 1; }
notes="$(awk -v h="## $v " 'index($0,h)==1{f=1;next} /^## /{f=0} f' CHANGELOG.md)"
git push -q origin main "v$v"
gh release create "v$v" "$apk" --verify-tag --title "Plain $v" --notes "$notes"
