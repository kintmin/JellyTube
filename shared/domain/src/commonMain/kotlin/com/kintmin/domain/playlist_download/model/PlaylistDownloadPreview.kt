package com.kintmin.domain.playlist_download.model

import com.kintmin.domain.youtube.model.YoutubePlaylist

data class PlaylistDownloadPreview(
    val playlist: YoutubePlaylist,
    val totalCount: Int,
    /** 비밀 곡은 세지 않는다. 그쪽은 [secretOnDeviceCount] 다. */
    val alreadyOnDeviceCount: Int,
    val secretOnDeviceCount: Int,
    /** 비밀모드가 꺼져 있으면 null 이다. 제목도, 옮길지 고를 길도 내놓지 않는다. */
    val secretOnDeviceTitles: List<String>?,
    val downloadCount: Int,
    val unavailableCount: Int,
    val estimatedDownloadBytes: Long,
    /** 같은 이름의 재생목록이 이미 있어 거기에 합친다. */
    val mergesIntoExistingPlaylist: Boolean,
)
