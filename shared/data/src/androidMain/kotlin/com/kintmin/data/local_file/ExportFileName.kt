package com.kintmin.data.local_file

internal object ExportFileName {

    /**
     * 공용 저장소에 내보낼 파일명을 고른다. [existingSizes] 는 대상 폴더에서 보이는 항목의 이름별 크기다.
     *
     * 원래 이름과 " (n)" 가운데 같은 크기가 있으면 이미 내보낸 것으로 보고 그 이름을, 없으면 빈 첫 이름을 쓴다.
     * 원래 이름이 비어 보여도 뒤의 번호까지 본다 — API 29+ 는 재설치 전에 넣은 항목이 보이지 않아,
     * 거기서 멈추면 MediaProvider 가 저장할 때마다 번호를 붙인 사본을 새로 만든다.
     */
    fun resolve(
        fileNameBase: String,
        ext: String,
        sourceSize: Long,
        existingSizes: Map<String, Long>,
        maxConflictRetry: Int,
    ): String {
        val names = listOf("$fileNameBase.$ext") + (1..maxConflictRetry).map { "$fileNameBase ($it).$ext" }
        return names.firstOrNull { existingSizes[it] == sourceSize }
            ?: names.firstOrNull { it !in existingSizes }
            ?: throw Exception("같은 이름의 파일이 너무 많습니다: ${names.first()}")
    }
}
