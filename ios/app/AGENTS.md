## Module: ios/ (app + shared)

**Role**: iOS 진입점과 조립. UI 는 `shared:presentation`(CMP)을 그대로 쓴다.

iOS 쪽은 두 곳으로 나뉘고 **둘 다 "조립과 OS 호출" 만 한다 — 화면도 비즈니스 로직도 없다.**

| 경로 | 언어 | 역할 |
|---|---|---|
| `ios/shared/` | Kotlin | iOS Composition Root. 프레임워크 선언 · DI 조립 · Compose 진입점 · 포트 구현 |
| `ios/app/` | Swift | Xcode 앱. 진입점 · Kotlin 인터페이스의 Swift 구현(브릿지) · `Info.plist` |

---

## 프레임워크는 하나다

`ios/shared` 만 framework 를 선언한다.

**둘로 쪼개면 안 된다.** Kotlin/Native 프레임워크를 2개 만들면 런타임·DI·코루틴 디스패처가 각각
따로 서서, 같은 타입이 서로 다른 클래스가 되고 DI 그래프가 둘로 갈린다. 이 모듈이 따로 있는
이유가 그것이다 — 프레임워크 하나가 data 와 presentation 을 함께 봐야 하는데 두 모듈은 서로를
모른다.

**`export()` 는 Swift 가 직접 이름을 부르는 모듈만 한다.** `presentation` 은 의존만 하고 export
하지 않는다 — export 하면 화면과 ViewModel 전체가 Obj-C 헤더로 쏟아진다. 그래서 **Swift 는
`presentation` 의 타입을 볼 수 없고**, Swift 가 구현해야 하는 인터페이스는 이 모듈에 둔다.

---

## `ios/shared/` — 패키지는 Swift 와의 계약 방향으로 가른다

프레임워크 헤더에 나오는 것과 Kotlin 안에서만 쓰는 것이 섞이면 무엇이 Swift 와의 약속인지
읽히지 않는다.

| 자리 | 가시성 | 무엇 |
|---|---|---|
| 최상위 | public | **Swift 가 부르는** 함수와 그 인자 타입 — DI 초기화, 앱 시작, 화면 컨트롤러, 외부 진입 전달, 로그·기록 전달 |
| `bridge/` | public | **Swift 가 구현하는** Kotlin 인터페이스와 그 거울 DTO |
| `adapter/` | internal | **port 의 iOS 구현 전부**와 adapter 만 쓰는 부품 |
| `di/` | internal | Koin 모듈 정의. `startKoin` 을 부르는 진입점은 최상위다 |
| 그 외 | internal | 진입점이 쓰는 iOS 내부 로직. 폴더는 기구 이름으로 짓는다 |

**최상위와 `bridge/` 는 호출 방향으로 가른다.** Swift → Kotlin 은 최상위, Kotlin → Swift 는 `bridge/` 다.
bridge 인터페이스는 **그것을 부르는 모듈**이 선언한다 — `shared:data` 가 Swift 를 직접 부르면 그
iosMain 에 있다.

**Rules**:
- **adapter 는 모두 `adapter/` 에 둔다.** 브릿지를 쓰는 것도 그냥 adapter 다 — `adapter/` 밖과
  가르는 선은 **Swift 가 보는가**뿐이다.
- **진입점이 직접 부르는 것은 `adapter/` 에 두지 않는다.** adapter 만 쓰는 부품은 `adapter/` 에 둔다.
  진입점이 `adapter/` 를 import 하는 모양이 되면 신호다.
- DI 바인딩은 **한 자리**다. 진입점에 인라인으로 모듈을 두지 않는다 — 브릿지를 넘겨야 하면
  모듈을 함수로 만든다.
- **파일 이름이 Obj-C 클래스 이름을 정한다.** Swift 가 부르는 최상위 함수가 있는 파일은 이름을
  바꾸면 호출부가 깨진다. 패키지를 옮기는 것은 무관하다.
- **앱 레벨 ViewModel 은 한 벌만** 둔다. iOS 는 단일 윈도우이고, Compose 밖에서 들어온 이벤트를
  화면과 **같은 인스턴스**로 넘겨야 한다. DI 가 서기 전에 만들어지지 않도록 지연 초기화한다.

### `adapter/` 안은 그 일을 누가 하는가로 나눈다

