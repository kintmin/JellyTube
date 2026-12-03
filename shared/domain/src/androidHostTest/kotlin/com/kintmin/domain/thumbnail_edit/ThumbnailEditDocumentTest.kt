package com.kintmin.domain.thumbnail_edit

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailEditDocumentTest {

    private val empty = ThumbnailEditDocument.empty()

    private fun pen(x: Int = 0, y: Int = 0, widthPx: Float = 4f, opacity: Float = 1f) = ThumbnailStroke.Pen(
        points = listOf(ThumbnailPoint(x, y)),
        widthPx = widthPx,
        colorArgb = 0xFFFF0000.toInt(),
        opacity = opacity,
    )

    private fun erase(x: Int = 0, y: Int = 0, widthPx: Float = 8f) = ThumbnailStroke.Erase(
        points = listOf(ThumbnailPoint(x, y)),
        widthPx = widthPx,
    )

    private fun imageLayer(name: String = "a.webp") = ThumbnailImageLayer.filling(
        imageFileNameWithExt = name,
        isBase = false,
        canvasWidthPx = 100,
        canvasHeightPx = 100,
    )

    @Test
    fun `빈 문서는 512 정사각이고 불투명한 검정 바탕이다`() {
        assertEquals(512, empty.canvasWidthPx)
        assertEquals(512, empty.canvasHeightPx)
        assertEquals(0xFF000000.toInt(), empty.backgroundArgb)
        assertTrue(empty.imageLayers.isEmpty())
        assertTrue(empty.penStrokes.isEmpty())
    }

    @Test
    fun `받아온 썸네일로 열면 그 비율을 그대로 쓴다`() {
        val document = ThumbnailEditDocument.fromBaseImage("base.webp", imageWidthPx = 1280, imageHeightPx = 720)

        assertEquals(1280, document.canvasWidthPx)
        assertEquals(720, document.canvasHeightPx)
        assertEquals(1, document.imageLayers.size)
        assertTrue(document.imageLayers.single().isBase)
        assertEquals(
            ThumbnailRect(left = 0f, top = 0f, right = 1280f, bottom = 720f),
            document.imageLayers.single().dstRect,
        )
    }

    @Test
    fun `상한을 넘는 썸네일은 비율을 지키며 줄인다`() {
        val document = ThumbnailEditDocument.fromBaseImage("base.webp", imageWidthPx = 6000, imageHeightPx = 3000)

        assertEquals(2048, document.canvasWidthPx)
        assertEquals(1024, document.canvasHeightPx)
    }

    @Test
    fun `크롭하면 캔버스가 줄고 레이어와 획이 함께 당겨 온다`() {
        val document = ThumbnailEditDocument.fromBaseImage("base.webp", imageWidthPx = 500, imageHeightPx = 500)
            .addPenStroke(pen(x = 300, y = 300))

        val cropped = document.cropTo(left = 100, top = 100, right = 400, bottom = 400)

        assertEquals(300, cropped.canvasWidthPx)
        assertEquals(300, cropped.canvasHeightPx)
        assertEquals(
            ThumbnailRect(left = -100f, top = -100f, right = 400f, bottom = 400f),
            cropped.imageLayers.single().dstRect,
        )
        assertEquals(ThumbnailPoint(200, 200), cropped.penStrokes.single().points.single())
    }

    @Test
    fun `캔버스를 넓히면 그려 둔 것이 그만큼 밀려난다`() {
        val document = empty.addPenStroke(pen(x = 10, y = 10))

        val widened = document.cropTo(left = -50, top = -50, right = 562, bottom = 562)

        assertEquals(612, widened.canvasWidthPx)
        assertEquals(ThumbnailPoint(60, 60), widened.penStrokes.single().points.single())
    }

    @Test
    fun `크롭은 상한과 하한을 넘지 않는다`() {
        assertEquals(64, empty.cropTo(left = 0, top = 0, right = 10, bottom = 10).canvasWidthPx)
        assertEquals(2048, empty.cropTo(left = 0, top = 0, right = 9999, bottom = 9999).canvasHeightPx)
    }

    @Test
    fun `이미지 레이어는 네 장까지만 들어간다`() {
        var document = empty
        repeat(4) { index -> document = document.addImageLayer(imageLayer("$index.webp")) }

        assertFalse(document.canAddImageLayer)
        assertEquals(document, document.addImageLayer(imageLayer("over.webp")))
        assertEquals(4, document.imageLayers.size)
    }

    @Test
    fun `획 상한을 넘으면 더 들어가지 않는다`() {
        var document = empty
        repeat(ThumbnailEditDocument.MAX_STROKE_COUNT) { document = document.addPenStroke(pen()) }

        assertFalse(document.canAddStroke)
        assertEquals(document, document.addPenStroke(pen()))
    }

    @Test
    fun `점 상한에 닿으면 획 수가 남아도 더 담지 않는다`() {
        // 한 점마다 꺾여 간소화로 줄지 않는 획
        val zigzag = (0 until 300).map { ThumbnailPoint(x = it, y = if (it % 2 == 0) 0 else 40) }
        var document = empty
        repeat(100) { document = document.addPenStroke(pen().copy(points = zigzag)) }

        assertFalse(document.canAddStroke)
        assertTrue(document.penStrokes.size < ThumbnailEditDocument.MAX_STROKE_COUNT)
        assertTrue(
            "${document.totalPointCount} 점",
            document.totalPointCount <= ThumbnailEditDocument.MAX_TOTAL_POINT_COUNT + zigzag.size,
        )
    }

    @Test
    fun `점이 없는 획은 버린다`() {
        val blank = ThumbnailStroke.Pen(points = emptyList(), widthPx = 4f, colorArgb = 0, opacity = 1f)

        assertEquals(empty, empty.addPenStroke(blank))
    }

    @Test
    fun `1px 보다 가는 획과 범위를 벗어난 투명도는 맞춰 담는다`() {
        val document = empty.addPenStroke(pen(widthPx = 0.1f, opacity = 2f))

        val stroke = document.penStrokes.single() as ThumbnailStroke.Pen
        assertEquals(1f, stroke.widthPx, 0f)
        assertEquals(1f, stroke.opacity, 0f)
    }

    @Test
    fun `그림을 앞이나 뒤 자리로 옮긴다`() {
        val document = empty
            .addImageLayer(imageLayer("a.webp"))
            .addImageLayer(imageLayer("b.webp"))
            .addImageLayer(imageLayer("c.webp"))

        assertEquals(
            listOf("c.webp", "a.webp", "b.webp"),
            document.moveImageLayer(from = 2, to = 0).imageLayers.map { it.imageFileNameWithExt },
        )
        assertEquals(
            listOf("b.webp", "a.webp", "c.webp"),
            document.moveImageLayer(from = 0, to = 1).imageLayers.map { it.imageFileNameWithExt },
        )
    }

    @Test
    fun `없는 자리로 옮기거나 제자리로 옮기면 그대로다`() {
        val document = empty.addImageLayer(imageLayer("a.webp")).addImageLayer(imageLayer("b.webp"))

        assertEquals(document, document.moveImageLayer(from = 0, to = 0))
        assertEquals(document, document.moveImageLayer(from = 0, to = 5))
        assertEquals(document, document.moveImageLayer(from = -1, to = 1))
    }

    @Test
    fun `지우개는 펜과 같은 목록에 시간순으로 들어간다`() {
        val document = empty
            .addPenStroke(pen(x = 1))
            .eraseOnPen(erase(x = 2))
            .addPenStroke(pen(x = 3))

        assertEquals(
            listOf(1, 2, 3),
            document.penStrokes.map { it.points.single().x },
        )
        assertTrue(document.penStrokes[1] is ThumbnailStroke.Erase)
    }
}
