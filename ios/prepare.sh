#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
base=https://github.com/k2-fsa/sherpa-onnx/releases/download
fetch() {
  curl -fL --retry 3 "$base/$1" -o "$tmp/archive"
  echo "$2  $tmp/archive" | shasum -a 256 -c -
}
mkdir -p Vendor Models
fetch v1.12.14/sherpa-onnx-v1.12.14-ios-no-tts.tar.bz2 540063bb98c5b9b3337acc16a9798f9c1c583d7a13c7e8e748db52a0eb8ee299
tar xjf "$tmp/archive" -C "$tmp"
cp -RL "$tmp/build-ios-no-tts/sherpa-onnx.xcframework" Vendor/
cp -RL "$tmp/build-ios-no-tts/ios-onnxruntime/1.17.1/onnxruntime.xcframework" Vendor/
if [[ ${1:-} == --runtime-only ]]; then exit 0; fi
name=sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17
fetch asr-models/$name.tar.bz2 f6b2a72ebcb1ac7a764d4cfccd886e6bcb2a95c4657c2199d0ba95ed4b9ea71a
tar xjf "$tmp/archive" -C "$tmp" "$name/model.int8.onnx" "$name/tokens.txt" "$name/LICENSE"
cp "$tmp/$name/"{model.int8.onnx,tokens.txt,LICENSE} Models/
