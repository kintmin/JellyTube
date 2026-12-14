package com.kintmin.data.di

import androidx.core.net.toUri
import kotlinx.io.asSource
import com.kintmin.data.audio_edit.AudioEditor
import com.kintmin.data.audio_edit.AudioEditorImpl
import com.kintmin.data.karaoke_pitch.AndroidPitchEstimator
import com.kintmin.data.karaoke_pitch.PitchEstimator
import com.kintmin.data.backup.BackupFolderAccess
import com.kintmin.data.backup.TreeBackupFolderAccess
import com.kintmin.data.data_migration.localDeviceName
import com.kintmin.data.data_migration.toMigrationInstanceName
import com.kintmin.data.device_status.DeviceStatus
import com.kintmin.data.device_status.DeviceStatusImpl
import com.kintmin.data.file_share.FileShareServerRepository
import com.kintmin.data.file_share.KeepAliveByForegroundService
import com.kintmin.data.file_share.NsdAdvertiser
import com.kintmin.data.local_datastore.createAndroidPreferencesDataStore
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.database.createAndroidJellyTubeDatabase
import com.kintmin.data.local_file.FileManager
import com.kintmin.data.local_file.FileManagerImpl
import com.kintmin.data.network.createLocalNetworkHttpClient
import com.kintmin.data.network.data_source.MigrationDataSource
import com.kintmin.data.network.data_source_impl.MigrationDataSourceImpl
import com.kintmin.data.translation.BergamotLyricsTranslationEngine
import com.kintmin.data.translation.LyricsTranslator
import com.kintmin.data.transliteration.LyricsTransliterator
import com.kintmin.data.transliteration.LyricsTransliteratorImpl
import com.kintmin.data.transliteration.openIpadicDictionary
import com.kintmin.data.youtube.InProcessYoutubeAudioDownloader
import com.kintmin.data.youtube.YoutubeAudioDownloader
import com.kintmin.domain.data_migration.repository.MigrationSendServerRepository
import com.kintmin.domain.file_share.repository.PcFileShareServerRepository
import com.kintmin.domain.user.repository.UserRepository
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toOkioPath
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

val dataAndroidModule: Module = module {
    single { createAndroidPreferencesDataStore(androidContext()) }
    single<JellyTubeDatabase> { createAndroidJellyTubeDatabase(androidContext()) }
    single<DeviceStatus> { DeviceStatusImpl(androidContext()) }
    single<FileManager> { FileManagerImpl(androidContext()) }
    single<BackupFolderAccess> { TreeBackupFolderAccess(androidContext()) }
    single {
        val directory = androidContext().noBackupFilesDir.toOkioPath() / "translation"
        LyricsTranslator(BergamotLyricsTranslationEngine(directory, get()))
    }
    single<LyricsTransliterator> {
        val directory = androidContext().noBackupFilesDir.toOkioPath()
        val client = get<HttpClient>()
        LyricsTransliteratorImpl { openIpadicDictionary(directory, client) }
    }
    single<AudioEditor> { AudioEditorImpl(androidContext()) }
    single<PitchEstimator> { AndroidPitchEstimator(androidContext()) }
    // WorkManager 가 앱을 살려 두므로 앱 프로세스 안에서 받는다.
    single<YoutubeAudioDownloader> { get<InProcessYoutubeAudioDownloader>() }
    single<MigrationDataSource> {
        val context = androidContext()
        MigrationDataSourceImpl(createLocalNetworkHttpClient()) { localDeviceName(context) }
    }

    // PC 수신과 한 서버를 같이 쓴다.
    single {
        val context = androidContext()
        val userRepository = get<UserRepository>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        FileShareServerRepository(
            scope = scope,
            appLog = get(),
            uploadTempDir = context.cacheDir.path,
            receiveKeepAlive = KeepAliveByForegroundService,
            advertiser = NsdAdvertiser(context, scope, get()) {
                toMigrationInstanceName(localDeviceName(context), userRepository.getUserId().getOrNull())
            },
            openDeviceAudio = { uri ->
                runCatching { context.contentResolver.openInputStream(uri.toUri())?.asSource() }.getOrNull()
            },
        )
    }
        .binds(arrayOf(PcFileShareServerRepository::class, MigrationSendServerRepository::class))
}
