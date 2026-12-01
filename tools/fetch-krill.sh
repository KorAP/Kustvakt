#!/bin/sh
set -eu

pom=$1
destination=$2
revision=${KRILL_REVISION:-$(sed -n 's|.*<krill.revision>\([^<]*\)</krill.revision>.*|\1|p' "$pom")}
version=${KRILL_VERSION:-$(sed -nE 's|.*<krill.version>[[(]?([^,<]+).*|\1|p' "$pom")}

archive=$(mktemp)
trap 'rm -f "$archive"' EXIT
if [ -n "$revision" ]; then
    curl -fsSL "https://korap.ids-mannheim.de/gerrit/plugins/gitiles/KorAP/Krill/+archive/$revision.tar.gz" -o "$archive"
    mkdir -p "$destination"
    tar -xzf "$archive" -C "$destination"
else
    : "${version:?Set the Krill version in pom.xml or KRILL_VERSION}"
    curl -fsSL "https://codeload.github.com/KorAP/Krill/tar.gz/refs/tags/v$version" -o "$archive"
    mkdir -p "$destination"
    tar -xzf "$archive" --strip-components=1 -C "$destination"
fi
