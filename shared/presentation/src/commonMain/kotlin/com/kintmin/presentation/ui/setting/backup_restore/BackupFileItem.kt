package com.kintmin.presentation.ui.setting.backup_restore

import com.kintmin.domain.backup.model.FolderBackup
import kotlinx.datetime.number

/** 같은 날 두 설치가 쓰면 [title] 이 겹친다. 그 둘은 [fileName] 이 가른다. */
data class BackupFileItem(
    val fileName: String,
    val title: String,
)

fun FolderBackup.toItem() = BackupFileItem(
    fileName = fileName,
    title = date?.let { "${it.year}년 ${it.month.number}월 ${it.day}일 백업" } ?: "이전 버전의 백업",
)
