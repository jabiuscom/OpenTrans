#!/usr/bin/env bash
# Optional native smoke test with Swift 6 on Linux x86_64.
set -euo pipefail
cd "$(dirname "$0")/../.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
name=sherpa-onnx-v1.12.14-linux-x64-shared-no-tts
curl -fL --retry 3 "https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.12.14/$name.tar.bz2" -o "$tmp/run.tar.bz2"
echo "47be6c12c030a45a5e4518980916a3da32148ace883f05f34f02042caaf2635b  $tmp/run.tar.bz2" | sha256sum -c -
tar xjf "$tmp/run.tar.bz2" -C "$tmp"
lib="$tmp/$name"
swiftc -import-objc-header ios/App/Bridge.h -I"$lib/include" -L"$lib/lib" -lsherpa-onnx-c-api \
    ios/App/{Chunk,CaptionTimeline,Speech,Translation}.swift ios/Tests/Core.swift -o "$tmp/core"
args=()
if [[ ${1:-} == --speech ]]; then
    ln -s "$PWD/app/src/main/assets" "$tmp/Models"
    args+=(app/src/androidTest/assets)
fi
LD_LIBRARY_PATH="$lib/lib" "$tmp/core" "${args[@]}"
