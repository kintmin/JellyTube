# 가사 번역 엔진을 앱에 싣지 않기 (Android)

상태: 보류
다시 보는 조건: Android 의 뜻 번역 엔진을 Bergamot 으로 바꾸기로 정할 때

## 무엇을 하려 했나

Android 의 뜻 번역은 ML Kit 이 하는데, **번역을 쓰지 않는 사용자에게도 APK 에 엔진 16.4MB 가
실린다**(arm64 APK 33.5MB 중 약 절반). 언어 모델은 이미 처음 쓸 때 받으므로, 엔진까지 받게 하면
부가 기능의 무게가 기본 설치에서 빠진다.

ML Kit 번역에는 Play 서비스로 받는 판이 없고, 엔진 `.so` 만 빼서 받게 하려면 ML Kit 이 내부에서
이름으로 여는(`System.loadLibrary`) 것을 난독화된 내부 필드로 건너뛰게 해야 한다 — 버전마다 깨질
수 있고, Google 바이너리를 따로 재배포하는 약관 문제가 남는다. 그래서 **우리가 직접 여는 엔진**인
Firefox 번역 엔진(Bergamot)으로 바꿀 수 있는지 Android arm64 에서 재 봤다.

## 잰 것 (Galaxy S8, Android 9 — int8 내적 명령이 없는 오래된 CPU)

- **엔진**: strip 후 7.8MB, 압축해 받으면 3.2MB. ML Kit 엔진(16.4MB)의 절반이다.
- **모델**: Mozilla 가 Android 용으로 따로 내는 v2.1 모델을 쓴다(데스크톱용보다 작다). **한국어와
  직접 잇는 모델은 영어뿐이라** 일본어는 ja→en→ko 두 번 번역한다.
  - ja→en 54.8MB, en→ko 51.9MB. 압축하면 각각 약 39MB.
  - 일본어 곡을 번역하려면 두 모델을 다 받아야 해서 **ML Kit(언어당 약 30MB)보다 많이 받는다.**
- **속도**: 6줄에 모델 로드 포함 1.5~2.8초, 42줄에 4~5초(한 단계). 일본어는 두 단계라 두 배다.
  뒤에서 돌리는 작업이라 문제 되지 않는다.
- **메모리**: 최대 약 315MB.
- **품질**: 가사 문체로 쓴 일본어·영어 각 6줄을 ML Kit 과 나란히 놓았다. 표본이 작지만 Bergamot 이
  더 나았다. ML Kit 은 "내일이면 분명 웃을 수 있을 테니까" 를 **"웃지 않을거야" 로 뒤집었고** 문장이
  깨진 줄이 있었다. Bergamot 은 "笑える" 를 "재미있다" 로 잘못 읽은 한 줄이 가장 큰 오류였다.
  영어를 거쳐도 눈에 띄게 나빠지지 않았다 — ML Kit 도 영어가 아닌 언어끼리는 영어를 거친다.

## 라이선스

- 엔진은 MPL 2.0, 그 안의 marian·ruy·sentencepiece·PCRE2 는 MIT·Apache·BSD 다. 모델은 MPL 2.0 이다.
  앱(MIT)과 맞는다.
- **slimt(Bergamot 모델용 경량 엔진)는 쓸 수 없다.** 빌드는 훨씬 쉽지만 GPL 이라 앱 전체가 그
  조건을 따라야 한다.

## 도입하려면 남은 것

- **minSdk 26 은 약한 심볼로 넘는다.** 엔진의 경로 라이브러리가 Android 9(API 28)부터 있는 `iconv`·
  `glob` 을 링크하지만 번역 경로에서 부르지 않는다 — `iconv` 는 파일시스템이 UTF-8 이 아닐 때만
  부르고(`PATHIE_ASSUME_UTF8_ON_UNIX` 로 고정), `glob` 은 엔진이 쓰지 않는다. NDK 의
  `__ANDROID_UNAVAILABLE_SYMBOLS_ARE_WEAK__` 로 API 26 빌드가 되고 결과가 API 28 빌드와 같았다.
  Android 8 기기에서 실제로 돌려 보지는 않았다.
- 빌드는 NDK 그대로 되지만 손댈 곳이 셋이다. clang 21 이 막는 sentencepiece 학습 코드 한 줄,
  ARM 정의가 엔진 하위 디렉터리에만 걸리는 것, 내장 PCRE2 가 Ninja 를 넘겨받지 못하는 것.
- 언어 감지는 Bergamot 에 없다. ML Kit 언어 감지(APK 1.3MB)를 남길지, OS 의
  `TextClassifier.detectLanguage` 로 바꿀지 정해야 한다.

## 열린 질문

- 일본어 곡에서 받는 양이 ML Kit 보다 큰 것(약 78MB 대 약 60MB)을 받아들일지.
