#!/usr/bin/env bash
# 앱과 실은 프레임워크가 빌드 머신의 경로로 라이브러리를 부르지 않는지 본다. 기기에는 그 경로가 없어
# dyld 가 앱 코드보다 먼저 죽이고 Sentry 에도 남지 않는다. 시뮬레이터는 Mac 경로를 읽어 드러나지 않는다.
# OS 의 것(/System/Library, /usr/lib)과 rpath 로 찾는 것(@rpath 등)만 받는다.
# 쓰는 법: check-ios-linked-libraries.sh <.app 경로>
set -euo pipefail

app=$1
binaries=("$app/$(basename "$app" .app)")
for framework in "$app"/Frameworks/*.framework; do
  [[ -e "$framework" ]] && binaries+=("$framework/$(basename "$framework" .framework)")
done

status=0
for binary in "${binaries[@]}"; do
  # 동적 라이브러리는 otool -L 에 자기 install name 도 싣는다. 부르는 것이 아니라 빼고, dyld 는 부르는 쪽의
  # 경로로 찾는다. 첫 줄은 파일 이름이다.
  own_id=$(otool -D "$binary" | tail -n +2 | awk '{print $1}')
  libraries=$(otool -L "$binary" | tail -n +2 | awk '{print $1}' | { grep -vxF -- "$own_id" || true; })
  [[ -n "$libraries" ]] || { echo "::error::$binary 가 부르는 라이브러리를 읽지 못했다"; exit 1; }
  while read -r library; do
    case "$library" in
      /System/Library/* | /usr/lib/* | @*) ;;
      *) echo "::error::${binary#"$app"/} 가 기기에 없는 $library 를 부른다"; status=1 ;;
    esac
  done <<< "$libraries"
done
exit $status