Android 처럼 OS 기구로 나누지만, iOS 의 기구는 Android 의 서비스·워커와 다르다.

| 폴더 | 일을 하는 것 |
|---|---|
| `swift/` | Swift 엔진 — bridge 를 통해 넘긴다. Swift 쪽 `Bridge/<이름>/` 과 짝이다 |
| Apple 프레임워크 이름(`avfaudio/` 등) | Kotlin 이 그 프레임워크를 직접 부른다 |
| `in_process/` | 맡아 줄 OS 기구가 없어 앱 프로세스가 코루틴과 백그라운드 유예로 버틴다 |

`in_process/` 는 "기타" 칸이 아니다 — Android 에서 Worker·포그라운드 서비스가 맡는 일이 iOS 에서
보장이 약해지는 자리이고, 아래 "Android 와 보장이 다른 것" 이 이 폴더의 이야기다.

---

## `ios/app/` (Swift) — Swift 가 맡는 것은 둘뿐이다

1. **Kotlin/Native 가 부를 수 없는 SDK** — cinterop 없이 호출이 불가능한 벤더 SDK, 그리고
   SwiftUI 수명주기에 묶여야만 동작하는 API. 그런 API 는 **루트 뷰에 붙여 두어야** 요청이
   끝난다 — 떼면 영영 완료되지 않는다.
2. **Kotlin 으로 쓰면 더 나빠지는 네이티브 엔진** — 오디오 재생 엔진, 백그라운드 전송 세션.

**폴더는 구현하는 bridge 하나가 한 칸이다.** `Bridge/` 아래 폴더 이름은 그 bridge 의 이름이고, 그
엔진과 보조 타입도 같은 칸에 둔다. 기능 이름으로 묶지 않는다. 앱 전체에 걸리는 것(`Info.plist`,
Bridging Header)은 루트다. Xcode 프로젝트는 폴더 동기화를 쓰지 않아 파일을 옮기면 그룹 경로도 함께
바뀌어야 한다 — Xcode 에서 옮긴다.

### 브릿지 패턴 — Swift 가 Kotlin 인터페이스를 구현한다

```kotlin
// Kotlin — 프레임워크에 들어가는 모듈에 선언한다
interface SomethingBridge {
    fun doSomething(value: String)
}
```
```swift
// Swift — 구현하고 DI 초기화에 넘긴다
final class SomethingBridgeImpl: SomethingBridge { ... }
```

**Rules**:
- 브릿지는 **원시 타입과 거울 DTO** 만 주고받는다. 포트가 쓰는 `presentation` 타입은 Swift 가
  볼 수 없어서다. 거울 DTO 가 있는 이유가 그것이다.
- **멤버 이름은 그 기능에만 쓰는 구체적인 이름으로 짓는다.** `release`·`view` 같은 흔한 이름은 Swift
  구현이 이어받는 NSObject·UIKit 의 메서드와 겹쳐 프로토콜을 따르지 못한다. Windows 에서는 Swift 를
  컴파일하지 않아 iOS CI 에서야 깨진다.
- **판정은 Kotlin 이 한다.** Swift 는 "시킨 일" 만 한다. 같은 판단을 두 플랫폼이 다르게 내리면
  그 자체가 버그다 — 주소 파싱, 재생 구간 규칙이 전부 Kotlin 에 있는 이유다.
  - 예외는 **전송·재생 엔진의 세부**다. 전송을 쥔 쪽이 재시도와 실패 분류를 하고, 엔진 기본
    동작에 맞춘 조작도 그쪽에 둔다. 다만 **범위와 기본값은 Kotlin 이 정해 넘긴다.**
- 비동기는 completion handler 로 받는다. SKIE 가 Swift `async` 로 바꿔 준다.
- Swift 구현이 메인 액터에 묶인 타입에 기대면 **그 계약을 코드에 적는다.** 격리를 풀고 넘어가지
  않는다.

---

## `Info.plist` — 빌드 설정 키를 믿지 않는다

**plist 자동 생성을 켜 두더라도 실제 `Info.plist` 파일을 둔다.**
일부 키는 빌드 설정에 넣어도 **생성된 plist 에 들어가지 않는다.** 조용히 빠지므로 "설정했다" 고
믿고 넘어가면 기동 크래시나 백그라운드 중단으로 돌아온다. 넣은 키가 실제 plist 에 있는지 확인한다.

