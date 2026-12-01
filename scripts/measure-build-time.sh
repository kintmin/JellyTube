#!/usr/bin/env bash
#
# 모듈을 고쳤을 때 :android:app:assembleDebug 가 얼마나 걸리는지 잰다.
#
# **복원도 변경이다.** 재고 나서 git 으로 되돌린 파일은 다음 빌드에서 다시 컴파일되므로, 되돌린
# 뒤 재지 않는 빌드를 한 번 넣지 않으면 뒤에 오는 측정이 2~5배로 부푼다.
#
# 쓰기: bash scripts/measure-build-time.sh
set -u
cd "$(dirname "$0")/.." || exit 1

case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) GRADLE=./gradlew.bat ;;
  *) GRADLE=./gradlew ;;
esac

TARGET=${TARGET:-:android:app:assembleDebug}
FILES=(
  "shared/domain/src/commonMain/kotlin/com/kintmin/domain/playlist/usecase/AddNewPlaylistUseCase.kt"
  "shared/data/src/commonMain/kotlin/com/kintmin/data/local_db/database/JellyTubeMigrations.kt"
  "shared/presentation/src/commonMain/kotlin/com/kintmin/presentation/ui/audio_media_detail/AudioMediaDetailViewModel.kt"
  "android/app/src/main/java/com/kintmin/jellytube/JellyTubeApplication.kt"
)
LABELS=("shared:domain" "shared:data" "shared:presentation" "android:app")

build() { "$GRADLE" "$TARGET" -q >/dev/null 2>&1; }

timed() {
  local start end
  start=$(date +%s)
  build
  end=$(date +%s)
  echo "$((end - start))"
}

for f in "${FILES[@]}"; do
  [ -f "$f" ] || { echo "측정 대상이 없다 — 파일이 옮겨졌다: $f"; exit 1; }
done

# 재고 나서 git checkout 으로 되돌리므로 고치던 내용이 있으면 사라진다.
[ -z "$(git status --porcelain -- "${FILES[@]}")" ] || {
  echo "측정 대상 파일에 커밋하지 않은 변경이 있다 — 되돌리면 사라지므로 멈춘다"
  exit 1
}

echo "대상: $TARGET"
echo "=== 워밍업 ==="
build

printf '%-22s %3ds\n' "변경 없음" "$(timed)"

echo "=== 한 모듈씩 ==="
for i in "${!FILES[@]}"; do
  printf '\n' >> "${FILES[$i]}"
  printf '%-22s %3ds\n' "${LABELS[$i]}" "$(timed)"
  git checkout -- "${FILES[$i]}"
  build
done

echo "=== 네 모듈 한꺼번에 ==="
for f in "${FILES[@]}"; do printf '\n' >> "$f"; done
printf '%-22s %3ds\n' "동시" "$(timed)"
for f in "${FILES[@]}"; do git checkout -- "$f"; done
build

echo "=== 작업 디렉터리 (깨끗해야 한다) ==="
git status --porcelain "${FILES[@]}"
