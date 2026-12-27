package com.kintmin.data.di

import com.kintmin.data.remote.store.AppStoreUpdateDataSource
import com.kintmin.data.remote.app_update.AppUpdateDataSource
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.data.bridge.IosLyricsTranslatorBridge
import com.kintmin.data.bridge.IosPitchEstimatorBridge
import com.kintmin.data.bridge.IosYoutubeTransferBridge
import com.kintmin.data.device.DeviceStatus
import com.kintmin.data.device.DeviceStatusImpl
import com.kintmin.data.device.localDeviceName
import com.kintmin.data.device.systemLanguageTag
import com.kintmin.data.engine.aac_encoder.AacEncoder
import com.kintmin.data.engine.aac_encoder.AacEncoderImpl
import com.kintmin.data.engine.melody_sound.MelodySoundOpener
import com.kintmin.data.engine.melody_sound.MelodySoundOpenerImpl
import com.kintmin.data.engine.audio_editor.AudioEditor
import com.kintmin.data.engine.audio_editor.AudioEditorImpl
import com.kintmin.data.engine.pitch.IosPitchEstimator
import com.kintmin.data.engine.pitch.PitchEstimator
import com.kintmin.data.engine.translation.IosLyricsTranslationEngine
import com.kintmin.data.engine.translation.LyricsTranslator
import com.kintmin.data.engine.transliteration.LyricsTransliterator
import com.kintmin.data.engine.transliteration.LyricsTransliteratorImpl
import com.kintmin.data.engine.transliteration.openIpadicDictionary
import com.kintmin.data.file_share.client.MigrationDataSource
import com.kintmin.data.file_share.client.MigrationDataSourceImpl
import com.kintmin.data.file_share.server.createIosSharedFileShareServer
import com.kintmin.data.file_share.server.pc_upload.PlayableOnlyPcUploadHandler
import com.kintmin.data.local_datastore.createIosPreferencesDataStore
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.database.createIosJellyTubeDatabase
import com.kintmin.data.local_file.FileManager
import com.kintmin.data.local_file.FileManagerImpl
import com.kintmin.data.local_file.KARAOKE_PITCH
import com.kintmin.data.local_file.backup.BackupFolderAccess
import com.kintmin.data.local_file.backup.BookmarkBackupFolderAccess
import com.kintmin.data.local_file.downloadedAssetsDirectory
import com.kintmin.data.remote.youtube.transfer.IosYoutubeAudioDownloader
import com.kintmin.data.remote.youtube.transfer.YoutubeAudioDownloader
import com.kintmin.data.repository_impl.MigrationSendServerRepositoryImpl
import com.kintmin.data.repository_impl.PcFileShareServerRepositoryImpl
import com.kintmin.domain.device_transfer.repository.MigrationSendServerRepository
import com.kintmin.domain.pc_file_share.repository.PcFileShareServerRepository
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.dsl.module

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
    if (!EditionFeatures.APP_UPDATE_FROM_GITHUB) {
        single<AppUpdateDataSource> { AppStoreUpdateDataSource(get()) }
    }
    single<AudioEditor> { AudioEditorImpl() }
    single<AacEncoder> { AacEncoderImpl() }
    single<MelodySoundOpener> { MelodySoundOpenerImpl() }
    single<PitchEstimator> { IosPitchEstimator(pitchEstimatorBridge, downloadedAssetsDirectory(get()) / KARAOKE_PITCH) }
    single<FileManager> { FileManagerImpl() }
    single<BackupFolderAccess> { BookmarkBackupFolderAccess() }
    single<MigrationDataSource> { MigrationDataSourceImpl(get(), ::localDeviceName) }
    if (EditionFeatures.YOUTUBE) {
        single<YoutubeAudioDownloader> { IosYoutubeAudioDownloader(get(), youtubeTransferBridge, get(), get()) }
        // 브릿지 자체도 꺼낼 수 있어야 한다 — 끝난 전송 목록처럼 다운로더 밖의 일이 있다.
        single<IosYoutubeTransferBridge> { youtubeTransferBridge }
    }
    single { LyricsTranslator(IosLyricsTranslationEngine(lyricsTranslatorBridge), ::systemLanguageTag) }
    single<LyricsTransliterator> {
        val client = get<HttpClient>()
        val directory = downloadedAssetsDirectory(get())
        LyricsTransliteratorImpl { openIpadicDictionary(directory, client) }
    }

    // PC 수신과 데이터 보내기가 한 서버를 같이 쓴다.
    single { createIosSharedFileShareServer(get(), get(), get()) }
    single<PcFileShareServerRepository> { PcFileShareServerRepositoryImpl(get()) { PlayableOnlyPcUploadHandler(it) } }
    single<MigrationSendServerRepository> { MigrationSendServerRepositoryImpl(get()) }
}
