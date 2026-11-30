package com.kintmin.presentation.ui.setting.backup_restore

import com.kintmin.domain.backup.model.BackupFileInvalidException
import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.model.BackupVersionUnsupportedException

fun Throwable?.toBackupReadMessage(): String = when (this) {
    is BackupVersionUnsupportedException -> "이 앱보다 새 버전에서 만든 백업입니다. 앱을 업데이트한 뒤 다시 시도해 주세요."
    is BackupFileInvalidException -> "백업 파일이 손상됐습니다. 다른 폴더에 백업이 있으면 그 폴더를 골라 주세요."
    is BackupFolderUnavailableException -> "백업 폴더에 접근할 수 없습니다. 폴더를 다시 지정해 주세요."
    else -> "백업 파일을 읽지 못했습니다."
}
