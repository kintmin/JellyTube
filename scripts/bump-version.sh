#!/usr/bin/env bash
#
# Android·iOS 의 버전과 빌드 번호를 함께 올린다. 빌드 번호는 지금 값에 1 을 더한다.
# 데스크톱 버전은 둘째 인자를 줄 때만 바꾼다.
#
#   ./scripts/bump-version.sh 2.4.0 [1.0.5]

set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."
readonly CONFIG=buildSrc/src/main/java/com/kintmin/buildSrc/AppConfiguration.kt
readonly PBXPROJ=ios/app/JellyTubeIos.xcodeproj/project.pbxproj

fail() { echo "$1" >&2; exit 1; }
value() { sed -n "s/^ *const val $1 = \"\{0,1\}\([^\"]*\)\"\{0,1\}\$/\1/p" "$CONFIG"; }

# 새 버전이 형식에 맞고, 지금보다 높고, 아직 태그가 없는지 본다.
check_version() {
  local new=$1 current=$2 tag=$3
  [[ "$new" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "버전은 2.4.0 처럼 숫자 세 마디다: $new"
  perl -e '@n = split /\./, $ARGV[0]; @c = split /\./, $ARGV[1];
    for (0..2) { exit 0 if $n[$_] > $c[$_]; exit 1 if $n[$_] < $c[$_] } exit 1' "$new" "$current" ||
    fail "새 버전($new)이 지금 버전($current)보다 높지 않다"
  ! git rev-parse -q --verify "refs/tags/$tag" >/dev/null || fail "$tag 태그가 이미 있다"
}

mobile=${1:?새 버전이 필요하다. 예: ./scripts/bump-version.sh 2.4.0}
desktop=${2:-}
code=$(($(value VERSION_CODE) + 1))

check_version "$mobile" "$(value VERSION_NAME)" "mobile/v$mobile"
[[ -z "$desktop" ]] || check_version "$desktop" "$(value DESKTOP_VERSION_NAME)" "desktop/v$desktop"

perl -pi -e "s/(const val VERSION_NAME = )\".*\"/\$1\"$mobile\"/; s/(const val VERSION_CODE = )\\d+/\${1}$code/" "$CONFIG"
perl -pi -e "s/(MARKETING_VERSION = ).*;/\${1}$mobile;/; s/(CURRENT_PROJECT_VERSION = ).*;/\${1}$code;/" "$PBXPROJ"
[[ -z "$desktop" ]] || perl -pi -e "s/(const val DESKTOP_VERSION_NAME = )\".*\"/\$1\"$desktop\"/" "$CONFIG"

echo "mobile $(value VERSION_NAME) ($(value VERSION_CODE)), desktop $(value DESKTOP_VERSION_NAME)"
