package com.kintmin.data.di

import androidx.core.net.toUri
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
import com.kintmin.data.engine.pitch.AndroidPitchEstimator
import com.kintmin.data.engine.pitch.PitchEstimator
import com.kintmin.data.engine.translation.BergamotLyricsTranslationEngine
import com.kintmin.data.engine.translation.LyricsTranslator
import com.kintmin.data.engine.transliteration.LyricsTransliterator
import com.kintmin.data.engine.transliteration.LyricsTransliteratorImpl
import com.kintmin.data.engine.transliteration.openIpadicDictionary
import com.kintmin.data.file_share.client.MigrationDataSource
import com.kintmin.data.file_share.client.MigrationDataSourceImpl
import com.kintmin.data.file_share.client.createLocalNetworkHttpClient
import com.kintmin.data.file_share.server.SharedFileShareServer
import com.kintmin.data.file_share.server.advertisement.NsdAdvertiser
import com.kintmin.data.file_share.server.advertisement.toMigrationInstanceName
import com.kintmin.data.local_datastore.createAndroidPreferencesDataStore
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.database.createAndroidJellyTubeDatabase
import com.kintmin.data.local_file.FileManager
import com.kintmin.data.local_file.FileManagerImpl
import com.kintmin.data.local_file.backup.BackupFolderAccess
import com.kintmin.data.local_file.backup.TreeBackupFolderAccess
import com.kintmin.data.remote.youtube.transfer.InProcessYoutubeAudioDownloader
import com.kintmin.data.remote.youtube.transfer.YoutubeAudioDownloader
import com.kintmin.data.repository_impl.MigrationSendServerRepositoryImpl
import com.kintmin.data.repository_impl.PcFileShareServerRepositoryImpl
import com.kintmin.domain.device_transfer.repository.MigrationSendServerRepository
import com.kintmin.domain.pc_file_share.repository.PcFileShareServerRepository
import com.kintmin.domain.user.repository.UserRepository
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.io.asSource
import okio.Path.Companion.toOkioPath
import com.kintmin.data.remote.store.PlayStoreUpdateDataSource
import com.kintmin.data.remote.app_update.AppUpdateDataSource
import com.kintmin.domain.edition.rule.EditionFeatures
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

val dataAndroidModule: Module = module {
    single { createAndroidPreferencesDataStore(androidContext()) }
    single<JellyTubeDatabase> { createAndroidJellyTubeDatabase(androidContext()) }
    single<DeviceStatus> { DeviceStatusImpl(androidContext()) }
    if (!EditionFeatures.APP_UPDATE_FROM_GITHUB) {
        single<AppUpdateDataSource> { PlayStoreUpdateDataSource(androidContext()) }
    }
    single<FileManager> { FileManagerImpl(androidContext()) }
    single<BackupFolderAccess> { TreeBackupFolderAccess(androidContext()) }
    single {
        val directory = androidContext().noBackupFilesDir.toOkioPath() / "translation"
        LyricsTranslator(BergamotLyricsTranslationEngine(directory, get()), ::systemLanguageTag)
    }
    single<LyricsTransliterator> {
        val directory = androidContext().noBackupFilesDir.toOkioPath()
        val client = get<HttpClient>()
        LyricsTransliteratorImpl { openIpadicDictionary(directory, client) }
    }
    single<AudioEditor> { AudioEditorImpl(androidContext()) }
    single<AacEncoder> { AacEncoderImpl() }
    single<MelodySoundOpener> { MelodySoundOpenerImpl(androidContext()) }
    single<PitchEstimator> { AndroidPitchEstimator(androidContext()) }
    if (EditionFeatures.YOUTUBE) {
        // WorkManager 가 앱을 살려 두므로 앱 프로세스 안에서 받는다.
        single<YoutubeAudioDownloader> { get<InProcessYoutubeAudioDownloader>() }
    }
    single<MigrationDataSource> {
        val context = androidContext()
        MigrationDataSourceImpl(createLocalNetworkHttpClient()) { localDeviceName(context) }
    }

    // PC 수신과 한 서버를 같이 쓴다.
    single {
        val context = androidContext()
        val userRepository = get<UserRepository>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        SharedFileShareServer(
            scope = scope,
            appLog = get(),
            uploadTempDir = context.cacheDir.path,
            receiveKeepAlive = get(),
            advertiser = NsdAdvertiser(context, scope, get()) {
                toMigrationInstanceName(localDeviceName(context), userRepository.getUserId().getOrNull())
            },
            openDeviceAudio = { uri ->
                runCatching { context.contentResolver.openInputStream(uri.toUri())?.asSource() }.getOrNull()
            },
        )
    }
    single<PcFileShareServerRepository> { PcFileShareServerRepositoryImpl(get()) }
    single<MigrationSendServerRepository> { MigrationSendServerRepositoryImpl(get()) }
}
