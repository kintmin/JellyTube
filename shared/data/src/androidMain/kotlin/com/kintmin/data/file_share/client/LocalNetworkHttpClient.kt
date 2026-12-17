package com.kintmin.data.file_share.client

import com.kintmin.data.remote.installHttpDefaults
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO

/** 같은 네트워크의 기기는 평문 HTTP 다. Android 엔진은 평문을 막는 네트워크 보안 정책을 타지만 CIO 는 소켓을 직접 열어 타지 않는다. */
internal fun createLocalNetworkHttpClient(): HttpClient = HttpClient(CIO) { installHttpDefaults() }
