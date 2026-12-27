#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p app/libs app/src/main/assets
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
fetch() {
    curl -fL --retry 3 "$1" -o "$tmp/$2"
    echo "$3  $tmp/$2" | sha256sum -c -
}
fetch https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.17.1/onnxruntime-android-1.17.1.aar ort.aar 35fc867b4d50942da3058f196d74c5669b4b34228794702cf15a05a4bd0b77c4
unzip -p "$tmp/ort.aar" classes.jar > "$tmp/ort.jar"
mv "$tmp/ort.jar" app/libs/
base=https://github.com/k2-fsa/sherpa-onnx/releases/download
name=sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17
curl -fL --retry 3 "$base/v1.12.14/sherpa-onnx-1.12.14.aar" -o "$tmp/sherpa.aar"
echo "5a629a899888cb2760e245d9d5340858b15591aee7fa13644cf57199ff2829b9  $tmp/sherpa.aar" | sha256sum -c -
mv "$tmp/sherpa.aar" app/libs/
if [[ ${1:-} == --runtime-only ]]; then exit 0; fi
curl -fL --retry 3 "$base/asr-models/$name.tar.bz2" -o "$tmp/model.tar.bz2"
echo "f6b2a72ebcb1ac7a764d4cfccd886e6bcb2a95c4657c2199d0ba95ed4b9ea71a  $tmp/model.tar.bz2" | sha256sum -c -
tar xjf "$tmp/model.tar.bz2" -C "$tmp" "$name/model.int8.onnx" "$name/tokens.txt" "$name/LICENSE" "$name/test_wavs"
mkdir -p app/src/androidTest/assets
mv "$tmp/$name/"{model.int8.onnx,tokens.txt,LICENSE} app/src/main/assets/
python3 - "$tmp/$name/test_wavs" <<'PYTHON'
import wave, sys, pathlib
for code in ["ja","en","ko","zh"]:
    with wave.open(str(pathlib.Path(sys.argv[1])/(code+".wav"))) as data:
        assert data.getframerate()==16000 and data.getnchannels()==1 and data.getsampwidth()==2
        pathlib.Path("app/src/androidTest/assets",code+".pcm").write_bytes(data.readframes(102400))
PYTHON
