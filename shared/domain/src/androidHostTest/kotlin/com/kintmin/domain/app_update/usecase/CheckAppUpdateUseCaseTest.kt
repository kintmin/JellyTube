package com.kintmin.domain.app_update.usecase

import com.kintmin.domain.app_update.model.AppRelease
import com.kintmin.domain.app_update.model.AppUpdate
import com.kintmin.domain.app_update.model.StoreUpdate
import com.kintmin.domain.app_update.repository.AppUpdateRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CheckAppUpdateUseCaseTest {

    private fun useCase(latest: AppUpdate?) = CheckAppUpdateUseCase(
        mockk<AppUpdateRepository> { coEvery { fetchLatestUpdate() } returns Result.success(latest) },
    )

    @Test
    fun `지금 버전보다 높지 않은 릴리스는 새 버전이 아니다`() = runTest {
        val release = AppRelease(versionName = "2.1.0", downloadUrl = "https://dl/apk")

        assertNull(useCase(release)("2.1.0").getOrThrow())
        assertEquals(release, useCase(release)("2.0.0").getOrThrow())
    }

    @Test
    fun `스토어가 준 새 버전은 버전 이름을 비교하지 않고 그대로 준다`() = runTest {
        val update = StoreUpdate("https://store/app")

        assertEquals(update, useCase(update)("2.1.0").getOrThrow())
    }
}
