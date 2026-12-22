package com.kintmin.data.remote.store

import com.kintmin.data.remote.app_update.AppUpdateDataSource
import com.kintmin.domain.app_update.model.AppUpdate
import com.kintmin.domain.app_update.model.StoreUpdate
import com.kintmin.domain.app_update.rule.AppVersionName
import com.kintmin.domain.common.suspendRunCatching
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale

/** App Store 의 공개 조회 API 로 스토어에 올라간 버전을 읽는다. 스토어 캐시 때문에 출시 직후에는 늦게 바뀐다. */
internal class AppStoreUpdateDataSource(
    private val client: HttpClient,
) : AppUpdateDataSource {

    override suspend fun fetchLatestUpdate(): Result<AppUpdate?> = suspendRunCatching {
        val bundle = NSBundle.mainBundle
        val currentVersion = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
        val body = client.get(LOOKUP_URL) {
            parameter("bundleId", bundle.bundleIdentifier)
            // 앱은 나라별 스토어에 따로 올라간다. 조회도 사용자의 나라 스토어에 한다.
            NSLocale.currentLocale.countryCode?.let { parameter("country", it) }
        }.bodyAsText()
        // 응답을 JSON 이 아니라 text/javascript 로 내려 주므로 내용 협상에 맡기지 않고 직접 읽는다.
        val response = lookupJson.decodeFromString<AppStoreLookupResponse>(body)
        // 기기 지역의 스토어에 앱이 없으면 결과가 비는데, 그것을 "새 버전 없음" 으로 읽으면 안 된다.
        val latest = response.results.firstOrNull() ?: error("App Store 조회 결과가 없다")
        if (currentVersion == null || AppVersionName.isNewer(latest.version, currentVersion)) StoreUpdate(latest.trackViewUrl) else null
    }
}

@Serializable
internal data class AppStoreLookupResponse(
    val results: List<AppStoreLookupResult> = emptyList(),
)

@Serializable
internal data class AppStoreLookupResult(
    val version: String,
    val trackViewUrl: String,
)

private const val LOOKUP_URL = "https://itunes.apple.com/lookup"

private val lookupJson = Json { ignoreUnknownKeys = true }
