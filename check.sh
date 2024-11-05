#!/bin/sh
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac --release 21 -Xlint:all -Werror -d "$out" src/*.java tests/*.java
for file in tests/*.java; do
    name=${file##*/}
    [ "$name" = Check.java ] && continue
    [ "$#" -eq 0 ] || [ "$1.java" = "$name" ] || continue
    java -cp "$out" "${name%.java}"
    echo "PASS ${name%.java}"
done
if [ "$#" -gt 0 ]; then
    [ -f "tests/$1.java" ] && [ "$1" != Check ] || exit 2
fi
