package com.kintmin.presentation.deeplink

import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.presentation.deeplink.DeepLinkConstants
import com.kintmin.presentation.deeplink.DeepLinkParser
import com.kintmin.presentation.navigation.NavigationEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class DeepLinkParserTest {

    private fun parse(url: String, playlistId: Int? = null, mediaId: Int? = null) =
        DeepLinkParser.parse(url, playlistId, mediaId)

    @Test
    fun `우리 주소가 아니면 아무 명령도 내지 않는다`() {
        assertEquals(emptyList<NavigationEvent>(), parse("http://www.jellytube.com/main/step"))
        assertEquals(emptyList<NavigationEvent>(), parse("https://evil.com/main/step"))
        assertEquals(emptyList<NavigationEvent>(), parse("https://www.jellytube.com/other/step"))
        assertEquals(emptyList<NavigationEvent>(), parse("https://www.jellytube.com"))
        assertEquals(emptyList<NavigationEvent>(), parse("not a url"))
    }

    @Test
    fun `iOS 커스텀 스킴도 같은 문법으로 받는다`() {
        // 스킴만 다르고 호스트·경로는 https 쪽과 같다. 두 플랫폼이 같은 답을 내야 한다.
        assertEquals(
            parse(DeepLinkConstants.UrlBuilder.stepScreen()),
            parse("jellytube://www.jellytube.com/main/step"),
        )
        assertEquals(
            listOf(
                NavigationEvent.PopAll,
                NavigationEvent.NavigateToMainPlaylistsTab,
                NavigationEvent.NavigateToLyricsViewer(9),
            ),
            parse("jellytube://www.jellytube.com/main/lyrics/9"),
        )
    }

    @Test
    fun `커스텀 스킴이어도 호스트가 다르면 거른다`() {
        assertEquals(emptyList<NavigationEvent>(), parse("jellytube://evil.com/main/step"))
        assertEquals(emptyList<NavigationEvent>(), parse("jellytubex://www.jellytube.com/main/step"))
    }

    @Test
    fun `프래그먼트로 경로를 가장한 주소는 명령을 내지 않는다`() {
        // 경로 없는 주소 뒤에 #/main/download?encodedUrl=... 을 붙여 웹뷰에 임의 주소를 넘기려는 꼴.
        assertEquals(
            emptyList<NavigationEvent>(),
            DeepLinkParser.parse(
                "https://www.jellytube.com#/main/download?encodedUrl=https%253A%252F%252Fevil.example",
                playingPlaylistId = null,
                playingMediaId = null,
            ),
        )
    }

    @Test
    fun `신뢰 호스트를 가장한 주소를 거른다`() {
        assertEquals(
            emptyList<NavigationEvent>(),
            parse("https://www.jellytube.com@evil.com/main/step"),
        )
        assertEquals(
            emptyList<NavigationEvent>(),
            parse("https://evil.com\\www.jellytube.com/main/step"),
        )
    }

    @Test
    fun `다운로드 딥링크는 빌더가 만든 주소를 그대로 되돌린다`() {
        assumeTrue(EditionFeatures.YOUTUBE)
        val target = "https://youtu.be/abc?v=1&t=2"
        val url = DeepLinkConstants.UrlBuilder.mainScreenDownloadTab(target)

        assertEquals(
            NavigationEvent.NavigateToMainDownloadTab(target),
            parse(url).last(),
        )
    }

    @Test
    fun `다운로드 딥링크는 두 번 인코딩된 주소도 받는다`() {
        assumeTrue(EditionFeatures.YOUTUBE)
        // 쿼리 값을 꺼낼 때 한 번, 키 이름대로 한 번 더 — 안드로이드가
        // `Uri.getQueryParameter` + `URLDecoder.decode` 로 하던 횟수와 같다.
        val url = "https://www.jellytube.com/main/download" +
            "?encodedUrl=https%253A%252F%252Fyoutu.be%252Fabc"

        assertEquals(
            NavigationEvent.NavigateToMainDownloadTab("https://youtu.be/abc"),
            parse(url).last(),
        )
    }

    @Test
    fun `유튜브를 덜어낸 출시 버전에서 받기 딥링크는 보던 화면을 건드리지 않는다`() {
        assumeFalse(EditionFeatures.YOUTUBE)
        assertEquals(emptyList<NavigationEvent>(), parse(DeepLinkConstants.UrlBuilder.mainScreenDownloadTab("https://youtu.be/abc")))
    }

    @Test
    fun `걸음 수를 덜어낸 출시 버전에서 걸음 딥링크는 보던 화면을 건드리지 않는다`() {
        assumeFalse(EditionFeatures.STEP_COUNT)
        assertEquals(emptyList<NavigationEvent>(), parse(DeepLinkConstants.UrlBuilder.stepScreen()))
    }

    @Test
    fun `재생 목록에서 온 플레이어 딥링크는 목록을 먼저 쌓는다`() {
        val url = DeepLinkConstants.UrlBuilder
            .playerScreen(DeepLinkConstants.PlayerScreenEntry.Playlist)

        assertEquals(
            listOf(
                NavigationEvent.PopAll,
                NavigationEvent.NavigateToMainPlaylistsTab,
                NavigationEvent.NavigateToPlaylistContent(playlistId = 7, focusAudioMediaId = 42),
                NavigationEvent.NavigateToPlayer,
            ),
            parse(url, playlistId = 7, mediaId = 42),
        )
    }

    @Test
    fun `재생 중이 아니면 재생 목록 진입이어도 플레이어만 띄운다`() {
        val url = DeepLinkConstants.UrlBuilder
            .playerScreen(DeepLinkConstants.PlayerScreenEntry.Playlist)

        assertEquals(
            listOf(
                NavigationEvent.PopAll,
                NavigationEvent.NavigateToMainPlaylistsTab,
                NavigationEvent.NavigateToPlayer,
            ),
            parse(url, playlistId = null, mediaId = 42),
        )
    }

    @Test
    fun `동기화 딥링크는 설정을 거치지 않고 공유를 여는 곡 추가 탭 위에 쌓는다`() {
        assertEquals(
            listOf(
                NavigationEvent.PopAll,
                NavigationEvent.NavigateToMainAddAudioTab,
                NavigationEvent.NavigateToDataMigrationShare,
                NavigationEvent.NavigateToDataMigrationSync,
            ),
            parse(DeepLinkConstants.UrlBuilder.dataMigrationSyncScreen()),
        )
    }
}
