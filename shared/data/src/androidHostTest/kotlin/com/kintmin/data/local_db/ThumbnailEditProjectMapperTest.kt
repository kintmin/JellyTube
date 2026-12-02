package com.kintmin.data.local_db

import com.kintmin.data.local_db.mapper.toDocumentJson
import com.kintmin.data.local_db.mapper.toThumbnailEditDocumentOrNull
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailLayerBlend
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditProjectMapperTest {

    private val document = ThumbnailEditDocument
        .fromBaseImage("base.webp", imageWidthPx = 1280, imageHeightPx = 720)
        .addImageLayer(
            ThumbnailImageLayer(
                imageFileNameWithExt = "sticker.png",
                isBase = false,
                srcCrop = ThumbnailRect(left = 0.1f, top = 0.2f, right = 0.9f, bottom = 0.8f),
                dstRect = ThumbnailRect(left = 10f, top = 20f, right = 300f, bottom = 400f),
                rotationDeg = 15f,
                opacity = 0.5f,
                blend = ThumbnailLayerBlend.Difference,
                erases = listOf(
                    ThumbnailStroke.Erase(
                        points = listOf(ThumbnailPoint(1, 2), ThumbnailPoint(30, 40)),
                        widthPx = 8f,
                    ),
                ),
            )
        )
        .addPenStroke(
            ThumbnailStroke.Pen(
                points = listOf(ThumbnailPoint(0, 0), ThumbnailPoint(5, 20), ThumbnailPoint(40, 0)),
                widthPx = 3f,
                colorArgb = 0xFF00FF00.toInt(),
                opacity = 0.8f,
            )
        )
        .eraseOnPen(
            ThumbnailStroke.Erase(points = listOf(ThumbnailPoint(7, 7)), widthPx = 1f)
        )

    @Test
    fun `문서를 담았다가 다시 읽으면 그대로다`() {
        val restored = document.toDocumentJson().toThumbnailEditDocumentOrNull()

        assertEquals(document, restored)
    }

    @Test
    fun `읽을 수 없는 문서는 null 이다`() {
        assertNull("".toThumbnailEditDocumentOrNull())
        assertNull("{".toThumbnailEditDocumentOrNull())
        assertNull("""{"canvasWidthPx":512}""".toThumbnailEditDocumentOrNull())
    }

    @Test
    fun `구간이 네 값이 아니면 읽지 않는다`() {
        val broken = """
            {"version":1,"canvasWidthPx":512,"canvasHeightPx":512,"backgroundArgb":-16777216,
             "imageLayers":[{"imageFileNameWithExt":"a.webp","srcCrop":[0.0,0.0],"dstRect":[0.0,0.0,1.0,1.0]}]}
        """.trimIndent()

        assertNull(broken.toThumbnailEditDocumentOrNull())
    }

    @Test
    fun `모르는 합성 방식은 기본으로 읽는다`() {
        val future = """
            {"version":1,"canvasWidthPx":512,"canvasHeightPx":512,"backgroundArgb":-16777216,
             "imageLayers":[{"imageFileNameWithExt":"a.webp","srcCrop":[0.0,0.0,1.0,1.0],
             "dstRect":[0.0,0.0,512.0,512.0],"blend":"Kaleidoscope"}]}
        """.trimIndent()

        val restored = future.toThumbnailEditDocumentOrNull()

        assertEquals(ThumbnailLayerBlend.Normal, restored?.imageLayers?.single()?.blend)
    }

    @Test
    fun `점은 x 와 y 를 번갈아 담아 짝이 맞지 않는 값은 버린다`() {
        val odd = """
            {"version":1,"canvasWidthPx":512,"canvasHeightPx":512,"backgroundArgb":-16777216,
             "penStrokes":[{"kind":"pen","widthPx":2.0,"points":[1,2,3]}]}
        """.trimIndent()

        val restored = odd.toThumbnailEditDocumentOrNull()

        assertEquals(listOf(ThumbnailPoint(1, 2)), restored?.penStrokes?.single()?.points)
    }

    @Test
    fun `담긴 문서에는 점마다 객체가 생기지 않는다`() {
        val json = document.toDocumentJson()

        assertTrue(json, json.contains(""""points":[0,0,5,20,40,0]"""))
    }
}
