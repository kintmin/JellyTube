package com.kintmin.data.engine.translation

import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentifier
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.FileSystem
import okio.HashingSink
import okio.Path
import okio.buffer
import okio.use
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 감지는 ML Kit, 번역은 Firefox 번역 엔진(Bergamot)이 한다. 엔진은 우리 Release 에서, 모델은 Firefox 가 받는
 * Mozilla 서버에서 처음 쓸 때 받는다. 한국어로 가는 모델이 영어에서만 있어 다른 언어는 영어를 거친다.
 */
internal class BergamotLyricsTranslationEngine(
    private val directory: Path,
    private val client: HttpClient,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) : LyricsTranslationEngine {

    // 엔진 하나가 수백 MB 를 쓴다. 두 곡을 함께 번역해도 하나씩 돌린다.
    private val mutex = Mutex()
    private var engineLoaded = false

    override val isSupported: Boolean = System.getProperty("os.arch") == ENGINE_ARCH

    override suspend fun detectLanguages(lines: List<String>): List<String?> =
        LanguageIdentification.getClient().use { identifier ->
            lines.map { line ->
                identifier.identifyLanguage(line).await()
                    .takeUnless { it == LanguageIdentifier.UNDETERMINED_LANGUAGE_TAG }
            }
        }

    override suspend fun translateToKorean(lines: List<String>, sourceLanguage: String): List<String> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                directory.parent?.let { fileSystem.deleteRecursively(it / ML_KIT_MODELS, mustExist = false) }
                if (!isSupported) return@withContext lines
                val source = FIREFOX_LANGUAGES[sourceLanguage] ?: sourceLanguage
                val pairs = if (source == ENGLISH) listOf(ENGLISH to KOREAN) else listOf(source to ENGLISH, ENGLISH to KOREAN)
                // 앞 쌍이 없으면 뒤 쌍(영어→한국어)을 받지 않는다.
                val configs = pairs.map { (from, to) ->
                    installedModel(from, to) ?: installModel(from, to) ?: return@withContext lines
                }
                loadEngine()
                BergamotNative.translate(
                    configs.map { it.encodeToByteArray() }.toTypedArray(),
                    lines.map { it.encodeToByteArray() }.toTypedArray(),
                ).map { it.decodeToString() }
            }
        }

    private fun installedModel(from: String, to: String): String? =
        fileSystem.listOrNull(directory / "$from$to")?.let { files -> modelConfig(files.associate { it.name to it.toString() }) }

    /** 받는 중에는 `.partial` 폴더에 두고 다 받으면 옮긴다 — 끊겨도 반쯤 받은 모델을 쓰지 않는다. */
    private suspend fun installModel(from: String, to: String): String? {
        val records = client.get("$SETTINGS_URL/buckets/main/collections/translations-models/records") {
            expectSuccess = true
            parameter("fromLang", from)
            parameter("toLang", to)
        }.bodyAsText().let { json.decodeFromString<ModelRecords>(it).data }
        val files = selectModelFiles(records, from, to).ifEmpty { return null }
        val baseUrl = attachmentBaseUrl()
        val partial = directory / "$from$to.partial"
        fileSystem.createDirectories(partial)
        fileSystem.listOrNull(partial)?.filter { file -> files.none { it.fileName == file.name } }?.forEach(fileSystem::delete)
        for (file in files) {
            val target = partial / file.fileName
            if (fileSystem.metadataOrNull(target)?.size != file.attachment.size) {
                download(baseUrl + file.attachment.location, file.attachment.hash, target)
            }
        }
        fileSystem.atomicMove(partial, directory / "$from$to")
        return installedModel(from, to)
    }

    private suspend fun attachmentBaseUrl(): String =
        client.get(SETTINGS_URL) { expectSuccess = true }.bodyAsText()
            .let { json.parseToJsonElement(it).jsonObject }
            .getValue("capabilities").jsonObject.getValue("attachments").jsonObject.getValue("base_url").jsonPrimitive.content

    private suspend fun loadEngine() {
        if (engineLoaded) return
        val engine = directory / ENGINE_NAME
        fileSystem.listOrNull(directory)?.filter { it.name.endsWith(".so") && it != engine }?.forEach(fileSystem::delete)
        if (fileSystem.metadataOrNull(engine)?.size != ENGINE_SIZE) {
            download(ENGINE_URL, ENGINE_SHA256, engine)
            File(engine.toString()).setReadOnly()
        }
        try {
            System.load(engine.toString())
        } catch (e: UnsatisfiedLinkError) {
            // Error 라 번역 실패 처리(Exception)를 빠져나가 앱을 죽인다. 다음에 다시 받게 지운다.
            fileSystem.delete(engine)
            throw IllegalStateException("번역 엔진을 불러오지 못했습니다", e)
        }
        engineLoaded = true
    }

    /** 해시가 맞을 때만 제자리로 옮기므로, 제자리의 파일은 크기만 보고 받은 것으로 친다. */
    private suspend fun download(url: String, sha256: String, target: Path) {
        target.parent?.let(fileSystem::createDirectories)
        val temp = target.parent!! / "${target.name}.tmp"
        try {
            val hashing = HashingSink.sha256(fileSystem.sink(temp))
            hashing.buffer().use { sink ->
                client.prepareGet(url) {
                    expectSuccess = true
                    timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
                }.execute { response ->
                    val channel = response.bodyAsChannel()
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val count = channel.readAvailable(buffer)
                        if (count == -1) break
                        sink.write(buffer, 0, count)
                    }
                }
            }
            check(hashing.hash.hex() == sha256) { "${target.name} 의 해시가 다릅니다" }
            fileSystem.atomicMove(temp, target)
        } finally {
            fileSystem.delete(temp)
        }
    }

    private companion object {
        const val ENGLISH = "en"
        const val KOREAN = "ko"

        /** ML Kit 언어 감지가 주는 코드 중 Firefox 와 다른 것. 중국어는 간체 모델만 Android 판이 있다. */
        val FIREFOX_LANGUAGES = mapOf("zh" to "zh-Hans", "no" to "nb", "fil" to "tl")

        // 예전 번역 엔진(ML Kit)이 언어마다 받아 둔 모델. 그 엔진을 빼서 지울 주체가 없다.
        const val ML_KIT_MODELS = "com.google.mlkit.translate.models"

        const val SETTINGS_URL = "https://firefox.settings.services.mozilla.com/v1"

        // 엔진의 SIMD 계층이 64비트 ARM 만 다룬다. 기기의 ABI 목록이 아니라 이 프로세스의 것을 본다 —
        // 64비트 기기에 32비트 APK 를 깔면 목록은 통과하고, 모델까지 받은 뒤에 엔진 로드가 실패한다.
        const val ENGINE_ARCH = "aarch64"

        /** `bergamot.yml` 이 `bergamot` Release 에 올린 엔진. 이름 앞부분은 `bergamot/build.sh id` 다. */
        const val ENGINE_NAME = "4b94230ff5d8-libjellytube_translate-arm64-v8a.so"
        const val ENGINE_SHA256 = "10e2ef230d481e0f4488c523f6f2ed29132ec5c19345507bb1956c219d49eeb0"
        const val ENGINE_SIZE = 8_176_160L
        const val ENGINE_URL = "https://github.com/kintmin/jellytube-releases/releases/download/bergamot/$ENGINE_NAME"

        const val BUFFER_SIZE = 64 * 1024

        val json = Json { ignoreUnknownKeys = true }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result -> cont.resume(result) }
    addOnFailureListener { error -> cont.resumeWithException(error) }
}
