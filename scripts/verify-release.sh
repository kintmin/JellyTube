#!/usr/bin/env bash
#
# 릴리스를 내보내기 전의 검사를 로컬에서 돌린다. CI 는 이 검사들을 하지 않는다.
#
#   ./scripts/verify-release.sh <실기기 시리얼>
#
# 기기에서 도는 것은 전부 그 시리얼의 기기에서만 돈다. R8 을 거친 앱은 .perf 로 따로 깔려 쓰던 앱을 건드리지 않는다.

set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

serial=${1:?실기기 시리얼이 필요하다. adb devices -l 로 확인한다}
[[ "$(adb -s "$serial" get-state 2>/dev/null)" == device ]] || { echo "연결된 기기가 아니다: $serial" >&2; exit 1; }
[[ "$(adb -s "$serial" shell getprop ro.kernel.qemu | tr -d '\r')" != 1 ]] || { echo "에뮬레이터다. 실기기가 필요하다: $serial" >&2; exit 1; }
# AGP 의 connected 태스크는 이 값이 없으면 붙어 있는 모든 기기에 설치한다.
export ANDROID_SERIAL=$serial

case "$(uname -s)" in
  MINGW* | MSYS* | CYGWIN*) gradle=./gradlew.bat ;;
  *) gradle=./gradlew ;;
esac

# 무선 adb 에서는 다 통과해도 Gradle 이 실패로 끝나는 일이 있어, 종료 코드가 아니라 결과 XML 로 판정한다.
run_on_device() {
  local results=$1 suites; shift
  rm -rf "$results"
  "$gradle" "$@" || echo "Gradle 은 실패로 끝났다. 결과 XML 로 판정한다."
  suites=$(find "$results" -name 'TEST-*.xml' -exec cat {} + 2>/dev/null | grep -oE '<testsuite [^>]*>' || true)
  grep -qE ' tests="[1-9]' <<< "$suites" || { echo "기기 테스트가 돌지 않았다: $*" >&2; return 1; }
  ! grep -qE ' (failures|errors)="[1-9]' <<< "$suites" || { echo "기기 테스트가 실패했다: $results" >&2; return 1; }
}

echo "== 1/4 빌드 판정 로직"
"$gradle" -p buildSrc test

# compileCommonMainKotlinMetadata 는 commonMain 이 한 플랫폼에만 있는 선언을 쓰는 것을 잡는다.
echo "== 2/4 호스트 테스트와 R8 keep 규칙"
"$gradle" --continue \
  :shared:domain:testAndroidHostTest :shared:data:testAndroidHostTest \
  :shared:presentation:testAndroidHostTest :shared:log:testAndroidHostTest \
  :shared:designsystem:testAndroidHostTest :shared:music-theory:jvmTest \
  :android:app:testDebugUnitTest :desktop:test \
  compileCommonMainKotlinMetadata \
  :android:app:verifyReleaseKeepRules \
  :ios:shared:verifyDeepLinkScheme :ios:shared:verifyBonjourServices

echo "== 3/4 기기 테스트"
run_on_device shared/data/build/outputs/androidTest-results/connected \
  :shared:data:connectedAndroidDeviceTest

# R8 을 거친 앱이 뜨는지, 그 안의 Baseline Profile 이 설치되는지 함께 본다.
echo "== 4/4 R8 을 거친 앱을 기기에서 띄우기"
run_on_device android/benchmark/build/outputs/androidTest-results/connected/benchmarkRelease \
  :android:benchmark:connectedBenchmarkReleaseAndroidTest -Pbenchmark=Startup

echo "릴리스 검사를 모두 통과했다"
