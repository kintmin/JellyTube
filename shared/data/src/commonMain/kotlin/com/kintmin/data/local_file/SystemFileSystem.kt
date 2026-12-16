package com.kintmin.data.local_file

import okio.FileSystem

/** okio 는 `FileSystem.SYSTEM` 을 JVM·Native 에 따로 선언해 commonMain 메타데이터에서는 보이지 않는다. */
internal expect val systemFileSystem: FileSystem
