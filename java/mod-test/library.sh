#!/bin/sh
# Builds the library twice, as two versions, into the Maven folder that the test mods read.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
java=$here/..
for version in 0.0.0 0.0.1; do
    work=$here/build/library-$version
    mkdir -p "$work/java"
    cp -R "$java/src" "$java/settings.gradle.kts" "$java/build.gradle.kts" "$work/java/"
    cp "$java/../LICENSE" "$work/"
    sed -i.bak "s/^version = \".*\"/version = \"$version\"/" "$work/java/build.gradle.kts"
    sed -i.bak "s|placeholder-java/[0-9.]*|placeholder-java/$version|" "$work/java/src/main/java/placeholder/About.java"
    "$java/gradlew" --no-daemon -q -p "$work/java" jar
    out=$here/build/repo/placeholder/placeholder/$version
    mkdir -p "$out"
    cp "$work/java/build/libs/placeholder-$version.jar" "$out/"
    printf '<project><modelVersion>4.0.0</modelVersion><groupId>placeholder</groupId><artifactId>placeholder</artifactId><version>%s</version></project>\n' "$version" > "$out/placeholder-$version.pom"
done
