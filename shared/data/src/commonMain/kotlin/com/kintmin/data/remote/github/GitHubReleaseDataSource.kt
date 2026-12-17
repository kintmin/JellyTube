package com.kintmin.data.remote.github


interface GitHubReleaseDataSource {
    suspend fun fetchReleases(): Result<List<GitHubReleaseDto>>
}
