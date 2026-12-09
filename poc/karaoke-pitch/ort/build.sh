#!/usr/bin/env bash
# ONNX Runtime 을 required_operators.config 의 연산만 넣어 빌드한다.
#   build.sh android <abi> <출력 폴더>   → libonnxruntime.so
#   build.sh ios <출력 폴더>             → onnxruntime.xcframework (정적)
#   build.sh tag                         → 이 레시피로 만든 결과를 올리는 Release 태그
#   build.sh ndk-version                 → 앱이 고정한 NDK 버전
set -euo pipefail

ORT_VERSION=1.30.0
HERE=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$HERE/../../.." && pwd)
SRC=${ORT_SRC:-$HERE/build/src}

fetch() {
  if [[ ! -d $SRC/.git ]]; then
    git clone --quiet --depth 1 --branch "v$ORT_VERSION" --recurse-submodules --shallow-submodules \
      https://github.com/microsoft/onnxruntime.git "$SRC"
  fi
  if ! git -C "$SRC" tag --points-at HEAD | grep -qx "v$ORT_VERSION"; then
    echo "$SRC 는 v$ORT_VERSION 이 아니다 — 지우고 다시 돌린다" >&2
    exit 1
  fi
  if ! git -C "$SRC" apply --reverse --check "$HERE/interop-minimal.patch" 2>/dev/null; then
    git -C "$SRC" apply "$HERE/interop-minimal.patch"
  fi
}

CONFIG=$ROOT/buildSrc/src/main/java/com/kintmin/buildSrc/AppConfiguration.kt
min_sdk() { sed -n 's/.*MIN_SDK = \([0-9]*\).*/\1/p' "$CONFIG"; }
ndk_version() { sed -n 's/.*NDK_VERSION = "\(.*\)".*/\1/p' "$CONFIG"; }
ios_target() { sed -n 's/.*IPHONEOS_DEPLOYMENT_TARGET = \(.*\);/\1/p' "$ROOT/ios/app/JellyTubeIos.xcodeproj/project.pbxproj" | sort -uV | tail -n1; }

COMMON=(--config Release --parallel --skip_tests --compile_no_warning_as_error
  --minimal_build extended --disable_ml_ops --include_ops_by_config "$HERE/required_operators.config")

android() {
  local abi=$1 out=$2
  # ANDROID_NDK_HOME 은 쓰지 않는다 — GitHub 러너가 기본 NDK 로 미리 잡아 둔다.
  local ndk=$ANDROID_HOME/ndk/$(ndk_version)
  fetch
  python3 "$SRC/tools/ci_build/build.py" --build_dir "$HERE/build/android-$abi" --update --build "${COMMON[@]}" \
    --build_shared_lib --cmake_generator Ninja --cmake_extra_defines onnxruntime_BUILD_UNIT_TESTS=OFF \
    --android --android_abi "$abi" --android_api "$(min_sdk)" --android_sdk_path "$ANDROID_HOME" --android_ndk_path "$ndk"
  mkdir -p "$out"
  cp "$HERE/build/android-$abi/Release/libonnxruntime.so" "$out/"
}

ios() {
  local out=$1 target settings b
  target=$(ios_target)
  b=$HERE/build/ios
  mkdir -p "$b"
  settings=$b/settings.json
  cat > "$settings" <<EOF
{
  "build_osx_archs": { "iphoneos": ["arm64"], "iphonesimulator": ["arm64"] },
  "build_params": {
    "base": ["--parallel", "--use_xcode", "--build_apple_framework", "--skip_tests", "--compile_no_warning_as_error",
             "--minimal_build=extended", "--disable_ml_ops", "--cmake_extra_defines=onnxruntime_BUILD_UNIT_TESTS=OFF"],
    "iphoneos": ["--ios", "--apple_deploy_target=$target"],
    "iphonesimulator": ["--ios", "--apple_deploy_target=$target"]
  }
}
EOF
  fetch
  python3 "$SRC/tools/ci_build/github/apple/build_apple_framework.py" --build_dir "$b" --config Release \
    --include_ops_by_config "$HERE/required_operators.config" "$settings"
  local xcf=$b/framework_out/onnxruntime.xcframework sysroot slice
  # 공식 패키징은 ld -r 로 한 객체에 묶는데, MLAS·KleidiAI 의 어셈블리 객체에 서브섹션 표시가 없어
  # 결과 전체가 쪼갤 수 없는 덩어리가 된다. 그러면 앱 링크가 쓰지 않는 코드를 걷어내지 못해 두 배가 된다.
  for sysroot in iphoneos iphonesimulator; do
    [[ $sysroot == iphoneos ]] && slice=ios-arm64 || slice=ios-arm64-simulator
    (cd "$b/intermediates/${sysroot}_arm64/Release/static_libraries/temp" &&
      libtool -static -no_warning_for_no_symbols -o "$xcf/$slice/onnxruntime.framework/onnxruntime" */*.o ../*.a)
  done
  mkdir -p "$out"
  rm -rf "$out/onnxruntime.xcframework"
  cp -R "$xcf" "$out/"
}

tag() {
  local hash
  hash=$( { cat "$HERE/build.sh" "$HERE/interop-minimal.patch" "$HERE/required_operators.config"; min_sdk; ndk_version; ios_target; } |
    shasum -a 256 | cut -c1-12)
  echo "ort/v$ORT_VERSION-$hash"
}

case ${1:-} in
  android) android "$2" "$3" ;;
  ios) ios "$2" ;;
  tag) tag ;;
  ndk-version) ndk_version ;;
  *) sed -n '2,6p' "$0"; exit 1 ;;
esac
