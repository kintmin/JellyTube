# 엔진과 marian 의 project() 마다 들어간다 — marian 이 CMAKE_CXX_FLAGS 를 덮어써 플래그로는 닿지 않는다.
# 경로 라이브러리가 API 28 부터 있는 iconv·glob 을 링크하지만, UTF-8 로 고정하면 번역 경로에서 부르지 않는다.
add_compile_definitions(__ANDROID_UNAVAILABLE_SYMBOLS_ARE_WEAK__ PATHIE_ASSUME_UTF8_ON_UNIX)
