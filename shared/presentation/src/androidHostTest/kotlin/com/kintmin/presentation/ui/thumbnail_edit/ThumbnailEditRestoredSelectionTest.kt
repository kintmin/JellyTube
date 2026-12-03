package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailLayerBlend
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThumbnailEditRestoredSelectionTest {

    private fun layer(name: String) = ThumbnailImageLayer(
        imageFileNameWithExt = name,
        isBase = false,
        dstRect = ThumbnailRect(left = 0f, top = 0f, right = 100f, bottom = 100f),
        rotationDeg = 0f,
        opacity = 1f,
        blend = ThumbnailLayerBlend.Normal,
    )

    private val base = ThumbnailEditDocument.fromBaseImage("base.webp", imageWidthPx = 512, imageHeightPx = 512)
    private val withTwo = base.addImageLayer(layer("a.png")).addImageLayer(layer("b.png"))

    private fun state(document: ThumbnailEditDocument, selected: Int?) =
        ThumbnailEditUiState.getMock().copy(document = document, selectedLayerIndex = selected)

    @Test
    fun `그림이 줄어든 문서로 돌아가면 고른 것을 푼다`() {
        val next = state(withTwo, selected = 2).withRestoredDocument(base)

        assertNull(next.selectedLayerIndex)
    }

    @Test
    fun `순서가 바뀐 문서로 돌아가면 고른 것을 푼다`() {
        val reordered = withTwo.moveImageLayer(from = 1, to = 2)

        assertNull(state(withTwo, selected = 1).withRestoredDocument(reordered).selectedLayerIndex)
    }

    @Test
    fun `그림 자리는 그대로이고 값만 달라지면 고른 채로 둔다`() {
        val dimmed = withTwo.replaceImageLayer(index = 1, layer = withTwo.imageLayers[1].copy(opacity = 0.5f))

        assertEquals(1, state(withTwo, selected = 1).withRestoredDocument(dimmed).selectedLayerIndex)
    }
}
