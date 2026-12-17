package com.kintmin.presentation.platform.device

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdateInstallerTest {

    private val ipaUrl = "https://github.com/kintmin/JellyTube/releases/download/mobile/v2.1.0/JellyTube_2.1.0(31)_release.ipa"

    @Test
    fun `SideStore 에는 받을 주소를 쿼리 값으로 인코딩해 넘긴다`() {
        assertEquals(
            "sidestore://install?url=https%3A%2F%2Fgithub.com%2Fkintmin%2FJellyTube%2Freleases%2Fdownload%2Fmobile%2Fv2.1.0%2FJellyTube_2.1.0%2831%29_release.ipa",
            AppUpdateInstaller.SideStore.installUri(ipaUrl),
        )
    }
}
