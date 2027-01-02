package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth

/** 다음 생물까지 이만큼 왔을 때부터 보인다. 늘 보이면 가까워진 것을 알 수 없다. */
private const val VISIBLE_FROM = .7f

private const val SIZE_RATIO = .36f
private const val VERTICAL_BIAS = -.5f

/** 자리의 오른쪽 끝에 걸친 데서 시작해 안으로 들어온다. */
private const val FAR_BIAS = 1.6f
private const val NEAR_BIAS = 1.16f

/** 다음 생물이 가까워지면 오른쪽 끝에서 다가오는 그림자. 아직 멀면 아무것도 없다. 자리 밖으로 걸치므로 부르는 쪽이 자른다. */
@Composable
fun BoxScope.ApproachingCreature(growth: SeaCreatureGrowth) {
    val next = growth.next ?: return
    val nearness = (growth.progress - VISIBLE_FROM) / (1 - VISIBLE_FROM)
    if (nearness < 0) return
    SeaCreatureShadow(
        modifier = Modifier
            .align(BiasAlignment(horizontalBias = lerp(FAR_BIAS, NEAR_BIAS, nearness), verticalBias = VERTICAL_BIAS))
            .fillMaxSize(SIZE_RATIO),
        creature = next,
    )
}

@Preview
@Composable
private fun ApproachingCreaturePreview() {
    val growth = SeaCreatureGrowth(lengthMillimeters = 240)
    JellyTubeTheme {
        Box(modifier = Modifier.width(360.dp).aspectRatio(2f).clipToBounds()) {
            SeaCreatureTank(modifier = Modifier.matchParentSize(), growth = growth)
            ApproachingCreature(growth)
        }
    }
}
