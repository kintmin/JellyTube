package com.kintmin.data.engine.translation

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.remote.createHttpClient
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.minutes

/** 처음 실행하면 엔진과 모델(일본어 약 110MB)을 받는다. 64비트 ARM 기기에서 돌린다. */
@RunWith(AndroidJUnit4::class)
class BergamotLyricsTranslationEngineTest {

    private val engine = BergamotLyricsTranslationEngine(
        ApplicationProvider.getApplicationContext<android.content.Context>().noBackupFilesDir.toOkioPath() / "translation",
        createHttpClient(),
    )

    @Test
    fun 줄마다_언어를_감지한다() = runTest(timeout = 1.minutes) {
        val languages = engine.detectLanguages(
            listOf("I wanna go to the moon tonight", "君の名前を教えてください", "보고 싶은 마음이 너무 커요"),
        )

        assertEquals(listOf("en", "ja", "ko"), languages)
    }

    @Test
    fun 긴_글은_앞부분이_아니라_전체에서_가장_많은_언어로_감지한다() = runTest(timeout = 1.minutes) {
        val intro = "I wanna go to the moon tonight and hold your hand\n".repeat(5)
        val rest = "Quiero bailar contigo toda la noche bajo la luna\n".repeat(20)

        assertEquals(listOf("es"), engine.detectLanguages(listOf(intro + rest)))
    }

    @Test
    fun 영어_가사를_줄마다_한국어로_번역한다() = runTest(timeout = 10.minutes) {
        val korean = engine.translate(listOf("I wanna go to the moon", "Hold my hand 🌙"), "en", "ko")

        println("영어→한국어: $korean")
        assertEquals(2, korean.size)
        assertTrue("줄마다 한글이 있어야 한다", korean.all { line -> line.any { it in '가'..'힣' } })
    }

    @Test
    fun 일본어_가사는_영어를_거쳐_한국어로_번역한다() = runTest(timeout = 10.minutes) {
        val korean = engine.translate(listOf("君の名前を呼んでいた", "明日はきっと笑えるから"), "ja", "ko")

        println("일본어→한국어: $korean")
        assertTrue("줄마다 한글이 있어야 한다", korean.all { line -> line.any { it in '가'..'힣' } })
    }

    @Test
    fun 한국어_가사를_영어로_번역한다() = runTest(timeout = 10.minutes) {
        val english = engine.translate(listOf("너의 이름을 부르고 있었어", "내일은 분명 웃을 수 있을 거야"), "ko", "en")

        println("한국어→영어: $english")
        assertTrue("줄마다 영어여야 한다", english.all { line -> line.any { it in 'a'..'z' } && line.none { it in '가'..'힣' } })
    }

    @Test
    fun 한국어_가사는_영어를_거쳐_일본어로_번역한다() = runTest(timeout = 10.minutes) {
        val japanese = engine.translate(listOf("너의 이름을 부르고 있었어", "내일은 분명 웃을 수 있을 거야"), "ko", "ja")

        println("한국어→일본어: $japanese")
        assertTrue("줄마다 가나가 있어야 한다", japanese.all { line -> line.any { it in 'ぁ'..'ヿ' } })
    }

    @Test
    fun 번역하지_못하는_언어는_원문을_돌려준다() = runTest(timeout = 1.minutes) {
        assertEquals(listOf("hello"), engine.translate(listOf("hello"), "xx", "ko"))
    }
}
