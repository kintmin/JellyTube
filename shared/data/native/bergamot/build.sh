#!/usr/bin/env bash
# 가사 번역 엔진(mozilla/translations 의 inference)을 JNI 입구와 함께 .so 하나로 빌드한다.
#   build.sh android <abi> <출력 폴더>   → libjellytube_translate.so
#   build.sh id                          → 이 레시피로 만든 결과의 Release 파일 이름 앞부분
#   build.sh ndk-version                 → 앱이 고정한 NDK 버전
set -euo pipefail

COMMIT=69c16b73f5e907466799d79e14b8df2241479c41
HERE=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$HERE/../../../.." && pwd)
SRC=${BERGAMOT_SRC:-$HERE/build/src}
SENTENCEPIECE=inference/marian-fork/src/3rd_party/sentencepiece
SUBMODULES=(inference/3rd_party/ssplit-cpp "$SENTENCEPIECE" inference/marian-fork/src/3rd_party/ruy
  inference/marian-fork/src/3rd_party/simd_utils)

fetch() {
  if [[ ! -d $SRC/.git ]]; then
    git init -q "$SRC"
    git -C "$SRC" remote add origin https://github.com/mozilla/translations.git
    git -C "$SRC" sparse-checkout set inference
    git -C "$SRC" fetch -q --depth 1 --filter=blob:none origin "$COMMIT"
    git -C "$SRC" checkout -q FETCH_HEAD
    git -C "$SRC" submodule update -q --init --recursive --depth 1 -- "${SUBMODULES[@]}"
  fi
  if [[ $(git -C "$SRC" rev-parse HEAD) != "$COMMIT" ]]; then
    echo "$SRC 는 $COMMIT 이 아니다 — 지우고 다시 돌린다" >&2
    exit 1
  fi
  if ! git -C "$SRC/$SENTENCEPIECE" apply --reverse --check "$HERE/sentencepiece.patch" 2>/dev/null; then
    git -C "$SRC/$SENTENCEPIECE" apply "$HERE/sentencepiece.patch"
  fi
}

CONFIG=$ROOT/buildSrc/src/main/java/com/kintmin/buildSrc/AppConfiguration.kt
min_sdk() { sed -n 's/.*MIN_SDK = \([0-9]*\).*/\1/p' "$CONFIG"; }
ndk_version() { sed -n 's/.*NDK_VERSION = "\(.*\)".*/\1/p' "$CONFIG"; }

android() {
  local abi=$1 out=$2 b=$HERE/build/android-$1
  [[ $abi == arm64-v8a ]] || { echo "엔진의 SIMD 계층이 64비트 ARM 만 다룬다" >&2; exit 1; }
  # ANDROID_NDK_HOME 은 쓰지 않는다 — GitHub 러너가 기본 NDK 로 미리 잡아 둔다.
  local ndk=$ANDROID_HOME/ndk/$(ndk_version)
  fetch
  # 내장 PCRE2 는 ExternalProject 라 이 값이 없으면 플랫폼 기본 생성기로 따로 설정된다.
  export CMAKE_GENERATOR=Ninja
  # clog(ruy 가 고정한 cpuinfo)와 내장 PCRE2 가 CMake 3.5 미만을 선언해 CMake 4 가 설정을 거부한다.
  # PCRE2 의 따로 도는 설정에도 닿게 -D 가 아니라 환경 변수로 넘긴다.
  export CMAKE_POLICY_VERSION_MINIMUM=3.5
  # marian 이 CMAKE_CXX_FLAGS 를 덮어쓰고 ARM 정의를 제 디렉터리에만 걸어, 엔진 쪽 소스가 x86 경로로 빠진다.
  cmake -S "$SRC/inference" -B "$b" -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="$abi" -DANDROID_PLATFORM="android-$(min_sdk)" -DCMAKE_BUILD_TYPE=Release \
    -DBUILD_ARCH=armv8-a -DGIT_SUBMODULE=OFF -DCOMPILE_TESTS=OFF \
    -DSSPLIT_USE_INTERNAL_PCRE2=ON -DUSE_ONNX_SGEMM=OFF -DUSE_WASM_COMPATIBLE_SOURCE=OFF \
    -DCMAKE_CXX_FLAGS="-DARM -DFMA -DSSE -flax-vector-conversions -include fenv.h" \
    -DCMAKE_PROJECT_INCLUDE="$HERE/android.cmake" \
    -DCMAKE_PROJECT_bergamot_translator_INCLUDE="$HERE/jni.cmake"
  cmake --build "$b" --target jellytube_translate
  mkdir -p "$out"
  cp "$b/libjellytube_translate.so" "$out/"
}

id() {
  local hash
  hash=$( { echo "$COMMIT"; cat "$HERE/build.sh" "$HERE/android.cmake" "$HERE/jni.cmake" "$HERE/jni.cpp" \
    "$HERE/sentencepiece.patch"; min_sdk; ndk_version; } | sha256sum | cut -c1-12)
  echo "$hash"
}

case ${1:-} in
  android) android "$2" "$3" ;;
  id) id ;;
  ndk-version) ndk_version ;;
  *) sed -n '2,5p' "$0"; exit 1 ;;
esac
