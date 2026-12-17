package com.kintmin.presentation.deeplink

object DeepLinkConstants {

    const val SCHEME = "https"

    /** 커스텀 스킴은 다른 앱도 등록할 수 있다. 외부에서 값을 받는 링크에는 쓸 수 없다. */
    const val APP_SCHEME = "jellytube"

    const val HOST = "www.jellytube.com"

    private const val SCHEME_AND_HOST = "$SCHEME://$HOST"

    object Path {

        const val MAIN = "main"

        const val PLAYER = "player"

        const val SETTINGS = "settings"
        const val APP_LOG = "appLog"
        const val STEP = "step"

        const val DATA_MIGRATION_SHARE = "dataMigrationShare"
        const val SYNC = "sync"

        const val DOWNLOAD = "download"

        const val PLAYLISTS = "playlists"
        const val AUDIO_MEDIAS = "audioMedias"
        const val ADD = "add"

        const val LYRICS = "lyrics"
    }

    object QueryKey {

        const val ENTRY = "entry"
        const val ENCODED_URL = "encodedUrl"
        const val FOCUS_AUDIO_MEDIA_ID = "focusAudioMediaId"
        const val HINT = "hint"
    }

    /** [QueryKey.HINT] 에 싣는 값. 플레이리스트 탭에서 비밀 플레이리스트 입구를 보여 준다. */
    const val HINT_SECRET_PLAYLIST_ENTRY = "secretPlaylistEntry"

    /** 플레이어 화면에 어디서 들어왔는지. 재생 목록에서 들어오면 목록을 먼저 쌓는다. */
    enum class PlayerScreenEntry(val path: String) {
        Main(Path.MAIN),
        Playlist(Path.PLAYLISTS),
    }

    object UrlBuilder {

        fun playerScreen(entry: PlayerScreenEntry = PlayerScreenEntry.Main): String =
            "$SCHEME_AND_HOST/${Path.MAIN}/${Path.PLAYER}" +
                "?${QueryKey.ENTRY}=${UrlParts.encodeQueryValue(entry.path)}"

        fun settingsScreen(): String = "$SCHEME_AND_HOST/${Path.MAIN}/${Path.SETTINGS}"

        fun appLogScreen(): String = "${settingsScreen()}/${Path.APP_LOG}"

        fun dataMigrationSyncScreen(): String =
            "$SCHEME_AND_HOST/${Path.MAIN}/${Path.DATA_MIGRATION_SHARE}/${Path.SYNC}"

        fun stepScreen(): String = "$SCHEME_AND_HOST/${Path.MAIN}/${Path.STEP}"

        fun mainScreenDownloadTab(downloadLink: String): String =
            "$SCHEME_AND_HOST/${Path.MAIN}/${Path.DOWNLOAD}" +
                "?${QueryKey.ENCODED_URL}=${UrlParts.encodeQueryValue(downloadLink)}"

        fun mainScreenPlaylists(): String = "$SCHEME_AND_HOST/${Path.MAIN}/${Path.PLAYLISTS}"

        fun secretPlaylistEntryHint(): String =
            "${mainScreenPlaylists()}?${QueryKey.HINT}=$HINT_SECRET_PLAYLIST_ENTRY"

        fun playlistContentScreen(playlistId: Int, audioMediaId: Int? = null): String {
            val base = "${mainScreenPlaylists()}/$playlistId/${Path.AUDIO_MEDIAS}"
            if (audioMediaId == null) return base
            return "$base?${QueryKey.FOCUS_AUDIO_MEDIA_ID}=$audioMediaId"
        }

        fun playlistAddScreen(playlistId: Int): String =
            "${mainScreenPlaylists()}/$playlistId/${Path.ADD}"

        fun playlistAudioMediaDetailScreen(playlistId: Int, audioMediaId: Int): String =
            "${mainScreenPlaylists()}/$playlistId/${Path.AUDIO_MEDIAS}/$audioMediaId"

        fun audioMediaDetailScreen(audioMediaId: Int): String =
            "$SCHEME_AND_HOST/${Path.MAIN}/${Path.AUDIO_MEDIAS}/$audioMediaId"

        fun lyricsViewerScreen(audioMediaId: Int): String =
            "$SCHEME_AND_HOST/${Path.MAIN}/${Path.LYRICS}/$audioMediaId"
    }
}
