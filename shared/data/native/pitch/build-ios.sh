#!/bin/sh
# Xcode 빌드 페이즈가 RUST_TARGET 을 넘겨 부른다. iOS 는 실행 중에 받은 네이티브 코드를 열 수 없어
# ONNX Runtime 을 앱에 정적으로 링크한다 — ort.yml 이 Release 에 올린 xcframework 를 받아 고정 해시로 대조한다.
set -eu
# Xcode 가 띄우는 셸은 로그인 셸이 아니라 rustup 경로가 없다.
export PATH="$HOME/.cargo/bin:$PATH"
cd "$(dirname "$0")"

ORT_ZIP=1.30.0-cdc72aca7c6a-onnxruntime.xcframework.zip
ORT_SHA256=af74c493cd13b189092e011492b06e2223eae6d8db6931053c6b53e0681aaa6e
ORT_DIR=target/ort

if [ "$(cat "$ORT_DIR/installed" 2>/dev/null)" != "$ORT_ZIP" ]; then
  rm -rf "$ORT_DIR"
  mkdir -p "$ORT_DIR"
  curl -fsSL --retry 3 -o "$ORT_DIR/ort.zip" "https://github.com/kintmin/jellytube-releases/releases/download/ort/$ORT_ZIP"
  echo "$ORT_SHA256  $ORT_DIR/ort.zip" | shasum -a 256 -c -
  unzip -q "$ORT_DIR/ort.zip" -d "$ORT_DIR"
  rm "$ORT_DIR/ort.zip"
  echo "$ORT_ZIP" > "$ORT_DIR/installed"
fi

export ORT_IOS_XCFWK_PATH="$PWD/$ORT_DIR/onnxruntime.xcframework"
cargo rustc --release --target "$RUST_TARGET" --lib --crate-type staticlib
