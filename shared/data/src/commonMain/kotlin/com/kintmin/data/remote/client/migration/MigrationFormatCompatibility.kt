package com.kintmin.data.remote.client.migration

import com.kintmin.fileshare.FileShareConstants

/**
 * 보내는 기기가 TXT 로 알린 규약 번호로 고를 수 있는지 가른다. 늦게 풀려 비면 고르게 둔다 — 정말
 * 다르면 manifest 단계가 막는다.
 */
fun isCompatibleMigrationFormat(txtVersion: String?): Boolean =
    txtVersion == null || txtVersion == FileShareConstants.MIGRATION_FORMAT_VERSION.toString()
