#!/bin/sh
cd "$(dirname "$0")"
[ -f TindaTrack.jar ] || ./build.sh
java -jar TindaTrack.jar
