#!/usr/bin/env bash
# Compila ZXLauncher y genera dist/zxlauncher.jar (necesita un JDK 8 o superior).
set -e
cd "$(dirname "$0")"
rm -rf out dist && mkdir -p out dist
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -d out $(find src -name "*.java")
jar cfm dist/zxlauncher.jar manifest.mf -C out . -C resources .
echo "Listo: dist/zxlauncher.jar  ->  java -jar dist/zxlauncher.jar"
