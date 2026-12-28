#!/bin/sh
# Sets the version of one library: scripts/version.sh python 0.1.0
set -eu
cd "$(dirname "$0")/.."
language=${1:-} version=${2:-}
echo "$version" | grep -Eqx '[0-9]+\.[0-9]+\.[0-9]+' || { echo "Give a language and a version, such as: python 0.1.0" >&2; exit 1; }
grep -q '^## Unreleased$' "$language/CHANGELOG.md" || { echo "Say what changed under \"## Unreleased\" in $language/CHANGELOG.md" >&2; exit 1; }
export version
case $language in
typescript)
    (cd typescript && npm version --no-git-tag-version "$version")
    about=typescript/src/about.ts
    ;;
python)
    (cd python && uv version --no-sync "$version")
    about=$(find python/src -name _about.py)
    ;;
java)
    perl -pi -e 's/^version = ".*"/version = "$ENV{version}"/' java/build.gradle.kts
    perl -pi -e 's/^(    .*implementation\("(?!com\.google)[\w.]+:\w+):[\d.]+/$1:$ENV{version}/' java/README.md
    about=$(find java/src/main -name About.java)
    ;;
esac
perl -pi -e 's|(LIBRARY = .*/)[\d.]+|$1$ENV{version}|' "$about"
today=$(date -u +%Y-%m-%d) perl -pi -e 's/^## Unreleased$/## $ENV{version} - $ENV{today}/' "$language/CHANGELOG.md"
git diff --stat
