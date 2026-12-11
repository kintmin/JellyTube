package com.kintmin.data.di

import com.kintmin.data.audio_edit.AudioEditor
import com.kintmin.data.audio_edit.AudioEditorImpl
import com.kintmin.data.karaoke_pitch.IosPitchEstimator
import com.kintmin.data.karaoke_pitch.IosPitchEstimatorBridge
import com.kintmin.data.karaoke_pitch.PitchEstimator
import com.kintmin.data.backup.BackupFolderAccess
import com.kintmin.data.backup.BookmarkBackupFolderAccess
import com.kintmin.data.data_migration.localDeviceName
import com.kintmin.data.device_status.DeviceStatus
import com.kintmin.data.device_status.DeviceStatusImpl
import com.kintmin.data.file_share.FileShareServerRepository
import com.kintmin.data.file_share.PlayableOnlyPcFileShareServerRepository
import com.kintmin.data.file_share.createIosFileShareServerRepository
import com.kintmin.data.local_datastore.createIosPreferencesDataStore
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.database.createIosJellyTubeDatabase
import com.kintmin.data.local_file.FileManager
import com.kintmin.data.local_file.FileManagerImpl
import com.kintmin.data.network.data_source.MigrationDataSource
import com.kintmin.data.network.data_source_impl.MigrationDataSourceImpl
import com.kintmin.data.translation.IosLyricsTranslationEngine
import com.kintmin.data.translation.IosLyricsTranslatorBridge
import com.kintmin.data.translation.LyricsTranslator
import com.kintmin.data.transliteration.LyricsTransliterator
import com.kintmin.data.transliteration.LyricsTransliteratorImpl
import com.kintmin.data.transliteration.openIpadicDictionary
import com.kintmin.data.youtube.IosYoutubeAudioDownloader
import com.kintmin.data.youtube.IosYoutubeTransferBridge
import com.kintmin.data.youtube.YoutubeAudioDownloader
import com.kintmin.domain.data_migration.repository.MigrationSendServerRepository
import com.kintmin.domain.file_share.repository.PcFileShareServerRepository
import io.ktor.client.HttpClient
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path
import okio.Path.Companion.toPath
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

/**
 * 전송·번역·음정 구현체가 Swift 쪽에 있어 런타임에만 손에 들어온다. 그래서 `val` 이 아니라 함수다.
 *
 * `AppLog` 는 수집기 구현이 Swift 라 여기 없다.
 */
fun dataIosModule(
    youtubeTransferBridge: IosYoutubeTransferBridge,
    lyricsTranslatorBridge: IosLyricsTranslatorBridge,
    pitchEstimatorBridge: IosPitchEstimatorBridge,
): Module = module {
    single { createIosPreferencesDataStore() }
    single<JellyTubeDatabase> { createIosJellyTubeDatabase() }
    single<DeviceStatus> { DeviceStatusImpl() }
    single<AudioEditor> { AudioEditorImpl() }
    single<PitchEstimator> { IosPitchEstimator(pitchEstimatorBridge, cachesDirectory() / "karaoke_pitch") }
    single<FileManager> { FileManagerImpl() }
    single<BackupFolderAccess> { BookmarkBackupFolderAccess() }
    single<MigrationDataSource> { MigrationDataSourceImpl(get(), ::localDeviceName) }
    single<YoutubeAudioDownloader> { IosYoutubeAudioDownloader(get(), youtubeTransferBridge, get(), get()) }
    // 브릿지 자체도 꺼낼 수 있어야 한다 — 끝난 전송 목록처럼 다운로더 밖의 일이 있다.
    single<IosYoutubeTransferBridge> { youtubeTransferBridge }
    single { LyricsTranslator(IosLyricsTranslationEngine(lyricsTranslatorBridge)) }
    single<LyricsTransliterator> {
        val client = get<HttpClient>()
        LyricsTransliteratorImpl { openIpadicDictionary(cachesDirectory(), client) }
    }

    // PC 수신과 데이터 보내기가 한 서버를 같이 쓴다.
    single { createIosFileShareServerRepository(get(), get(), get()) }
    single<PcFileShareServerRepository> { PlayableOnlyPcFileShareServerRepository(get<FileShareServerRepository>()) }
    single<MigrationSendServerRepository> { get<FileShareServerRepository>() }
}

// 백업에 들어가지 않는 자리. OS 가 비우면 다시 푼다.
@OptIn(ExperimentalForeignApi::class)
private fun cachesDirectory(): Path {
    val url: NSURL = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    ) ?: error("Caches directory is unavailable")
    return (url.path ?: error("Caches directory path is unavailable")).toPath()
}
