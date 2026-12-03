#!/usr/bin/env bash
# Downloads the cross-encoder used for re-ranking (ONNX export of
# cross-encoder/ms-marco-MiniLM-L-6-v2, ~23 MB quantized) plus its tokenizer.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p models
BASE=https://huggingface.co/Xenova/ms-marco-MiniLM-L-6-v2/resolve/main
curl -L --fail -o models/model.onnx "$BASE/onnx/model_quantized.onnx"
curl -L --fail -o models/tokenizer.json "$BASE/tokenizer.json"
ls -lh models
