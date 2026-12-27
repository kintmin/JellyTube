## Module: shared:designsystem

**Role**: 앱의 모양을 정하는 값 — 테마(팔레트·ColorScheme·앱 색 역할·Typography·Shape·여백)와 M3
컴포넌트의 `~Defaults`. 모바일(`shared:presentation`)과 PC(`desktop`)가 함께 쓴다.

---

## 여기 두지 않는 것

- Composable 부품 → `shared:presentation` 의 `component/core/`(앱 타입을 모르는 부품)나 `component/`.
  PC 도 쓰게 된 부품만, 앱 타입을 import 하지 않는 채로 여기로 올린다.
- 플랫폼 전용 코드. expect/actual 을 두지 않는다 — jvm 타깃까지 그대로 컴파일돼야 한다.

## 의존 제약

- **잎 모듈이다.** Compose 아티팩트 외에 어떤 모듈도 의존하지 않는다.
- **여기를 바꾸면 모바일과 PC 양쪽 릴리스 노트에 실린다** — CI 가 의존 그래프로 배포 단위를 가른다.
  한쪽만 쓰는 값은 그쪽에 둔다.