- 로컬 네트워크를 쓰는 기능은 **사용 설명과 서비스 타입을 모두** 선언해야 한다. 하나라도 빠지거나
  타입이 다르면 탐색이 **오류 없이 0건**이 된다.
- 딥링크 스킴처럼 Kotlin 상수와 겹치는 값은 **빌드가 대조한다.** 어긋나면 빌드가 실패하므로
  문서나 주석으로 맞추지 않는다.

---

## 진입 통로

| 들어오는 것 | 받는 쪽 |
|---|---|
| 딥링크 | SwiftUI 의 URL 수신 |
| 다른 앱의 "열기" | 같은 URL 수신에서 파일 URL 분기 |
| 로컬 알림 탭 | 앱 델리게이트의 알림 콜백 |
| 백그라운드 전송 완료 | 앱 델리게이트의 세션 이벤트 콜백 |

**Rules**:
- **주소 진입 통로는 하나다.** 다른 URL 수신 API 를 병행하지 않는다.
- 알림 탭은 payload 를 **그대로** Kotlin 에 넘긴다. 알림 문구와 갈 화면은 공통 코드가 정하고,
  payload 를 쓰고 읽는 것도 Kotlin 한 자리다 — **Swift 는 키를 모른다.**
- Swift 가 하는 분기는 **파일 URL 인지 하나**뿐이다. 그 뒤 판정은 전부 공통 코드가 한다.

---

## iOS 에서 제공하지 않는 것

진입점을 숨기고, 포트는 **명시적 미지원 스텁**으로 바인딩한다. 스텁이 없으면 그 화면에 들어가는
순간 DI 가 터진다 — 바인딩을 비워 두는 선택지는 없다. 진입점을 숨기는 일과 포트를 막는 일은
**별개**다: 막아도 진입점이 보이면 눌린다.

**Android 와 보장이 다른 것**

- 사용자가 앱을 강제 종료하면 백그라운드 전송도 OS 가 취소한다. 정책이라 우회 수단이 없다 —
  Android 의 작업 큐와 같은 보장은 iOS 에 없다.
- 앱 프로세스에서 렌더하는 작업(음원 편집 저장)은 앱이 내려가면 유예 시간(길어야 수십 초) 뒤
  멈춘다. 그사이 OS 가 앱을 종료하지 않았다면 다시 올라올 때 이어서 돈다.
- **벨소리·알람음 등록은 OS 공유 시트가 한다.** 앱이 시스템 목록에 직접 넣을 길이 없고, 등록과
  동시에 기본 벨소리까지 바뀌는 것을 앱이 막을 수 없다. 시트는 길이가 넘는 파일을 거부만 하므로
  길이 판정은 시트를 열기 전에 앱이 한다. 시트 항목이 없는 OS 에서는 쓸 수 없다고 안내한다.
- 앱이 여는 서버도 포그라운드 서비스 같은 장치가 없어 **앱이 서스펜드되면 멈춘다.** 서버가 켜진
  동안 화면을 켜 두고(다른 화면에 있어도 자동 잠금이 오면 서스펜드된다), 받던 전송은 백그라운드
  유예로 마저 받는다. 복귀 때 리슨 소켓이 회수됐으면 서버를 다시 띄우고, 살아 있으면 광고만
  다시 등록한다.

---

## 빌드

```bash
./gradlew :ios:shared:linkDebugFrameworkIosSimulatorArm64
xcodebuild -project ios/app/JellyTubeIos.xcodeproj -scheme JellyTubeIos \
  -destination 'platform=iOS Simulator,name=iPhone 17' build
```

Xcode 빌드는 프레임워크 임베드 태스크를 빌드 페이즈로 부른다 — Kotlin 을 고쳤으면 Xcode 빌드만
돌려도 반영된다. 프레임워크 링크와 `xcodebuild` 는 **macOS 전용**이고, Windows 에서는 Kotlin
컴파일까지만 검증된다.

Swift 테스트는 앱을 호스트로 띄우는 XCTest 타깃에 둔다. Swift 구현이 Kotlin 에 넘기는 값처럼 **앱
안에서만 확인되는 것**을 검증한다. 순수 로직은 여기가 아니라 Kotlin `iosTest` 로 뺀다.
