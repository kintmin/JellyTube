package com.kintmin.data.remote.client

import io.ktor.client.HttpClient

internal expect fun createHttpClient(): HttpClient
