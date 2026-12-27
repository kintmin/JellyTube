package com.kintmin.presentation.port.background_work

import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.AlreadyDownloadingMedia
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.presentation.deeplink.DeepLinkConstants

sealed interface WorkResultNotice {

    val title: String
    val body: String
    val deepLink: String?

    sealed interface Download : WorkResultNotice {

        data class Success(
            val artist: String,
            val name: String,
            val playlistId: Int,
            val audioMediaId: Int,
        ) : Download {
            override val title = "음원 다운로드 완료"
            override val body = "$artist - $name"
            override val deepLink = DeepLinkConstants.UrlBuilder.playlistContentScreen(playlistId, audioMediaId)
        }

        data object Failure : Download {
            override val title = "음원 다운로드 실패"
            override val body = "다운에 실패했습니다. 설정 › 앱 로그 보기에서 확인해주세요."
            override val deepLink = DeepLinkConstants.UrlBuilder.appLogScreen()
        }

        companion object {
            /**
             * 이미 있거나 받는 중인 곡은 실패가 아니라 알리지 않는다. 누를 때 그 화면에서 알렸고, 받는 사이 다른 받기가
             * 먼저 들였거나 아직 받고 있는 것이다 — 받기 작업이 받는 중으로 잡히기 전에 다시 누르면 이렇게 온다.
             */
            fun failureOf(error: Throwable): Download? =
                if (error is AlreadyDownloadedMedia || error is AlreadyDownloadingMedia) null else Failure
        }
    }

    sealed interface LyricsVariantCreation : WorkResultNotice {

        data class Success(
            val variant: LyricsVariant,
            val audioMediaId: Int,
        ) : LyricsVariantCreation {
            override val title = "${variant.label} 완료"
            override val body = "가사 화면에서 확인할 수 있습니다."
            override val deepLink = DeepLinkConstants.UrlBuilder.lyricsViewerScreen(audioMediaId)
        }

        data class Failure(
            val variant: LyricsVariant,
        ) : LyricsVariantCreation {
            override val title = "${variant.label} 실패"
            override val body = "번역에 실패했습니다. 설정 › 앱 로그 보기에서 확인해주세요."
            override val deepLink = DeepLinkConstants.UrlBuilder.appLogScreen()
        }
    }

    sealed interface AudioEditSave : WorkResultNotice {

        data class OverwriteSuccess(
            val name: String,
            val audioMediaId: Int,
        ) : AudioEditSave {
            override val title = "편집본 저장 완료"
            override val body = name
            override val deepLink = DeepLinkConstants.UrlBuilder.audioMediaDetailScreen(audioMediaId)
        }

        data class NewMediaSuccess(
            val name: String,
            val audioMediaId: Int,
        ) : AudioEditSave {
            override val title = "편집본을 새 음원으로 저장 완료"
            override val body = name
            override val deepLink = DeepLinkConstants.UrlBuilder.audioMediaDetailScreen(audioMediaId)
        }

        data object Failure : AudioEditSave {
            override val title = "편집본 저장 실패"
            override val body = "저장에 실패했습니다. 설정 › 앱 로그 보기에서 확인해주세요."
            override val deepLink = DeepLinkConstants.UrlBuilder.appLogScreen()
        }
    }

    sealed interface MelodySave : WorkResultNotice {

        data class ReplaceSuccess(
            val name: String,
            val audioMediaId: Int,
        ) : MelodySave {
            override val title = "멜로디를 원래 곡에 저장 완료"
            override val body = name
            override val deepLink = DeepLinkConstants.UrlBuilder.audioMediaDetailScreen(audioMediaId)
        }

        data class NewMediaSuccess(
            val name: String,
            val audioMediaId: Int,
        ) : MelodySave {
            override val title = "멜로디를 새 곡으로 저장 완료"
            override val body = name
            override val deepLink = DeepLinkConstants.UrlBuilder.audioMediaDetailScreen(audioMediaId)
        }

        data object Failure : MelodySave {
            override val title = "멜로디 저장 실패"
            override val body = "저장에 실패했습니다. 설정 › 앱 로그 보기에서 확인해주세요."
            override val deepLink = DeepLinkConstants.UrlBuilder.appLogScreen()
        }
    }

    sealed interface AnomalyCheck : WorkResultNotice {

        data class Success(
            val anomalyCount: Int,
        ) : AnomalyCheck {
            override val title = "이상 데이터 점검 완료"
            override val body = "이상 데이터 점검에 완료했습니다.\n발견된 이상 데이터: ${anomalyCount}건"
            override val deepLink: String? = null
        }

        data object Failure : AnomalyCheck {
            override val title = "이상 데이터 점검 실패"
            override val body = "작업 도중 오류가 발생했습니다.\n설정 › 앱 로그 보기에서 확인해주세요."
            override val deepLink = DeepLinkConstants.UrlBuilder.appLogScreen()
        }
    }
}
