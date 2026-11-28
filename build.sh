#!/bin/sh
# Builds TindaTrack.jar using the JDK (no Maven or IDE needed).
set -e
cd "$(dirname "$0")"
rm -rf build
mkdir -p build/classes
javac -source 8 -target 8 -nowarn -encoding UTF-8 -d build/classes -sourcepath src/main/java src/main/java/tindatrack/Main.java
printf "Main-Class: tindatrack.Main\n" > build/manifest.txt
jar cfm TindaTrack.jar build/manifest.txt -C build/classes .
echo "Build complete: TindaTrack.jar"
