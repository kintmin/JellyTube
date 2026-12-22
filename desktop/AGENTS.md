## Module: desktop

**Role**: Compose Desktop 앱. 파일 공유의 **보내는 쪽**과 기기 탐색을 맡는다.

---

## 여기 두지 않는 것

- 파일 공유 프로토콜 상수·DTO → `shared:file-share`
- 색·글자·모서리 값 → `shared:designsystem` 의 테마. 모바일과 같은 `JellyTubeTheme` 을 쓴다

의존은 `shared:file-share` 와 `shared:designsystem` 둘이다. 보내는 쪽에 필요한 나머지는 이 모듈에 둔다 — 공유 모듈을 새로
의존하기 전에 루트 `AGENTS.md` 의 의존성 방향을 본다.

---

## 파일 공유에서의 자리

이 앱은 **보내는 쪽**이다. 받는 쪽은 모바일 앱이고, 받는 서버는 `shared:data` 가 갖는다.

- **포트·서비스 이름·엔드포인트 경로를 여기에 적지 않는다.** 전부 `shared:file-share` 에서
  가져온다. 한쪽만 바뀌면 탐색이 조용히 0건이 되거나 업로드가 거절된다.
- 받는 기기가 검증하는 것(파일 이름·길이 등)은 보내는 쪽이 **반드시 실어 보낸다.** 무엇을
  검증하는지는 받는 쪽 모듈이 정한다.
