package com.kintmin.domain.thumbnail_edit.model

/**
 * 편집 화면을 열 때 필요한 것 한 묶음.
 *
 * [document] 가 null 이면 아직 꾸민 적이 없다. 그때는 [baseImageFileNameWithExt] 로 문서를 새로
 * 여는데, 캔버스 크기는 그 그림을 읽어 봐야 알 수 있어 화면이 정한다.
 *
 * [imageFullPaths] 는 문서가 가리키는 파일 이름을 실제 경로로 옮긴 것이다 — 이름만으로는 읽을 수
 * 없고, 경로를 만드는 일은 데이터 계층에 있다. **그 파일이 있는지는 보지 않는다** — 읽어 보고
 * 실패하면 그 레이어만 버리고 연다. 기기를 옮겨 와 보조 그림이 따라오지 않은 경우다.
 */
class ThumbnailEditSession(
    val document: ThumbnailEditDocument?,
    val baseImageFileNameWithExt: String?,
    val imageFullPaths: Map<String, String>,
    /** 보이는 그림이 사용자가 고르거나 꾸민 것인지. 아니면 받아온 썸네일이나 첫 곡의 그림이다. */
    val isCustomImage: Boolean,
    val canRestoreOriginal: Boolean,
)
