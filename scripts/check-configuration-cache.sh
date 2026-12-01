#!/usr/bin/env bash
#
# 주요 태스크가 configuration cache 를 저장·재사용하는지 본다.
#
# `discarded` 가 보이면 그 태스크가 캐시를 막는다 — 경고가 아니라 **빌드가 실패한다.** 커스텀
# 태스크를 더하거나 AGP·Gradle 을 올린 뒤에 돌린다.
#
# 판정은 캐시 결과로만 한다. 태스크 실행이 실패해도(예: verifyFrameTiming 은 기기 결과 파일이 있어야
# 한다) 설정은 이미 저장된 뒤이므로 통과다. 캐시 기록이 없거나(실행이 안 됨) 설정 단계에서 실패하면
# 실패다.
#
# `:desktop:packageDmg` 와 iOS 프레임워크 링크는 macOS 전용이라 여기에 없다. macOS 에서는
# TASKS 로 넘긴다: TASKS=":desktop:packageDmg" bash scripts/check-configuration-cache.sh
set -u
cd "$(dirname "$0")/.." || exit 1

# gradlew.bat 은 저장소에 항상 있으므로 파일 유무가 아니라 OS 로 고른다.
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) GRADLE=./gradlew.bat ;;
  *) GRADLE=./gradlew ;;
esac

# 한 줄에 한 호출. 줄 안의 여러 태스크는 한 번에 부른다.
DEFAULT_TASKS="
:android:app:assembleDebug
:android:benchmark:verifyFrameTiming
:ios:shared:verifyDeepLinkScheme :ios:shared:verifyBonjourServices
:desktop:compileKotlin
:android:app:verifyReleaseKeepRules
:android:app:assembleBenchmarkRelease
:android:app:assembleRelease
:desktop:packageMsi :desktop:packageExe
"

failed=0
while read -r line; do
  [ -z "$line" ] && continue
  # shellcheck disable=SC2086
  out=$("$GRADLE" $line 2>&1)
  result=$(printf '%s' "$out" | grep -oE 'BUILD (SUCCESSFUL|FAILED)' | tail -1)
  cache=$(printf '%s' "$out" | grep -oE 'Configuration cache entry [a-z]+' | tail -1)
  printf '%-62s %-17s %s\n' "$line" "${result:-?}" "${cache:-(캐시 기록 없음)}"
  if [ -z "$cache" ] || [ "${cache#*discarded}" != "$cache" ] ||
    { [ "$result" != "BUILD SUCCESSFUL" ] && ! printf '%s' "$out" | grep -q "Execution failed for task"; }; then
    failed=1
    printf '%s' "$out" | grep -E "cannot serialize|^- Task" | head -4
  fi
done <<< "${TASKS:-$DEFAULT_TASKS}"

exit "$failed"
