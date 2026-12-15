package com.kintmin.data.remote.client.github


interface GitHubReleaseDataSource {
    suspend fun fetchReleases(): Result<List<GitHubReleaseDto>>
}
