package com.kintmin.presentation.ui.ear_training.arcade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ArcadeGame

/** 그림의 좌표로 잰 크기. */
private val PICTURE_SIZE = Size(48f, 36f)

/** 무엇을 가려 듣는 게임인지 보이는 그림. 둘레의 글과 같은 색이다. */
@Composable
internal fun ArcadeGamePicture(game: ArcadeGame, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier = modifier) {
        scale(size.width / PICTURE_SIZE.width, size.height / PICTURE_SIZE.height, pivot = Offset.Zero) {
            PicturePen(this, color).game(game)
        }
    }
}

private class PicturePen(private val scope: DrawScope, private val color: Color) {

    fun game(game: ArcadeGame) = when (game) {
        ArcadeGame.PITCH -> keys()
        ArcadeGame.CHORD_KIND -> sunAndDrop()
        ArcadeGame.INTERVAL -> jumps()
        ArcadeGame.CADENCE -> stopAndArrow()
        ArcadeGame.MELODY_VARIATION -> melodies()
        ArcadeGame.METER -> countedBeats()
        ArcadeGame.DRUM_RHYTHM -> drumCells()
        ArcadeGame.MELODY_RHYTHM -> melodyCells()
        ArcadeGame.MELODY_CHORD -> chordsUnderNotes()
    }

    private fun keys() = repeat(5) { cell(3f + it * 9, 5f, 7.6f, 26f, alpha = if (it == 2) 1f else .38f) }

    private fun sunAndDrop() {
        val center = Offset(13f, 18f)
        dot(center.x, center.y, 6f)
        repeat(8) { ray -> scope.rotate(ray * 45f, center) { line(listOf(Offset(13f, 7.5f), Offset(13f, 5f))) } }
        val drop = Path().apply {
            moveTo(37f, 7f)
            cubicTo(41.5f, 13f, 44f, 16.5f, 44f, 20f)
            arcTo(Rect(Offset(37f, 20f), 7f), startAngleDegrees = 0f, sweepAngleDegrees = 180f, forceMoveTo = false)
            cubicTo(30f, 16.5f, 32.5f, 13f, 37f, 7f)
            close()
        }
        scope.drawPath(drop, color, alpha = .55f)
    }

    private fun jumps() {
        val low = listOf(Offset(4f, 29f), Offset(11f, 22f), Offset(18f, 29f))
        val high = listOf(Offset(26f, 29f), Offset(35f, 7f), Offset(44f, 29f))
        line(low, alpha = .5f)
        low.forEach { dot(it.x, it.y, 2.8f, alpha = .55f) }
        line(high)
        high.forEach { dot(it.x, it.y, 3f) }
    }

    private fun stopAndArrow() {
        line(listOf(Offset(3f, 9f), Offset(33f, 9f)))
        cell(37f, 4.5f, 9f, 9f)
        line(listOf(Offset(3f, 27f), Offset(43f, 27f)), alpha = .55f)
        line(listOf(Offset(37f, 21f), Offset(44f, 27f), Offset(37f, 33f)), alpha = .55f)
    }

    private fun melodies() {
        line(listOf(Offset(4f, 11f), Offset(14f, 6f), Offset(24f, 12f), Offset(34f, 7f), Offset(44f, 10f)), alpha = .5f)
        line(listOf(Offset(4f, 27f), Offset(14f, 22f), Offset(24f, 28f), Offset(34f, 23f), Offset(44f, 32f)))
        dot(44f, 32f, 3.4f)
    }

    private fun countedBeats() {
        dot(8f, 10f, 5f)
        listOf(22f, 34f).forEach { dot(it, 10f, 2.8f, alpha = .6f) }
        dot(8f, 27f, 5f)
        listOf(20f, 31f, 42f).forEach { dot(it, 27f, 2.8f, alpha = .6f) }
    }

    private fun drumCells() = listOf(setOf(0, 3, 4), setOf(2, 5)).forEachIndexed { row, hits ->
        repeat(6) { cell(3 + it * 7.4f, 5f + row * 15, 6f, 11f, alpha = if (it in hits) 1f else .3f) }
    }

    private fun melodyCells() {
        cell(3f, 20f, 12f, 7f)
        cell(17f, 12f, 6f, 7f)
        cell(25f, 5f, 12f, 7f)
        cell(39f, 14f, 6f, 7f)
        line(listOf(Offset(3f, 32f), Offset(45f, 32f)), alpha = .35f)
    }

    private fun chordsUnderNotes() {
        dot(12f, 6f, 3.4f)
        scope.drawCircle(color, radius = 3.4f, center = Offset(36f, 6f), style = Stroke(width = 2f))
        listOf(15f, 22.5f, 30f).forEach { top ->
            cell(5f, top, 14f, 5f)
            cell(29f, top, 14f, 5f, alpha = .4f)
        }
    }

    private fun dot(x: Float, y: Float, radius: Float, alpha: Float = 1f) =
        scope.drawCircle(color, radius = radius, center = Offset(x, y), alpha = alpha)

    private fun cell(left: Float, top: Float, width: Float, height: Float, alpha: Float = 1f) =
        scope.drawRoundRect(color, Offset(left, top), Size(width, height), CornerRadius(1.5f), alpha = alpha)

    private fun line(points: List<Offset>, alpha: Float = 1f) {
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        scope.drawPath(path, color, alpha, Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Preview
@Composable
private fun ArcadeGamePicturePreview() {
    JellyTubeTheme {
        Row { ArcadeGame.entries.forEach { ArcadeGamePicture(game = it, modifier = Modifier.size(DpSize(48.dp, 36.dp))) } }
    }
}
