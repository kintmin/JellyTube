package com.kintmin.presentation.platform.effect

import java.io.File
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Test

/** JNI 는 이름으로만 묶인다. 한쪽을 옮기면 라이브러리는 실리는데 호출이 UnsatisfiedLinkError 로 끊긴다. */
class RainEffectNativeSymbolTest {

    private val androidSource = File("native/effect/src/android.rs").readText()

    @Test
    fun `Rust 가 내보내는 JNI 심볼과 Kotlin 입구의 external 함수가 짝이 맞는다`() {
        val prefix = "Java_" + RainEffectNative::class.java.name.replace('.', '_') + "_"
        val exported = Regex("""fn (Java_\w+)\(""").findAll(androidSource).map { it.groupValues[1] }.toSet()
        val declared = RainEffectNative::class.java.declaredMethods
            .filter { Modifier.isNative(it.modifiers) }
            .map { prefix + it.name }
            .toSet()

        assertEquals(declared, exported)
    }
}
