package com.kintmin.domain.device_transfer.model

/**
 * 받아 둔 파일을 두는 자리. 기능마다 따로 둔다 — 한 자리를 함께 쓰면 기기 간 받기가 끝나거나
 * 나갈 때 비우면서 멈춘 복원이 받아 둔 곡까지 지운다.
 */
enum class MigrationStagingArea {
    RESTORE,
    TRANSFER,
}
