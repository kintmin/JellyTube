package com.kintmin.domain.device_transfer.model

/**
 * 옮겨 가는 썸네일 편집 문서. [targetId] 는 곡 id 이거나 플레이리스트 id 다 — 어느 쪽인지는
 * 담긴 목록이 가른다.
 *
 * [imageFileNames] 는 문서가 가리키는 그림 파일들이다. **문서 내용은 여기서 열어 보지 않는다** —
 * JSON 을 읽는 일은 데이터 계층에 있고, 만드는 쪽이 미리 풀어서 담아 준다.
 */
data class MigrationThumbnailEdit(
    val targetId: Int,
    val documentJson: String,
    val imageFileNames: List<String>,
)
