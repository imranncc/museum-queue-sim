#!/bin/sh
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac --release 21 -d "$out" src/*.java
java -cp "$out" MuseumQueueSim "$@"
