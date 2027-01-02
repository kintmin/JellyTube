package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text
import kotlin.math.roundToInt

/** 다음 생물까지 이만큼도 남지 않았으면 조금만 더 하면 된다고 알린다. */
private const val ALMOST_MILLIMETERS = 30

/** 몸이 빛난 뒤 어디까지 왔는지 알리기까지. */
private const val READING_DELAY_SECONDS = .3f

/** 이번에 얼마나 자라 어디까지 왔는지. 글과 줄자가 방울이 들어가는 때에 맞춰 는다. 줄자만 [horizontalPadding] 없이 끝까지 놓인다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrowthSummary(timeline: GrowthTimeline, seconds: State<Float>, horizontalPadding: Dp, modifier: Modifier = Modifier) {
    val length by remember(timeline) { derivedStateOf { timeline.lengthAt(seconds.value).roundToInt() } }
    val isTold by remember(timeline) { derivedStateOf { seconds.value >= timeline.glowAt + READING_DELAY_SECONDS } }
    val grown = length - timeline.previous.lengthMillimeters
    Column(
        // 움직이는 동안 읽으면 글이 계속 바뀌어, 다 자란 것을 한 번에 읽힌다.
        modifier = modifier.clearAndSetSemantics { contentDescription = timeline.spokenText },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = timeline.growth.creature.text.name, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text = lengthText(length), style = MaterialTheme.typography.titleLarge)
                GrownPill(
                    modifier = Modifier.alpha(if (grown > 0) 1f else 0f),
                    millimeters = grown,
                    finalMillimeters = timeline.growth.lengthMillimeters - timeline.previous.lengthMillimeters,
                )
            }
        }
        GrowthRuler(timeline = timeline, seconds = seconds)
        Text(
            modifier = Modifier.padding(horizontal = horizontalPadding),
            text = if (isTold) timeline.reachedText else SeaCreatureGrowth(length).goalText,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

/** 다 자란 뒤에 어디까지 왔는지. */
private val GrowthTimeline.reachedText: String
    get() {
        val next = growth.next
        val left = (next?.metAtMillimeters ?: SeaCreatureGrowth.FULL_GROWN_MILLIMETERS) - growth.lengthMillimeters
        return when (val quarters = passedWaypoint?.quarters) {
            null -> if (next != null && left <= ALMOST_MILLIMETERS) "${lengthText(left)}만 더 자라면 새로운 생물을 만납니다" else growth.goalText
            else -> "${if (next != null) "다음 생물까지" else "다 자랄 때까지"} ${quarterTextOf(quarters)} 왔습니다"
        }
    }

private fun quarterTextOf(quarters: Int): String = if (quarters == 2) "절반" else "4분의 $quarters"

private val GrowthTimeline.spokenText: String
    get() {
        val grown = lengthText(growth.lengthMillimeters - previous.lengthMillimeters)
        return "${growth.creature.text.name}, 이번에 $grown 자라 ${lengthText(growth.lengthMillimeters)}가 됐습니다. $reachedText"
    }

@Preview
@Composable
private fun GrowthSummaryPreview() {
    val previous = SeaCreatureGrowth(lengthMillimeters = 231)
    val timeline = GrowthTimeline.of(previous, previous.grownBy(12), hitCount = 12) ?: return
    JellyTubeTheme { GrowthSummary(timeline = timeline, seconds = remember { mutableFloatStateOf(1.2f) }, horizontalPadding = 20.dp) }
}
