package com.kintmin.data.local_db.mapper

import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.model.ThumbnailLayerBlend
import com.kintmin.domain.thumbnail_edit.model.ThumbnailPoint
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 썸네일 편집 문서의 `documentJson` 형식.
 *
 * [version]은 문서 구조가 바뀌어도 DB 마이그레이션 없이 읽는 쪽에서 처리하기 위한 값이다.
 */
@Serializable
private data class ThumbnailEditDocumentJson(
    val version: Int = CURRENT_VERSION,
    val canvasWidthPx: Int,
    val canvasHeightPx: Int,
    val backgroundArgb: Int,
    val imageLayers: List<ThumbnailImageLayerJson> = emptyList(),
    val penStrokes: List<ThumbnailStrokeJson> = emptyList(),
)

@Serializable
private data class ThumbnailImageLayerJson(
    val imageFileNameWithExt: String,
    val isBase: Boolean = false,
    /** left·top·right·bottom 네 값. 원본 안의 구간이라 0~1 비율이다. */
    val srcCrop: List<Float>,
    /** left·top·right·bottom 네 값. 캔버스 안의 자리라 픽셀이다. */
    val dstRect: List<Float>,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val blend: String = ThumbnailLayerBlend.Normal.name,
    val erases: List<ThumbnailStrokeJson> = emptyList(),
)

@Serializable
private data class ThumbnailStrokeJson(
    val kind: String,
    val widthPx: Float,
    /** x·y 를 번갈아 담는다. 점마다 객체를 만들면 저장 크기가 두 배가 된다. */
    val points: List<Int>,
    val colorArgb: Int = 0,
    val opacity: Float = 1f,
)

private const val CURRENT_VERSION = 1
private const val KIND_PEN = "pen"
private const val KIND_ERASE = "erase"

/** 모르는 필드가 생겨도 읽을 수 있게 한다. 앱을 되돌려 설치한 경우 등. */
private val documentJsonFormat = Json { ignoreUnknownKeys = true }

internal fun ThumbnailEditDocument.toDocumentJson(): String = documentJsonFormat.encodeToString(
    ThumbnailEditDocumentJson.serializer(),
    ThumbnailEditDocumentJson(
        canvasWidthPx = canvasWidthPx,
        canvasHeightPx = canvasHeightPx,
        backgroundArgb = backgroundArgb,
        imageLayers = imageLayers.map { layer ->
            ThumbnailImageLayerJson(
                imageFileNameWithExt = layer.imageFileNameWithExt,
                isBase = layer.isBase,
                srcCrop = layer.srcCrop.toJson(),
                dstRect = layer.dstRect.toJson(),
                rotationDeg = layer.rotationDeg,
                opacity = layer.opacity,
                blend = layer.blend.name,
                erases = layer.erases.map { it.toJson() },
            )
        },
        penStrokes = penStrokes.map { it.toJson() },
    ),
)

/**
 * 읽을 수 없는 JSON 이면 null. 꾸민 것을 잃을 뿐 저장된 썸네일 그림은 그대로라, 받아온 정본에서
 * 다시 시작하면 된다.
 */
internal fun String.toThumbnailEditDocumentOrNull(): ThumbnailEditDocument? = runCatching {
    val json = documentJsonFormat.decodeFromString(ThumbnailEditDocumentJson.serializer(), this)
    ThumbnailEditDocument(
        canvasWidthPx = json.canvasWidthPx,
        canvasHeightPx = json.canvasHeightPx,
        backgroundArgb = json.backgroundArgb,
        imageLayers = json.imageLayers.map { layer ->
            ThumbnailImageLayer(
                imageFileNameWithExt = layer.imageFileNameWithExt,
                isBase = layer.isBase,
                srcCrop = layer.srcCrop.toRect(),
                dstRect = layer.dstRect.toRect(),
                rotationDeg = layer.rotationDeg,
                opacity = layer.opacity,
                blend = layer.blend.toBlend(),
                erases = layer.erases.map { it.toErase() },
            )
        },
        penStrokes = json.penStrokes.map { it.toStroke() },
    )
}.getOrNull()

/**
 * 문서가 가리키는 그림 파일들. 기기를 옮길 때 이 파일도 함께 보내야 문서를 다시 그릴 수 있다.
 *
 * 읽을 수 없는 문서는 가리키는 것이 없다 — 어차피 열 수 없으니 파일을 보낼 이유도 없다.
 */
internal fun String.toThumbnailImageFileNames(): List<String> =
    toThumbnailEditDocumentOrNull()?.imageLayers?.map { it.imageFileNameWithExt }.orEmpty()

private fun ThumbnailRect.toJson() = listOf(left, top, right, bottom)

private fun List<Float>.toRect(): ThumbnailRect {
    require(size == 4) { "네 값이 아닌 구간입니다." }
    return ThumbnailRect(left = this[0], top = this[1], right = this[2], bottom = this[3])
}

/** 모르는 이름은 기본 합성으로 읽는다. 뒤 버전에서 더해진 방식일 수 있다. */
private fun String.toBlend(): ThumbnailLayerBlend =
    ThumbnailLayerBlend.entries.firstOrNull { it.name == this } ?: ThumbnailLayerBlend.Normal

private fun ThumbnailStroke.toJson() = when (this) {
    is ThumbnailStroke.Pen -> ThumbnailStrokeJson(
        kind = KIND_PEN,
        widthPx = widthPx,
        points = points.flatten(),
        colorArgb = colorArgb,
        opacity = opacity,
    )

    is ThumbnailStroke.Erase -> ThumbnailStrokeJson(
        kind = KIND_ERASE,
        widthPx = widthPx,
        points = points.flatten(),
    )
}

private fun ThumbnailStrokeJson.toStroke(): ThumbnailStroke = when (kind) {
    KIND_ERASE -> toErase()
    else -> ThumbnailStroke.Pen(
        points = points.toPoints(),
        widthPx = widthPx,
        colorArgb = colorArgb,
        opacity = opacity,
    )
}

private fun ThumbnailStrokeJson.toErase() = ThumbnailStroke.Erase(
    points = points.toPoints(),
    widthPx = widthPx,
)

private fun List<ThumbnailPoint>.flatten(): List<Int> = flatMap { listOf(it.x, it.y) }

/** 짝이 맞지 않는 마지막 값은 버린다. */
private fun List<Int>.toPoints(): List<ThumbnailPoint> =
    chunked(2).filter { it.size == 2 }.map { ThumbnailPoint(x = it[0], y = it[1]) }
