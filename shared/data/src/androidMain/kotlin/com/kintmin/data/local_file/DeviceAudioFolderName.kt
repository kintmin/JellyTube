package com.kintmin.data.local_file

import android.provider.MediaStore

/**
 * Android 10 이상에서 기기 음원 폴더의 이름. 상대 경로만으로는 내장 저장소와 SD 카드의 같은 폴더가
 * 하나로 합쳐지므로, 기본 저장소가 아니면 볼륨 이름을 앞에 붙인다.
 */
internal fun deviceAudioFolderName(volumeName: String?, relativePath: String): String {
    val folder = relativePath.trimEnd('/')
    return if (volumeName == null || volumeName == MediaStore.VOLUME_EXTERNAL_PRIMARY) folder else "$volumeName/$folder"
}
