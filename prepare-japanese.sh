#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p app/libs app/src/main/assets/jako
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
fetch() {
    curl -fL --retry 3 "$1" -o "$tmp/$2"
    echo "$3  $tmp/$2" | sha256sum -c -
}
model=https://huggingface.co/sappho192/aihub-ja-ko-translator/resolve/main/onnx
fetch "$model/encoder_model.onnx" encoder_model.onnx 7f7430ed0259543513c2ee1adea8d666f78894568b6103912f58ccc236997780
fetch "$model/decoder_with_past_model.onnx" past.onnx 392332e187e6dd7e8193aad1347b81c18617385f2576ad458466cd5bfbab1866
fetch https://huggingface.co/cl-tohoku/bert-base-japanese-v2/resolve/main/vocab.txt vocab.txt e21d5c1dbce89cc21bf82a9940656214d5313035f7d567f9654aefa320cf64d5
fetch https://huggingface.co/skt/kogpt2-base-v2/resolve/main/tokenizer.json tokenizer.json e0fa8faff40e3cc7a8e1a79c999b8861971993e8aa674924042eebe6551bb45f

python3 -m venv "$tmp/convert"
"$tmp/convert/bin/pip" install onnxruntime==1.32.0 onnx==1.24.0
"$tmp/convert/bin/python" - "$tmp" <<'PY'
import json, os, sys
from onnxruntime.quantization import quantize_dynamic, QuantType
os.chdir(sys.argv[1])
for name in ("encoder_model","past"):
    quantize_dynamic(name+".onnx", name+"-int8.onnx", per_channel=True,
                     weight_type=QuantType.QInt8, op_types_to_quantize=["MatMul","Gather"])
with open("tokenizer.json",encoding="utf8") as src:
    vocab=json.load(src)["model"]["vocab"]
tokens={i:s for s,i in vocab.items()}
with open("ko.txt","w",encoding="utf8") as out:
    for i in range(len(tokens)):
        out.write(tokens[i].replace("\n"," ")+"\n")
PY
mv "$tmp/"*-int8.onnx "$tmp/vocab.txt" "$tmp/ko.txt" app/src/main/assets/jako/
