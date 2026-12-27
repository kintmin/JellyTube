package com.kintmin.data.remote.github

import com.kintmin.data.remote.app_update.AppUpdateDataSource
import com.kintmin.domain.app_update.model.AppRelease
import com.kintmin.domain.app_update.model.AppUpdate
import com.kintmin.domain.app_update.rule.AppVersionName

internal class GitHubAppUpdateDataSource(
    private val gitHubReleaseDataSource: GitHubReleaseDataSource,
    private val installerExtension: String,
) : AppUpdateDataSource {

    override suspend fun fetchLatestUpdate(): Result<AppUpdate?> =
        gitHubReleaseDataSource.fetchReleases().map { releases ->
            releases
                .filter { !it.draft && !it.prerelease && it.tagName.startsWith(MOBILE_TAG_PREFIX) }
                .map { it.toDomain(installerExtension) }
                .maxWithOrNull(byVersion)
        }
}

// 릴리스 CI 가 붙이는 태그 모양이다.
private const val MOBILE_TAG_PREFIX = "mobile/v"

private val byVersion = Comparator<AppRelease> { a, b ->
    when {
        AppVersionName.isNewer(a.versionName, b.versionName) -> 1
        AppVersionName.isNewer(b.versionName, a.versionName) -> -1
        else -> 0
    }
}

private fun GitHubReleaseDto.toDomain(installerExtension: String) = AppRelease(
    versionName = tagName.removePrefix(MOBILE_TAG_PREFIX),
    downloadUrl = assets.firstOrNull { it.name.endsWith(".$installerExtension") }?.browserDownloadUrl ?: htmlUrl,
)
