package com.kintmin.data.engine.translation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Firefox Remote Settings 의 `translations-models` 레코드 하나. 한 언어 쌍의 모델은 파일 종류마다 레코드가 따로 있다. */
@Serializable
internal data class ModelRecord(
    val name: String,
    val fromLang: String,
    val toLang: String,
    val version: String,
    val fileType: String,
    val attachment: Attachment,
    @SerialName("filter_expression") val filterExpression: String? = null,
) {

    @Serializable
    internal data class Attachment(val hash: String, val size: Long, val location: String)

    /** 설치 폴더 안의 이름. 종류와 원래 이름을 남겨, 받은 뒤 목록 없이도 설정을 만든다. */
    val fileName: String get() = "$fileType-${attachment.hash.take(12)}-$name"
}

@Serializable
internal data class ModelRecords(val data: List<ModelRecord>)

/** 번역에 차례로 쓸 모델의 언어 쌍. 모든 모델의 한쪽이 영어라 다른 언어끼리는 영어를 거친다. */
internal fun modelPairs(source: String, target: String): List<Pair<String, String>> =
    if (source == ENGLISH || target == ENGLISH) listOf(source to target) else listOf(source to ENGLISH, ENGLISH to target)

/** 영어에서 번역할 수 있는 언어. 오프라인에서도 답해야 해서 서버의 목록을 보지 않는다. 빠진 언어는 영어로 번역된다. */
internal val FIREFOX_TARGET_LANGUAGES = setOf(
    "af", "ar", "az", "be", "bg", "bn", "bs", "ca", "cs", "da", "de", "el", "en", "es", "et", "eu", "fa", "fi", "fr",
    "gl", "gu", "he", "hi", "hr", "hu", "id", "is", "it", "ja", "kn", "ko", "lt", "lv", "ml", "mr", "ms", "nb", "nl",
    "pl", "pt", "ro", "ru", "sk", "sl", "sq", "sr", "sv", "ta", "te", "th", "tl", "tr", "ug", "uk", "ur", "vi",
    "zh-Hans", "zh-Hant",
)

private const val ENGLISH = "en"

/**
 * 엔진이 읽을 수 있는 가장 새 판의 파일들. 한 판에 Android 전용과 공용이 함께 있으면 Android 전용을 고르고,
 * 두 세트의 파일을 섞지 않는다. 쌍이 없거나 갖춘 판이 없으면 비어 있다.
 */
internal fun selectModelFiles(records: List<ModelRecord>, from: String, to: String): List<ModelRecord> =
    records
        .filter { it.fromLang == from && it.toLang == to && it.fileType in FILE_TYPES && it.isForAndroidRelease() }
        .mapNotNull { record -> ModelVersion.parse(record.version)?.let { it to record } }
        .groupBy({ (version, record) -> version to record.isAndroidOnly() }, { it.second })
        .entries
        .sortedWith(compareByDescending<Map.Entry<Pair<ModelVersion, Boolean>, List<ModelRecord>>> { it.key.first }
            .thenByDescending { it.key.second })
        .map { (_, files) -> files.distinctBy { it.fileType } }
        .firstOrNull { files -> files.map { it.fileType }.toSet().isComplete() }
        .orEmpty()

private fun Set<String>.isComplete(): Boolean =
    MODEL in this && (VOCAB in this || (SOURCE_VOCAB in this && TARGET_VOCAB in this))

// Firefox 정식판 Android 가 받는 레코드만 고른다. 모르는 식은 다른 채널·플랫폼 것으로 보고 거른다.
private fun ModelRecord.isForAndroidRelease(): Boolean = filterExpression.isNullOrBlank() || isAndroidOnly()

private fun ModelRecord.isAndroidOnly(): Boolean = filterExpression?.trim() == "env.appinfo.OS == 'Android'"

/** `2.0a1` 처럼 알파 표시가 붙으면 같은 번호의 정식보다 낮다. */
private data class ModelVersion(val major: Int, val minor: Int, val alpha: Int?) : Comparable<ModelVersion> {

    override fun compareTo(other: ModelVersion): Int = compareValuesBy(
        this, other, { it.major }, { it.minor }, { it.alpha == null }, { it.alpha ?: 0 },
    )

    companion object {
        private val PATTERN = Regex("""(\d+)\.(\d+)(?:a(\d*))?""")

        fun parse(version: String): ModelVersion? {
            val (major, minor, alpha) = PATTERN.matchEntire(version)?.destructured ?: return null
            return ModelVersion(major.toInt(), minor.toInt(), if (version.contains('a')) alpha.toIntOrNull() ?: 0 else null)
                .takeIf { it.major <= MAX_MODEL_MAJOR }
        }
    }
}

// build.sh 가 고정한 엔진 커밋이 읽는 모델 판의 상한.
private const val MAX_MODEL_MAJOR = 2

/** 설치 폴더의 파일 이름([ModelRecord.fileName])으로 엔진 설정을 만든다. 값은 Firefox 가 Android 에서 쓰는 것이다. */
internal fun modelConfig(files: Map<String, String>): String {
    val byType = files.mapKeys { (name, _) -> name.substringBefore('-') }
    val model = files.entries.first { it.key.startsWith("$MODEL-") }
    val vocabs = byType[VOCAB]?.let { listOf(it, it) } ?: listOf(byType.getValue(SOURCE_VOCAB), byType.getValue(TARGET_VOCAB))
    // int8 로 양자화한 모델은 이름이 intgemm8.bin 으로 끝나고 alpha 값을 모델에 담지 않는다.
    val precision = if (model.key.endsWith("intgemm8.bin")) "int8shift" else "int8shiftAlphaAll"
    return buildString {
        appendLine("models:")
        appendLine("  - ${model.value}")
        appendLine("vocabs:")
        vocabs.forEach { appendLine("  - $it") }
        byType[LEX]?.let { lex ->
            appendLine("shortlist:")
            appendLine("  - $lex")
            appendLine("  - false")
        }
        appendLine("beam-size: 1")
        appendLine("normalize: 1.0")
        appendLine("word-penalty: 0")
        appendLine("max-length-break: 128")
        appendLine("mini-batch-words: 1024")
        appendLine("workspace: 128")
        appendLine("max-length-factor: 2.0")
        appendLine("skip-cost: true")
        appendLine("quiet: true")
        appendLine("quiet-translation: true")
        appendLine("gemm-precision: $precision")
        appendLine("alignment: soft")
        appendLine("ssplit-mode: sentence")
    }
}

private const val MODEL = "model"
private const val LEX = "lex"
private const val VOCAB = "vocab"
private const val SOURCE_VOCAB = "srcvocab"
private const val TARGET_VOCAB = "trgvocab"
private val FILE_TYPES = setOf(MODEL, LEX, VOCAB, SOURCE_VOCAB, TARGET_VOCAB)
