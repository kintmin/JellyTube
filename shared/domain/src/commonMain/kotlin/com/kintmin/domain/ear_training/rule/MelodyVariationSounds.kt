package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.MelodyVariationQuestion
import com.kintmin.domain.ear_training.model.Motif
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 풀이는 처음 멜로디에 바뀐 것을 하나씩 더해 간다. */
fun MelodyVariationQuestion.soundOf(part: EarTestPart): EarTestSound = when (part) {
    EarTestPart.WHOLE, EarTestPart.QUESTION -> soundOfMotifs(motif, motifWith(answer))
    EarTestPart.SOLUTION -> {
        val variations = answer.sorted()
        soundOfMotifs(motif, *variations.indices.map { motifWith(variations.take(it + 1).toSet()) }.toTypedArray())
    }
}

/** 채점한 뒤 보기 하나가 내는 소리. 같은 멜로디를 그 방식으로만 바꾼다. */
fun MelodyVariationQuestion.soundOfAnswer(variation: MelodyVariation): MelodyScore =
    soundOfMotifs(motif, motifWith(setOf(variation))).score

private fun MelodyVariationQuestion.soundOfMotifs(vararg motifs: Motif): EarTestSound = earTestSoundOf {
    motifs.forEachIndexed { index, motif ->
        if (index > 0) repeat(2) { rest() }
        mark(EarTestStep.Melody(index))
        motif.steps.zip(motif.lengths) { step, length -> playNote(midiOf(step), length * MelodyNote.TICKS_PER_BEAT / 2) }
    }
}
