package com.kintmin.data.engine.translation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirefoxModelsTest {

    @Test
    fun 영어가_끼면_바로_번역하고_아니면_영어를_거친다() {
        assertEquals(listOf("en" to "ja"), modelPairs("en", "ja"))
        assertEquals(listOf("ko" to "en"), modelPairs("ko", "en"))
        assertEquals(listOf("ko" to "en", "en" to "ja"), modelPairs("ko", "ja"))
    }

    @Test
    fun android_전용과_필터_없는_레코드만_고르고_다른_채널은_거른다() {
        val records = modelSet("2.0", filter = "env.appinfo.OS != 'Android' || env.channel != 'release'") +
            modelSet("2.0a1", filter = "env.channel == 'default' || env.channel == 'nightly'") +
            modelSet("2.1", filter = "env.appinfo.OS == 'Android' ")

        assertEquals(setOf("2.1"), selectModelFiles(records, "ja", "en").map { it.version }.toSet())
    }

    @Test
    fun 가장_새_판을_고르고_알파는_같은_번호의_정식보다_낮다() {
        val records = modelSet("1.1") + modelSet("2.0a1") + modelSet("2.0") + modelSet("1.10a2")

        assertEquals(setOf("2.0"), selectModelFiles(records, "ja", "en").map { it.version }.toSet())
    }

    @Test
    fun 엔진이_읽지_못하는_큰_판은_고르지_않는다() {
        val records = modelSet("2.1") + modelSet("3.0")

        assertEquals(setOf("2.1"), selectModelFiles(records, "ja", "en").map { it.version }.toSet())
    }

    @Test
    fun 다른_언어_쌍이나_덜_갖춘_판은_고르지_않는다() {
        val incomplete = modelSet("2.1").filterNot { it.fileType == "vocab" }

        assertTrue(selectModelFiles(modelSet("2.1"), "ko", "en").isEmpty())
        assertTrue(selectModelFiles(incomplete, "ja", "en").isEmpty())
    }

    @Test
    fun 같은_판에_android_전용과_공용이_있으면_android_전용_세트만_고른다() {
        val android = "env.appinfo.OS == 'Android'"
        val records = modelSet("2.1") + modelSet("2.1", filter = android, modelName = "model.jaen.android.bin")

        val files = selectModelFiles(records, "ja", "en")

        assertEquals(listOf(android, android, android), files.map { it.filterExpression })
    }

    @Test
    fun 쓰지_않는_종류는_받지_않는다() {
        val records = modelSet("2.1") + record("qualityModel", "qualityModel.jaen.bin")

        assertEquals(setOf("model", "lex", "vocab"), selectModelFiles(records, "ja", "en").map { it.fileType }.toSet())
    }

    @Test
    fun 가장_새_판이_덜_갖춰졌으면_갖춘_이전_판을_고른다() {
        val records = modelSet("2.0") + modelSet("2.1").filterNot { it.fileType == "vocab" }

        assertEquals(setOf("2.0"), selectModelFiles(records, "ja", "en").map { it.version }.toSet())
    }

    @Test
    fun 어휘가_하나면_양쪽에_같은_어휘를_쓰고_단어_목록을_건다() {
        val config = modelConfig(installed(modelSet("2.1")))

        assertEquals(listOf("/m/vocab", "/m/vocab"), listUnder(config, "vocabs:"))
        assertEquals(listOf("/m/model", "/m/lex", "false"), listUnder(config, "models:") + listUnder(config, "shortlist:"))
        assertTrue("gemm-precision: int8shiftAlphaAll" in config.lines())
    }

    @Test
    fun 어휘가_둘이면_원문과_결과_어휘를_차례로_쓴다() {
        val records = modelSet("2.1", vocab = false) +
            record("srcvocab", "srcvocab.enko.spm") + record("trgvocab", "trgvocab.enko.spm")

        assertEquals(listOf("/m/srcvocab", "/m/trgvocab"), listUnder(modelConfig(installed(records)), "vocabs:"))
    }

    @Test
    fun int8_로_양자화한_모델은_alpha_없는_정밀도를_쓴다() {
        val records = modelSet("1.0", modelName = "model.jaen.intgemm8.bin")

        assertTrue("gemm-precision: int8shift" in modelConfig(installed(records)).lines())
    }

    private fun modelSet(
        version: String,
        filter: String? = null,
        vocab: Boolean = true,
        modelName: String = "model.jaen.intgemm.alphas.bin",
    ): List<ModelRecord> = listOfNotNull(
        record("model", modelName, version, filter),
        record("lex", "lex.50.50.jaen.s2t.bin", version, filter),
        if (vocab) record("vocab", "vocab.jaen.spm", version, filter) else null,
    )

    private fun record(type: String, name: String, version: String = "2.1", filter: String? = null) = ModelRecord(
        name = name,
        fromLang = "ja",
        toLang = "en",
        version = version,
        fileType = type,
        attachment = ModelRecord.Attachment(hash = "0123456789abcdef", size = 1, location = "x/$name"),
        filterExpression = filter,
    )

    // 설치 폴더 안의 이름 → 그 파일 경로. 경로는 종류만 남겨 단정하기 쉽게 둔다.
    private fun installed(records: List<ModelRecord>): Map<String, String> =
        records.associate { it.fileName to "/m/${it.fileType}" }

    private fun listUnder(config: String, key: String): List<String> =
        config.lines().dropWhile { it != key }.drop(1).takeWhile { it.startsWith("  - ") }.map { it.removePrefix("  - ") }
}
