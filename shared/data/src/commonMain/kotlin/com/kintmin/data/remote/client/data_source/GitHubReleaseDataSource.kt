package com.kintmin.data.remote.client.data_source

import com.kintmin.data.remote.client.model.GitHubReleaseDto

interface GitHubReleaseDataSource {
    suspend fun fetchReleases(): Result<List<GitHubReleaseDto>>
}
