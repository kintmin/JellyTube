package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface ChordStudioIntent {
    /** 만들던 곡의 [placement] 에 붙일 것을 고르기 시작한다. [pcmOf] 는 함께 들려줄 그 곡의 음원이다. */
    data class OnOpenPlacement(
        val placement: ChordPlacement,
        val pcmOf: (MelodyMaterial) -> MelodyPcm?,
    ) : ChordStudioIntent

    data class OnClickPaste(val sample: ChordSample) : ChordStudioIntent, ThrottledIntent

    /** 들은 그대로 새 멜로디 프로젝트로 보낸다. */
    data class OnClickSend(val sample: ChordSample) : ChordStudioIntent
    data class OnConfirmSend(val name: String) : ChordStudioIntent
    data object OnDismissSend : ChordStudioIntent

    data class OnSelectStartingPoint(val startingPoint: ChordStudioUiState.StartingPoint) : ChordStudioIntent
    data class OnChooseTheme(val theme: SongTheme) : ChordStudioIntent
    data class OnSelectFlow(val flow: ThemeFlow) : ChordStudioIntent

    data class OnSelectFeeling(val feeling: ChordFeeling?) : ChordStudioIntent
    data class OnSelectStyle(val style: ChordStyle?) : ChordStudioIntent
    data class OnSelectPattern(val pattern: ChordPattern) : ChordStudioIntent
    data class OnSelectInstrument(val instrument: MelodyInstrument) : ChordStudioIntent
    data class OnClickSample(val sample: ChordSample) : ChordStudioIntent
    data class OnClickShowChord(val sample: ChordSample.Plain) : ChordStudioIntent
    data object OnDismissChord : ChordStudioIntent
    data class OnChangeStage(val stage: ChordStudioUiState.Stage) : ChordStudioIntent

    data class OnStartLinking(val progression: ChordProgression) : ChordStudioIntent
    data class OnClickLink(val next: LinkedChord) : ChordStudioIntent, ThrottledIntent
    data class OnSelectStart(val start: PitchName) : ChordStudioIntent
    data object OnClickUndo : ChordStudioIntent
    data object OnClickRedo : ChordStudioIntent

    data class OnStartVarying(val sample: ChordSample.Varied) : ChordStudioIntent
    data class OnSelectTechniqueGroup(val group: ChordTechniqueGroup?) : ChordStudioIntent
    data class OnSelectTempo(val tempo: ChordTempo) : ChordStudioIntent
    data class OnSelectDynamics(val dynamics: ChordDynamics) : ChordStudioIntent
    data class OnToggleTechnique(val technique: ChordTechnique) : ChordStudioIntent
    data class OnClickShowTechnique(val technique: ChordTechnique) : ChordStudioIntent
    data object OnDismissTechnique : ChordStudioIntent

    data object OnClickMoreTunes : ChordStudioIntent
    data class OnChooseTune(val tune: Tune) : ChordStudioIntent
    data class OnSelectRhythm(val rhythm: TuneRhythm) : ChordStudioIntent
    data class OnSelectContour(val contour: TuneContour) : ChordStudioIntent
    data class OnSelectForm(val form: TuneForm) : ChordStudioIntent
    data class OnSelectOrnament(val ornament: TuneOrnament) : ChordStudioIntent
    data object OnClickFlip : ChordStudioIntent
    data class OnSelectBar(val bar: Int) : ChordStudioIntent

    /** 고른 마디의 뼈대 음을 화음의 [steps] 번째 위 음으로 옮긴다. */
    data class OnMoveSkeleton(val steps: Int) : ChordStudioIntent
    data object OnRemoveTune : ChordStudioIntent
    data object OnClickUndoTune : ChordStudioIntent
    data object OnClickRedoTune : ChordStudioIntent

    data object OnStop : ChordStudioIntent
}
