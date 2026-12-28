#!/bin/sh
# Signs the files that GitHub built, and packs them for Maven Central: scripts/sign_java.sh <folder> <key id>
set -eu
[ $# = 2 ] || { sed -n 2p "$0" >&2; exit 1; }
cd "$1"
bundle=$PWD/bundle.zip
[ ! -e "$bundle" ] || { echo "$bundle is there already" >&2; exit 1; }
find . -type f \( -name '*.jar' -o -name '*.pom' -o -name '*.module' \) > files.txt
[ -s files.txt ] || { echo "There are no packages in $1" >&2; exit 1; }
while read -r file <&3; do
    [ "$(cat "$file.sha256")" = "$(shasum -a 256 "$file" | cut -d ' ' -f 1)" ] || { echo "$file isn't what was built" >&2; exit 1; }
    # The ! keeps gpg from signing with a subkey, which Maven Central can't check.
    gpg --local-user "$2!" --yes --armor --detach-sign "$file"
    gpg --verify "$file.asc" "$file"
done 3< files.txt
zip -q -r "$bundle" . -x 'files.txt' '*/maven-metadata.xml*'
rm files.txt
echo "Upload $bundle"
