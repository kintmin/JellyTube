# 엔진의 project() 직후에 들어간다. 링크 대상은 생성 단계에서 풀리므로 엔진 타깃이 아직 없어도 된다.
add_library(jellytube_translate SHARED ${CMAKE_CURRENT_LIST_DIR}/jni.cpp)
target_link_libraries(jellytube_translate PRIVATE bergamot-translator-source log)
# 정적 라이브러리의 심볼을 내보내지 않아야 쓰지 않는 코드가 걷힌다.
target_link_options(jellytube_translate PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL -s)
