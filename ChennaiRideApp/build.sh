#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
rm -rf out
mkdir -p out

find src -name "*.java" > sources.txt
javac --release 17 -d out @sources.txt
rm -f sources.txt

echo "Build succeeded (Java 17)."
java -cp out com.ridehailing.app.ChennaiRideApp "$@"
java -cp out com.ridehailing.check.SelfCheck
