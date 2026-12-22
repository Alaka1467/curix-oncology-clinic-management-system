#!/bin/sh
mkdir -p out && javac -cp "lib/*" -d out $(find src -name '*.java')
