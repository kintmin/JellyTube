package com.kintmin.log.model

sealed class SentryEvent(val logName: SentryLogName, vararg val params: Pair<SentryParamName, String?>) {

    val attributes: Map<String, String>
        get() = params.mapNotNull { (key, value) -> value?.let { key.name to it } }.toMap()

    /** 있으면 수집기에 Issue 로도 올라간다. */
    open val throwable: Throwable? get() = null

    data class SuccessRegisterUser(val userId: String) : SentryEvent(
        SentryLogName.SuccessRegisterUser,
        SentryParamName.UserId to userId
    )

    data class FailedRegisterUser(val exception: Throwable) : SentryEvent(
        SentryLogName.FailedRegisterUser,
        SentryParamName.ErrorMessage to exception.toString(),
    ) {
        override val throwable get() = exception
    }

    data class FailedDownloadAudioMedia(
        val source: String,
        val exception: Throwable,
        val availableRemMemory: Long? = null,
        val isLowRemMemory: Boolean? = null,
        val availableStorage: Long? = null,
        val isConnected: Boolean? = null,
        val isWifi: Boolean? = null,
        val isCellular: Boolean? = null,
        val downstreamKbps: Int? = null,
        val upstreamKbps: Int? = null,
    ) : SentryEvent(
        SentryLogName.FailedDownloadAudioMedia,
        SentryParamName.Source to source,
        SentryParamName.ErrorMessage to exception.toString(),
        SentryParamName.AvailableRemMemory to availableRemMemory?.toString(),
        SentryParamName.IsLowRemMemory to isLowRemMemory?.toString(),
        SentryParamName.AvailableStorage to availableStorage?.toString(),
        SentryParamName.IsConnected to isConnected?.toString(),
        SentryParamName.IsWifi to isWifi?.toString(),
        SentryParamName.IsCellular to isCellular?.toString(),
        SentryParamName.DownstreamKbps to downstreamKbps?.toString(),
        SentryParamName.UpstreamKbps to upstreamKbps?.toString(),
    ) {
        override val throwable get() = exception
    }

    data class AddAudioMedia(
        val source: String,
        /** 담긴 자리의 곡 수. 비밀 곡이면 그 수가 곧 숨긴 곡의 수라 가려서 넣는다. */
        val audioMediaCount: String,
        val audioMediaId: Int? = null,
        val audioMediaName: String? = null,
        val playlistId: Int? = null,
    ) : SentryEvent(
        SentryLogName.AddAudioMedia,
        SentryParamName.Source to source,
        SentryParamName.AudioMediaCount to audioMediaCount,
        SentryParamName.AudioMediaId to audioMediaId?.toString(),
        SentryParamName.AudioMediaName to audioMediaName,
        SentryParamName.PlaylistId to playlistId?.toString(),
    )

    data class DeleteAudioMedia(
        val source: String,
        val audioMediaId: Int? = null,
    ) : SentryEvent(
        SentryLogName.DeleteAudioMedia,
        SentryParamName.Source to source,
        SentryParamName.AudioMediaId to audioMediaId?.toString(),
    )

    data class AddPlaylist(
        val playlistId: Int,
        val playlistTitle: String,
    ) : SentryEvent(
        SentryLogName.AddPlaylist,
        SentryParamName.PlaylistId to playlistId.toString(),
        SentryParamName.PlaylistTitle to playlistTitle,
    )

    data class DeletePlaylist(
        val playlistId: Int,
        val playlistTitle: String,
        val audioMediaCount: Int,
    ) : SentryEvent(
        SentryLogName.DeletePlaylist,
        SentryParamName.PlaylistId to playlistId.toString(),
        SentryParamName.PlaylistTitle to playlistTitle,
        SentryParamName.AudioMediaCount to audioMediaCount.toString(),
    )

    /** @param todayLastRowMillis null 이면 오늘 걸음 행이 없었다. 첫 연동도 여기에 든다. */
    data class StepMeasureStarted(
        val stepSensor: Long,
        val bootMillis: Long,
        val todayLastRowMillis: Long?,
        val insertedBootZero: Boolean,
        val timeZoneId: String,
    ) : SentryEvent(
        SentryLogName.StepMeasureStarted,
        SentryParamName.StepSensor to stepSensor.toString(),
        SentryParamName.BootMillis to bootMillis.toString(),
        SentryParamName.TodayLastRowMillis to todayLastRowMillis?.toString(),
        SentryParamName.InsertedBootZero to insertedBootZero.toString(),
        SentryParamName.TimeZoneId to timeZoneId,
    )

    /** @param kind 시계가 바뀌었는지(TIME) 시간대가 바뀌었는지(TIME_ZONE). */
    data class StepClockChanged(
        val kind: String,
        val stepSensor: Long,
        val timeZoneId: String,
    ) : SentryEvent(
        SentryLogName.StepClockChanged,
        SentryParamName.ClockChangeKind to kind,
        SentryParamName.StepSensor to stepSensor.toString(),
        SentryParamName.TimeZoneId to timeZoneId,
    )
}
