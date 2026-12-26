package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.withTransform
import com.kintmin.domain.ear_training.model.SeaCreature
import kotlin.math.min

/**
 * 생물 하나의 움직이는 그림. [bounds] 는 그림의 좌표에서 화면에 보일 자리다.
 * [draw] 는 시각 t(초)의 모습을 그리고, 멈춘 그림으로 쓸 때는 [stillAt] 의 모습을 쓴다.
 */
internal class SeaCreaturePicture(val bounds: Rect, val stillAt: Float, val draw: SeaPen.(t: Float) -> Unit)

/** 자리 가운데에 [creature] 를 다 보이게 그린다. [seconds] 는 멈춘 모습에서 움직인 시간이다. */
internal fun SeaPen.creature(creature: SeaCreature, seconds: Float) {
    val picture = creature.picture
    val bounds = picture.bounds
    val center = scope.center
    val scale = min(scope.size.width / bounds.width, scope.size.height / bounds.height)
    scope.withTransform({
        translate(center.x - bounds.center.x * scale, center.y - bounds.center.y * scale)
        scale(scale, scale, Offset.Zero)
    }) { picture.draw(this@creature, picture.stillAt + seconds) }
}

private val SeaCreature.picture: SeaCreaturePicture
    get() = when (this) {
        SeaCreature.COPEPOD -> CopepodPicture
        SeaCreature.SNAPPING_SHRIMP -> SnappingShrimpPicture
        SeaCreature.YOUNG_OCTOPUS -> YoungOctopusPicture
        SeaCreature.SPINY_LOBSTER -> SpinyLobsterPicture
        SeaCreature.MIDSHIPMAN -> MidshipmanPicture
        SeaCreature.BROWN_CROAKER -> BrownCroakerPicture
        SeaCreature.SEA_LION -> SeaLionPicture
        SeaCreature.BOTTLENOSE_DOLPHIN -> BottlenoseDolphinPicture
        SeaCreature.ORCA -> OrcaPicture
        SeaCreature.HUMPBACK_WHALE -> HumpbackWhalePicture
        SeaCreature.SPERM_WHALE -> SpermWhalePicture
        SeaCreature.BLUE_WHALE -> BlueWhalePicture
    }
