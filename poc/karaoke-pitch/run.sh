#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export PYTHONUTF8=1 HF_HUB_DISABLE_SYMLINKS_WARNING=1
PY=./.venv/Scripts/python
mkdir -p audio models out

if [ ! -f audio/song.wav ]; then
  FF=$($PY -c "import imageio_ffmpeg;print(imageio_ffmpeg.get_ffmpeg_exe())")
  ./.venv/Scripts/yt-dlp -q -f bestaudio --ffmpeg-location "$FF" -x --audio-format wav -o "audio/song.%(ext)s" KZSy8WEdAiA
fi

$PY - <<'EOF'
import os, shutil
from huggingface_hub import hf_hub_download
for r, f in [("Scicom-intl/rmvpe-onnx", "rmvpe.onnx"), ("Scicom-intl/rmvpe-onnx", "pitch_onnx.py"),
             ("Scicom-intl/fcpe-onnx", "fcpe.onnx"), ("audiojs/scnet", "scnet.int8.onnx"),
             ("audiojs/mel-roformer", "mel-roformer.fp16.onnx")]:
    if not os.path.exists(f"models/{f}"):
        shutil.copy(hf_hub_download(r, f), f"models/{f}")
EOF

$PY pitch.py fcpe audio/song.wav
$PY pitch.py rmvpe audio/song.wav
[ -f out/vocals_scnet.wav ] || $PY separate.py scnet
$PY pitch.py fcpe out/vocals_scnet.wav

if [ "${1:-}" = ref ]; then
  [ -f out/vocals_melroformer.wav ] || $PY separate.py melroformer
  $PY pitch.py rmvpe out/vocals_melroformer.wav
  $PY compare.py vocals_melroformer_rmvpe
else
  $PY compare.py
fi
