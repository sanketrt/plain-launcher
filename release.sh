#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
[[ -z "$(git status --porcelain)" ]] || { echo "Commit your changes first." >&2; exit 1; }
IFS=. read -r major minor patch < VERSION
case "${1:-}" in
    major) major=$((major+1)); minor=0; patch=0;;
    minor) minor=$((minor+1)); patch=0;;
    patch) patch=$((patch+1));;
    *) echo "Usage: ./release.sh major|minor|patch" >&2; exit 1;;
esac
v="$major.$minor.$patch"
awk '/^## Unreleased/{f=1;next} /^## /{f=0} f&&/^- /{n++} END{exit !n}' CHANGELOG.md || { echo "Add changes under Unreleased in CHANGELOG.md first." >&2; exit 1; }
! git rev-parse -q --verify "refs/tags/v$v" >/dev/null || { echo "v$v already exists." >&2; exit 1; }
trap 'git restore --staged --worktree VERSION CHANGELOG.md' ERR
echo "$v" > VERSION
sed -i "s/^## Unreleased\$/## Unreleased\n\n## $v - $(date +%F)/" CHANGELOG.md
./build.sh
git add VERSION CHANGELOG.md
git commit -qm "Release $v"
trap - ERR
git tag -a "v$v" -m "Plain $v"
mkdir -p releases
cp build/plain.apk "releases/plain-$v.apk"
echo "Released $v: $PWD/releases/plain-$v.apk"
./publish.sh "$v"
