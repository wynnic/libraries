#!/bin/bash
# Publishes a signed bundle at Maven Central, and waits until it is out: scripts/publish_java.sh <bundle.zip> <name>
# CENTRAL_USERNAME and CENTRAL_PASSWORD are a user token of central.sonatype.com.
set -euo pipefail
[ $# = 2 ] || { sed -n 2,3p "$0" >&2; exit 1; }
api=https://central.sonatype.com/api/v1/publisher
# From a file, so that the token isn't in the list of processes.
ask() { curl --silent --show-error --fail-with-body --header @<(printf 'Authorization: Bearer %s' "$(printf '%s:%s' "$CENTRAL_USERNAME" "$CENTRAL_PASSWORD" | base64 | tr -d '\n')") "$@"; }

# Not tried again if it fails: the first try can have arrived.
id=$(ask --form bundle=@"$1" "$api/upload?publishingType=AUTOMATIC&name=$2")
echo "Uploaded as $id"
for _ in $(seq 80); do
    sleep 15
    status=$(ask --request POST "$api/status?id=$id") || { echo "No answer about the status, asking again"; continue; }
    state=$(jq -r .deploymentState <<< "$status")
    echo "$state"
    case $state in
        PUBLISHED) exit 0 ;;
        FAILED) jq .errors <<< "$status" >&2; exit 1 ;;
    esac
done
echo "Not out after 20 minutes. Look at https://central.sonatype.com/publishing/deployments before you try again." >&2
exit 1
