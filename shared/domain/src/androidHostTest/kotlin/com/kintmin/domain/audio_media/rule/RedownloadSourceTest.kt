package com.kintmin.domain.audio_media.rule

import com.kintmin.domain.edition.rule.EditionFeatures
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Test

class RedownloadSourceTest {

    private val youtubeSource = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"

    @Test
    fun `유튜브가 있는 출시 버전은 유튜브 원본을 다시 받는다`() {
        assumeTrue(EditionFeatures.YOUTUBE)

        assertTrue(RedownloadSource.isRedownloadable(youtubeSource))
    }

    @Test
    fun `유튜브를 덜어낸 출시 버전은 유튜브 원본도 다시 받지 않는다`() {
        assumeFalse(EditionFeatures.YOUTUBE)

        assertFalse(RedownloadSource.isRedownloadable(youtubeSource))
    }
}
