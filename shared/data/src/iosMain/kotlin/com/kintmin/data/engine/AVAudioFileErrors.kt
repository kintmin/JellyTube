@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.kintmin.data.engine

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.AVFAudio.AVAudioFile
import platform.Foundation.NSError

/** 닫아야 출력 파일의 AAC 꼬리와 길이 정보가 기록된다. */
internal inline fun <T> AVAudioFile.use(block: (AVAudioFile) -> T): T =
    try {
        block(this)
    } finally {
        close()
    }

/** Cocoa 규약상 error 는 반환값이 false 일 때만 유효하다. 성공한 호출도 error 를 채울 수 있다. */
internal inline fun <T> throwingNSError(failureMessage: String, block: (CPointer<ObjCObjectVar<NSError?>>) -> T): T =
    memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        val result = try {
            block(error.ptr)
        } catch (e: Exception) {
            throw Exception(failureMessage + error.value.toDetail(), e)
        }
        if (result == false) throw Exception(failureMessage + error.value.toDetail())
        result
    }

internal fun NSError?.toDetail(): String = this?.let { " (${it.domain} ${it.code}: ${it.localizedDescription})" } ?: ""
