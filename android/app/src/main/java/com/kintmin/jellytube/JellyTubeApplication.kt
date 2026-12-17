package com.kintmin.jellytube

import android.app.Application
import com.kintmin.data.di.dataAndroidModule
import com.kintmin.data.di.dataCommonModule
import com.kintmin.domain.di.domainModule
import com.kintmin.data.remote.sentry.initSentry
import com.kintmin.domain.user.usecase.RegisterUserUseCase
import com.kintmin.jellytube.di.appModule
import com.kintmin.jellytube.di.workerModule
import com.kintmin.jellytube.worker.DailyBackupSchedule
import com.kintmin.presentation.di.AppScope
import com.kintmin.presentation.di.presentationModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidLogger
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class JellyTubeApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initSentry(
            isDebug = BuildConfig.DEBUG,
            release = "${BuildConfig.APPLICATION_ID}@${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}",
        )
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@JellyTubeApplication)
            workManagerFactory()
            modules(
                dataCommonModule,
                domainModule,
                dataAndroidModule,
                presentationModule,
                appModule,
                workerModule,
            )
        }

        // 액티비티는 회전·재진입마다 다시 만들어져서 여기서 부른다.
        get<CoroutineScope>(AppScope).launch { get<RegisterUserUseCase>()() }
        DailyBackupSchedule.schedule(this)
    }
}
