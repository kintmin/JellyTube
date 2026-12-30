package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPhrase
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.mvi.ThrottledIntent
import kotlin.time.Duration

sealed interface ChordStudioIntent {
    /**
     * 만들던 곡의 [placement] 에 붙일 것을 고르기 시작한다. 붙인 화음을 다시 연 자리면 그 [link] 번째 화음부터 바꾼다. [pcmOf] 는
     * 함께 들려줄 그 곡의 음원이다.
     */
    data class OnOpenPlacement(
        val placement: ChordPlacement,
        val link: Int? = null,
        val pcmOf: (MelodyMaterial) -> MelodyPcm?,
    ) : ChordStudioIntent

    /** 붙이지 않고 만들던 곡으로 돌아간다. */
    data object OnClosePlacement : ChordStudioIntent

    data class OnClickPaste(val sample: ChordSample) : ChordStudioIntent, ThrottledIntent

    /** 들은 그대로 남기려고 이름을 정한다. */
    data class OnClickSave(val sample: ChordSample) : ChordStudioIntent
    data class OnConfirmSave(val name: String) : ChordStudioIntent

    /** 곡으로 저장하기 전에 멜로디 만들기에서 음표를 고친다. */
    data class OnClickEditNotes(val name: String) : ChordStudioIntent
    data object OnDismissSave : ChordStudioIntent

    data class OnSelectStartingPoint(val startingPoint: ChordStudioUiState.StartingPoint) : ChordStudioIntent
    data class OnChooseTheme(val theme: SongTheme) : ChordStudioIntent

    /** 고르기 전에 같은 테마의 다른 곡으로 바꿔 듣는다. */
    data class OnClickOtherSong(val theme: SongTheme) : ChordStudioIntent

    /** 바꿔 들은 곡 가운데 바로 앞의 것으로 돌아간다. */
    data class OnClickPreviousSong(val theme: SongTheme) : ChordStudioIntent
    data class OnSelectFlow(val flow: ThemeFlow) : ChordStudioIntent
    data object OnToggleSongOptions : ChordStudioIntent

    data class OnSelectFeeling(val feeling: ChordFeeling?) : ChordStudioIntent
    data class OnSelectStyle(val style: ChordStyle?) : ChordStudioIntent
    data class OnSelectInstrument(val instrument: MelodyInstrument) : ChordStudioIntent
    data class OnClickSample(val sample: ChordSample) : ChordStudioIntent
    data class OnClickShowChord(val sample: ChordSample.Plain) : ChordStudioIntent
    data object OnDismissChord : ChordStudioIntent
    data class OnChangeStage(val stage: ChordStudioUiState.Stage) : ChordStudioIntent

    data class OnStartLinking(val progression: ChordProgression) : ChordStudioIntent

    /** 만들던 것을 버리고 처음 고르는 자리에 남는다. */
    data object OnDiscardSong : ChordStudioIntent

    /** 이은 화음 가운데 [index] 번째를 고른다. null 이면 맨 뒤에 이을 화음을 고르러 간다. */
    data class OnSelectLink(val index: Int?) : ChordStudioIntent

    /** [next] 를 고르는 자리에 놓았다 치고 들려준다. */
    data class OnClickNext(val next: LinkedChord) : ChordStudioIntent
    data class OnClickLink(val next: LinkedChord) : ChordStudioIntent, ThrottledIntent

    /** 고른 화음이 있으면 바로 바꾸고, 없으면 잇기 전에 들려준다. */
    data class OnSelectDirectChord(val chord: Chord) : ChordStudioIntent

    /** 지금 고르는 화음을 앞 화음보다 높이거나 낮춘다. null 이면 앱에 맡긴다. */
    data class OnSelectDirection(val direction: SoundDirection?) : ChordStudioIntent
    data class OnSelectChoosingWay(val way: ChordStudioUiState.ChoosingWay) : ChordStudioIntent

    /** [phrase] 를 맨 뒤에 이었다 치고 들려준다. */
    data class OnClickPhrase(val phrase: ChordPhrase) : ChordStudioIntent
    data class OnLinkPhrase(val phrase: ChordPhrase) : ChordStudioIntent, ThrottledIntent
    data object OnInsertLink : ChordStudioIntent, ThrottledIntent
    data object OnRemoveLink : ChordStudioIntent, ThrottledIntent
    data class OnMoveLink(val steps: Int) : ChordStudioIntent

    /** 고른 화음만 반 칸씩 [halves] 번 늘인다. */
    data class OnLengthenLink(val halves: Int) : ChordStudioIntent

    /** 처음 고르는 자리에서는 고를 화음을, 이은 뒤에는 이은 화음을 통째로 [start] 에서 시작하게 옮긴다. */
    data class OnSelectStart(val start: PitchName) : ChordStudioIntent

    /** 고른 화음의 베이스가 근음에서 [interval] 떨어진 음을 짚게 한다. */
    data class OnSelectBass(val interval: Interval) : ChordStudioIntent

    /** 이은 화음 모두의 베이스를 한꺼번에 고친다. */
    data class OnSelectBassMotion(val motion: ChordStudioUiState.BassMotion) : ChordStudioIntent
    data object OnClickUndo : ChordStudioIntent
    data object OnClickRedo : ChordStudioIntent

    data class OnSelectTechniqueGroup(val group: ChordTechniqueGroup?) : ChordStudioIntent
    data class OnSelectTempo(val tempo: ChordTempo) : ChordStudioIntent
    data class OnSelectDynamics(val dynamics: ChordDynamics) : ChordStudioIntent
    data class OnToggleTechnique(val technique: ChordTechnique) : ChordStudioIntent
    data class OnClickShowTechnique(val technique: ChordTechnique) : ChordStudioIntent
    data object OnDismissTechnique : ChordStudioIntent
    data object OnClickUndoVariation : ChordStudioIntent
    data object OnClickRedoVariation : ChordStudioIntent

    data object OnClickMoreTunes : ChordStudioIntent
    data class OnChooseTune(val tune: Tune) : ChordStudioIntent
    data class OnSelectRhythm(val rhythm: TuneRhythm) : ChordStudioIntent
    data class OnSelectContour(val contour: TuneContour) : ChordStudioIntent
    data class OnSelectForm(val form: TuneForm) : ChordStudioIntent
    data class OnSelectOrnament(val ornament: TuneOrnament) : ChordStudioIntent
    data object OnClickFlip : ChordStudioIntent

    /** [bar] 가 null 이면 고른 마디를 풀고 멜로디를 통째로 바꾸러 돌아간다. */
    data class OnSelectBar(val bar: Int?) : ChordStudioIntent

    /** 고른 마디의 뼈대 음을 화음의 [steps] 번째 위 음으로 옮긴다. */
    data class OnMoveSkeleton(val steps: Int) : ChordStudioIntent
    data object OnRemoveTune : ChordStudioIntent
    data object OnClickUndoTune : ChordStudioIntent
    data object OnClickRedoTune : ChordStudioIntent

    data class OnSelectSongForm(val form: SongForm) : ChordStudioIntent
    data class OnSelectContrast(val flow: ThemeFlow) : ChordStudioIntent

    /** 펼친 곡을 [index] 번째 구간부터 들려준다. 울리고 있는 구간이면 멈춘다. */
    data class OnClickPart(val index: Int) : ChordStudioIntent

    data object OnClickSongPlayPause : ChordStudioIntent

    /** 펼친 곡에서 들을 자리를 끈다. */
    data class OnSeekSong(val position: Duration) : ChordStudioIntent
    data object OnFinishSeekSong : ChordStudioIntent

    data object OnStop : ChordStudioIntent
}
