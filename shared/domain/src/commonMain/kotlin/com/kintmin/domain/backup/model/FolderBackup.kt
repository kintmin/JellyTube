package com.kintmin.domain.backup.model

import kotlinx.datetime.LocalDate

/** [date] 는 파일 이름에서 읽은 날짜다. 날짜가 이름에 없던 옛 버전의 파일이면 null. */
data class FolderBackup(
    val fileName: String,
    val date: LocalDate?,
)
