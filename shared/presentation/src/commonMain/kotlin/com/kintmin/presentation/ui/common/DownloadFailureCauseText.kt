package com.kintmin.presentation.ui.common

import com.kintmin.domain.audio_media.model.DownloadFailureCause

fun DownloadFailureCause.toText(): String = when (this) {
    DownloadFailureCause.PRIVATE -> "비공개 영상"
    DownloadFailureCause.REMOVED -> "삭제됐거나 없는 영상"
    DownloadFailureCause.COPYRIGHT -> "저작권 신고로 내려간 영상"
    DownloadFailureCause.ACCOUNT_TERMINATED -> "채널 계정이 정지된 영상"
    DownloadFailureCause.AGE_RESTRICTED -> "연령 제한 영상이라 로그인 없이 받을 수 없음"
    DownloadFailureCause.REGION_BLOCKED -> "이 나라에서 볼 수 없는 영상"
    DownloadFailureCause.MEMBERS_ONLY -> "채널 멤버십 회원만 볼 수 있는 영상"
    DownloadFailureCause.BOT_CHECK -> "유튜브가 잠시 요청을 막음"
    DownloadFailureCause.FORBIDDEN -> "유튜브가 요청을 거부함 (403)"
    DownloadFailureCause.NETWORK -> "네트워크 연결 문제"
    DownloadFailureCause.UNKNOWN -> "받지 못함"
}
