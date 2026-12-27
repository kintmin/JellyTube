package com.kintmin.jellytube.di

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.work.WorkerParameters
import com.kintmin.data.di.dataAndroidModule
import com.kintmin.data.di.dataCommonModule
import com.kintmin.domain.di.domainModule
import com.kintmin.presentation.di.presentationModule
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

class KoinGraphTest {

    /** 출시 버전이 등록을 덜어내면 남은 생성자가 그것을 받고 있지 않아야 한다. 스토어 버전은 `-Pjellytube.edition=store` 로 돌린다. */
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun `등록된 클래스의 생성자가 받는 타입은 모두 등록돼 있다`() {
        module {
            includes(dataCommonModule, domainModule, dataAndroidModule, presentationModule, appModule, workerModule)
        }.verify(
            extraTypes = listOf(
                Context::class,
                SavedStateHandle::class,
                WorkerParameters::class,
                Function0::class,
                Function1::class,
            ) + DATA_TYPES.map { Class.forName(it).kotlin },
        )
    }
}

// 등록 람다 안에서 직접 만들어 넘기는 값이다. shared:data 의 internal 타입이거나 앱 모듈이 보지 못하는 의존성이라 이름으로 가리킨다.
private val DATA_TYPES = listOf(
    "io.ktor.client.engine.HttpClientEngine",
    "com.kintmin.data.file_share.server.advertisement.ServiceAdvertiser",
    "com.kintmin.data.engine.translation.LyricsTranslationEngine",
)
