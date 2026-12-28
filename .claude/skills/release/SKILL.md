---
name: release
description: 새 버전의 release 브랜치를 준비한다. 버전 올리기, 실기기에서 Baseline Profile 생성, 테스트와 R8 검사와 기기 테스트까지 로컬에서 돌린다. "/release 2.4.0", "릴리스 준비", "새 버전 준비" 요청 시 사용.
argument-hint: <버전>
---

# 릴리스 준비

**이 스킬이 있는 이유는 CI 가 이 검사들을 하지 않아서다.** 건너뛴 단계는 아무도 잡지 않고 그대로
출시된다. 브랜치와 병합 규칙은 루트 `AGENTS.md` §11 이 갖는다.

준비할 버전: $ARGUMENTS

버전이 비어 있으면 묻는다.

## 1. 실기기부터 확인한다

`adb devices -l` 로 **Android 실기기**를 찾는다. 에뮬레이터는 쓰지 않는다.

- **실기기가 없으면 없다고 알리고, 연결했다는 답을 받을 때까지 멈춰서 기다린다.** 프로필을 건너뛰거나
  예전 프로필로 넘어가지 않는다.
- 사용자가 이번 릴리스에 쓰라고 한 기기가 아니면, 한 대뿐이어도 모델명을 말하고 써도 되는지 묻는다.
  기기에 앱을 깔고 화면을 켠다.
- 무선 디버깅은 시리얼이 바뀌므로 단계마다 모델로 다시 확인한다.

iOS 실기기 테스트는 하지 않는다. 마지막 보고에 하지 않았다고 적는다.

## 2. 브랜치와 버전

작업 폴더에 커밋하지 않은 변경이 있으면 멈추고 묻는다.

```bash
git fetch origin --tags
git checkout -b release/<버전> origin/develop
```

데스크톱 버전은 따로 간다. `desktop/build.gradle.kts` 가 의존하는 모듈을 보고, 마지막 `desktop/v*` 태그
뒤로 `desktop` 과 그 모듈에 사용자가 겪는 변경이 있으면 함께 올린다. 올릴지 애매하면 변경 목록을 보여
주고 묻는다.

```bash
./scripts/bump-version.sh <버전> [데스크톱 버전]
```

커밋: `release/<버전> 으로 버전을 올린다`

## 3. Baseline Profile

```bash
./scripts/generate-baseline-profile.sh <시리얼>
```

`android/app/src/release/generated/baselineProfiles/` 의 두 파일이 바뀌었는지 `git diff --stat` 으로 본다.
크게 줄었으면 앱이 첫 화면까지 못 간 것일 수 있으니 커밋하지 않고 원인을 본다.

커밋: `release/<버전> 시작 경로가 바뀐 만큼 Baseline Profile 을 다시 뽑는다`

## 4. 검사

프로필까지 커밋한 뒤에 돌린다. 출시할 코드와 검사한 코드가 같아야 한다.

```bash
./scripts/verify-release.sh <시리얼>
```

실패하면 고쳐서 커밋하고 **처음부터 다시** 돌린다. 기기 테스트를 다시 돌리면 결과 XML 이 지워지므로
먼저 읽는다. 통과하지 못한 채로 5 단계에 가지 않는다.

## 5. 보고하고 묻는다

버전, 프로필을 뽑은 기기, 검사 결과, 하지 않은 것을 표로 보고한다. **push 와 main 으로 가는 PR 은
사용자가 답한 뒤에 한다** — 그 PR 이 병합되면 CI 가 바로 출시한다.

PR 제목은 `release/<버전> 으로 버전을 올린다`, 본문은 Android·iOS·desktop 의 버전 변화와 프로필을 뽑은
기기다. merge commit 으로 병합한다.
