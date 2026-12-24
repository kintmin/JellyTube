package com.kintmin.presentation.ui.chord_studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.rule.hasMelody
import com.kintmin.domain.chord_studio.rule.movingSkeleton
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.place
import com.kintmin.domain.chord_studio.rule.progressionOf
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.domain.chord_studio.rule.redrawTune
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.rule.MelodyProjectName
import com.kintmin.domain.melody_studio.usecase.CreateMelodyProjectUseCase
import com.kintmin.domain.melody_studio.usecase.FetchUnfinishedMelodyProjectsFlowUseCase
import com.kintmin.musictheory.Chord
import com.kintmin.presentation.mvi.EditHistory
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

class ChordStudioViewModel(
    private val melodyPlayer: MelodyPlayer,
    private val playbackController: PlaybackController,
    private val fetchUnfinishedMelodyProjectsFlowUseCase: FetchUnfinishedMelodyProjectsFlowUseCase,
    private val createMelodyProjectUseCase: CreateMelodyProjectUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChordStudioUiState())
    val uiState: StateFlow<ChordStudioUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<ChordStudioEvent>(Channel.BUFFERED)
    val eventFlow: Flow<ChordStudioEvent> = eventChannel.receiveAsFlow()

    /** 만들던 곡에 든 음원의 소리. */
    private var pcmOf: (MelodyMaterial) -> MelodyPcm? = { null }

    /** 리듬이나 소리를 바꾸면 다시 들려줄 것. */
    private var heardSample: ChordSample? = null

    /** 마지막에 들려줄 때 쓴 우연. 붙일 때 새로 뽑으면 들은 것과 다른 음이 붙는다. */
    private val heardSeeds = mutableMapOf<ChordSample, Int>()
    private var soundingFollower: Job? = null
    private val history = EditHistory<Step>()
    private val tuneHistory = EditHistory<TuneStep>()

    /** 예제로 변주까지 갈아 끼울 때마다 새것이 된다. */
    private var variationOwner = Any()

    private val intents = Channel<ChordStudioIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: ChordStudioIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ChordStudioIntent) {
        when (intent) {
            is ChordStudioIntent.OnOpenPlacement -> {
                pcmOf = intent.pcmOf
                stop()
                if (intent.placement != _uiState.value.placement) moveTo(intent.placement)
            }

            is ChordStudioIntent.OnClickPaste -> paste(intent.sample)
            is ChordStudioIntent.OnClickSend -> askName(intent.sample)
            is ChordStudioIntent.OnConfirmSend -> send(intent.name)
            ChordStudioIntent.OnDismissSend -> _uiState.update { it.copy(sending = null) }

            is ChordStudioIntent.OnSelectFeeling -> {
                changeSamples { it.copy(feeling = intent.feeling) }
                if (_uiState.value.stage == Stage.CHOOSING_TUNE) showTunes(TUNE_COUNT)
            }

            is ChordStudioIntent.OnSelectStyle -> changeSamples { it.copy(style = intent.style) }
            is ChordStudioIntent.OnSelectPattern -> {
                // 변주에는 치는 방식이 들어 있어, 다시 들려줘도 고른 리듬이 들리지 않는다.
                if (heardSample is ChordSample.Varied) heardSample = null
                changeSound { it.copy(pattern = intent.pattern) }
            }

            is ChordStudioIntent.OnSelectInstrument -> changeSound { it.copy(instrument = intent.instrument) }

            is ChordStudioIntent.OnClickSample ->
                if (_uiState.value.sounding?.sample == intent.sample) stop() else play(intent.sample)

            is ChordStudioIntent.OnClickShowChord -> {
                if (_uiState.value.sounding?.sample != intent.sample) stop()
                _uiState.update { it.copy(openedSample = intent.sample) }
            }

            ChordStudioIntent.OnDismissChord -> {
                stop()
                _uiState.update { it.copy(openedSample = null) }
            }

            is ChordStudioIntent.OnChangeStage -> changeStage(intent.stage)

            is ChordStudioIntent.OnStartLinking -> startLinking(intent.progression)
            is ChordStudioIntent.OnClickLink -> _uiState.value.soFar?.let { startLinking(it + intent.next) }
            is ChordStudioIntent.OnSelectStart ->
                _uiState.value.progression?.let { changeProgression(it.startingOn(intent.start)) }

            ChordStudioIntent.OnClickUndo -> currentStep()?.let(history::undo)?.let(::restore)
            ChordStudioIntent.OnClickRedo -> currentStep()?.let(history::redo)?.let(::restore)

            is ChordStudioIntent.OnStartVarying -> {
                if (_uiState.value.varied != intent.sample) {
                    currentStep()?.let(history::record)
                    variationOwner = Any()
                }
                showProgression(intent.sample.progression)
                changeTune(intent.sample.tune)
                _uiState.update { it.copy(stage = Stage.VARYING, chosenVariation = intent.sample.variation) }
            }

            is ChordStudioIntent.OnSelectTechniqueGroup -> changeSamples { it.copy(techniqueGroup = intent.group) }
            is ChordStudioIntent.OnSelectTempo -> changeVariation { it.copy(tempo = intent.tempo) }

            is ChordStudioIntent.OnToggleTechnique ->
                changeVariation { if (intent.technique in it.techniques) it - intent.technique else it + intent.technique }

            is ChordStudioIntent.OnClickShowTechnique -> {
                if (_uiState.value.sounding?.sample != _uiState.value.varied) stop()
                _uiState.update { it.copy(openedTechnique = intent.technique) }
            }

            ChordStudioIntent.OnDismissTechnique -> _uiState.update { it.copy(openedTechnique = null) }

            ChordStudioIntent.OnClickMoreTunes -> showTunes(_uiState.value.tunes.size + TUNE_COUNT)
            is ChordStudioIntent.OnChooseTune -> {
                changeTune(intent.tune)
                _uiState.update { it.copy(stage = Stage.EDITING_TUNE, selectedBar = 0) }
                playVaried()
            }

            is ChordStudioIntent.OnSelectRhythm -> reshapeTune { it.unbared().copy(rhythm = intent.rhythm) }
            is ChordStudioIntent.OnSelectForm -> reshapeTune { it.unbared().copy(form = intent.form) }
            ChordStudioIntent.OnClickFlip -> reshapeTune { it.unbared().copy(isFlipped = !it.isFlipped) }
            is ChordStudioIntent.OnSelectOrnament -> reshapeTune { it.copy(ornament = intent.ornament) }
            is ChordStudioIntent.OnSelectContour ->
                // 같은 굴곡을 다시 누른 것이면 옮겨 둔 뼈대 음을 지킨다.
                reshapeTune { if (it.contour == intent.contour) it else redraw(it.copy(contour = intent.contour)) }

            is ChordStudioIntent.OnSelectBar -> {
                _uiState.update { it.copy(selectedBar = intent.bar) }
                playSelectedBar()
            }

            is ChordStudioIntent.OnMoveSkeleton -> moveSkeleton(intent.steps)
            ChordStudioIntent.OnRemoveTune -> {
                changeTune(null)
                changeSamples { it.copy(stage = Stage.CHOOSING_TUNE) }
            }

            ChordStudioIntent.OnClickUndoTune -> tuneHistory.undo(TuneStep(_uiState.value.tune))?.let(::restoreTune)
            ChordStudioIntent.OnClickRedoTune -> tuneHistory.redo(TuneStep(_uiState.value.tune))?.let(::restoreTune)
            ChordStudioIntent.OnStop -> stop()
        }
    }

    private fun paste(sample: ChordSample) {
        val placement = _uiState.value.placement ?: return
        stop()
        _uiState.update { it.copy(openedSample = null) }
        val chords = perform(sample)
        val hasTune = (sample as? ChordSample.Varied)?.tune != null
        // 붙이는 쪽에서 거절하면 이 화면이 이미 닫힌 뒤라, 고르던 화음을 둔 채 여기서 알린다.
        if (placement.place(chords).performance.score.layers.size > MelodyScore.MAX_LAYER_COUNT) {
            val way = if (hasTune) "멜로디를 빼거나" else "화음을 줄이거나"
            val message = "레이어는 ${MelodyScore.MAX_LAYER_COUNT}개까지입니다. $way 레이어를 지워 주세요."
            eventChannel.trySend(ChordStudioEvent.ShowToast(message))
            return
        }
        // 다음 자리에서 열면 방금 붙인 것에 이어질 화음부터 보이고, 멜로디도 방금 붙인 것에 이어 새로 고른다.
        if (hasTune) changeTune(null)
        _uiState.update { it.copy(stage = Stage.CHOOSING) }
        eventChannel.trySend(ChordStudioEvent.Paste(chords))
    }

    private fun askName(sample: ChordSample) {
        stop()
        viewModelScope.launch {
            val existingNames = fetchUnfinishedMelodyProjectsFlowUseCase().first().map { it.name }
            _uiState.update { it.copy(sending = ChordStudioUiState.Sending(sample, MelodyProjectName.suggest(existingNames))) }
        }
    }

    private fun send(name: String) {
        val sample = _uiState.value.sending?.sample ?: return
        _uiState.update { it.copy(sending = null) }
        val score = perform(sample).score
        viewModelScope.launch {
            createMelodyProjectUseCase(name, score)
                .onSuccess { eventChannel.send(ChordStudioEvent.NavigateToMelodyEdit(it)) }
                .onFailure {
                    eventChannel.send(
                        ChordStudioEvent.ShowToast("프로젝트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                    )
                }
        }
    }

    /** 이은 화음은 버리지 않고 새 자리의 앞 화음에 다시 잇는다. */
    private fun moveTo(placement: ChordPlacement) {
        heardSample = null
        _uiState.update {
            it.copy(
                placement = placement,
                instrument = placement.instrument ?: it.instrument,
                progression = it.progression?.after(placement.preceding),
                // 멜로디가 있는 자리에는 새로 얹지 않는다.
                stage = if (placement.hasMelody) minOf(it.stage, Stage.VARYING) else it.stage,
            )
        }
        if (_uiState.value.stage >= Stage.CHOOSING_TUNE) startTuning()
    }

    private fun ChordProgression.after(preceding: List<Chord>): ChordProgression =
        if (preceding == this.preceding) this else progressionOf(chords, preceding)

    private fun startLinking(progression: ChordProgression) {
        changeProgression(progression)
        _uiState.update { it.copy(stage = Stage.LINKING, openedSample = null) }
    }

    private fun changeProgression(changed: ChordProgression) {
        val current = currentStep()
        if (current != null && changed != current.progression) history.record(current)
        showProgression(changed)
    }

    private fun currentStep(): Step? =
        _uiState.value.run { progression?.let { Step(it, chosenVariation, tune, variationOwner) } }

    /** 이은 것만 되돌릴 때는 지금 변주와 멜로디를 남기고, 예제로 시작한 것을 넘나들 때만 그것도 그때 것으로 바꾼다. */
    private fun restore(step: Step) {
        if (step.variationOwner !== variationOwner) {
            variationOwner = step.variationOwner
            changeTune(step.tune)
            _uiState.update { it.copy(chosenVariation = step.chosenVariation) }
        }
        // 다른 자리에서 이은 것일 수 있다.
        showProgression(step.progression.after(_uiState.value.placement?.preceding.orEmpty()))
    }

    private fun showProgression(progression: ChordProgression) {
        val heard = when (val sample = _uiState.value.sounding?.sample) {
            is ChordSample.Linked -> sample.progression
            is ChordSample.Varied -> sample.progression
            else -> null
        }
        // 들어 보던 추천을 이으면 울리던 것이 그대로 이은 화음이라 끊지 않는다.
        if (heard != progression) stop()
        _uiState.update { it.copy(progression = progression, canUndo = history.canUndo, canRedo = history.canRedo) }
    }

    private fun changeVariation(change: (ChordVariation) -> ChordVariation) {
        _uiState.update { it.copy(chosenVariation = change(it.variation), openedTechnique = null) }
        playVaried()
    }

    /** 바꾼 것이 귀로만 드러나므로 바로 들려준다. 들어 보던 것을 골랐으면 그대로 두어 끊지 않는다. */
    private fun playVaried() {
        val varied = _uiState.value.varied
        if (varied != null && varied != _uiState.value.sounding?.sample) play(varied)
    }

    private fun changeStage(stage: Stage) {
        val isStartingTuning = _uiState.value.stage < Stage.CHOOSING_TUNE && stage >= Stage.CHOOSING_TUNE
        changeSamples { it.copy(stage = stage) }
        if (isStartingTuning) startTuning()
    }

    /** 화음이나 붙일 자리가 그새 바뀌었으면 마디 수도, 권할 멜로디도 달라진다. */
    private fun startTuning() {
        _uiState.update { it.copy(selectedBar = 0) }
        showTunes(TUNE_COUNT)
    }

    private fun showTunes(count: Int) {
        val state = _uiState.value
        val sample = state.varied ?: return
        // 하나 더 받아 봐야 더 볼 것이 남았는지 안다.
        val tunes = recommendTunes(sample, state.placement, state.tuneFeeling, count + 1)
        _uiState.update { it.copy(tunes = tunes.take(count), hasMoreTunes = tunes.size > count) }
    }

    private fun changeTune(changed: Tune?) {
        val current = _uiState.value.tune
        if (changed != current) tuneHistory.record(TuneStep(current))
        showTune(changed)
    }

    private fun showTune(tune: Tune?) =
        _uiState.update { it.copy(tune = tune, canUndoTune = tuneHistory.canUndo, canRedoTune = tuneHistory.canRedo) }

    private fun restoreTune(step: TuneStep) {
        showTune(step.tune)
        changeSamples { it.copy(stage = if (step.tune == null) Stage.CHOOSING_TUNE else Stage.EDITING_TUNE) }
    }

    private fun reshapeTune(change: (Tune) -> Tune) {
        changeTune(change(_uiState.value.tune ?: return))
        playVaried()
    }

    /** 뼈대만 부르는 동안에는 리듬이나 짜임을 바꿔도 들리지 않으므로 사이의 음을 되살린다. */
    private fun Tune.unbared(): Tune = if (ornament == TuneOrnament.SKELETON_ONLY) copy(ornament = TuneOrnament.NORMAL) else this

    private fun redraw(tune: Tune): Tune {
        val state = _uiState.value
        return redrawTune(state.varied ?: return tune, state.placement, tune)
    }

    private fun moveSkeleton(steps: Int) {
        val state = _uiState.value
        val sung = state.sung ?: return
        changeTune(state.varied?.movingSkeleton(sung, state.selectedBar, steps) ?: return)
        playSelectedBar()
    }

    /** 옮긴 음이 다음 마디로 이어지는 데까지 들어야 어울리는지 안다. */
    private fun playSelectedBar() {
        val state = _uiState.value
        val lastBar = state.sung?.skeleton?.lastIndex ?: return
        play(state.varied ?: return, bars = state.selectedBar..minOf(state.selectedBar + 1, lastBar))
    }

    private fun changeSamples(change: (ChordStudioUiState) -> ChordStudioUiState) {
        stop()
        heardSample = null
        _uiState.update(change)
    }

    /** 바꾼 것이 귀로만 드러나므로 바로 들려준다. */
    private fun changeSound(change: (ChordStudioUiState) -> ChordStudioUiState) {
        _uiState.update(change)
        val sample = heardSample ?: _uiState.value.firstSample
        if (sample != null) play(sample)
    }

    /** [bars] 는 얹은 멜로디의 몇째 마디만 들려줄지다. */
    private fun play(sample: ChordSample, bars: IntRange? = null) {
        stop()
        if (playbackController.isPlaying) playbackController.pause()
        // 이은 화음의 뒤쪽만 들려줄 때도 처음부터 친 것의 그 자리부터 튼다. 곡에 붙인 뒤와 같은 멜로디가 함께 울려야 한다.
        val from = (sample as? ChordSample.Linked)?.from ?: 0
        val whole = if (sample is ChordSample.Linked) sample.copy(from = 0) else sample
        heardSeeds[whole] = Random.nextInt()
        val chords = perform(whole)
        val placement = _uiState.value.placement
        val placed = placement?.place(chords)
        val performance = placed?.performance ?: chords
        val score = performance.score
        val offset = performance.cues.first().startTick - chords.cues.first().startTick
        val skeleton = (sample as? ChordSample.Varied)?.let { singTune(it, placement) }?.skeleton.orEmpty()
        // 만들던 곡의 앞 화음에 이은 것은 그 화음이 울리는 앞 마디부터 듣는다.
        val hasLeadIn = sample is ChordSample.Linked && from == 0 && sample.progression.preceding.isNotEmpty()
        val startTick = bars?.let { offset + skeleton[it.first].startTick }
            ?: (performance.cues[from].startTick - if (hasLeadIn) score.ticksPerBar else 0)
        val endTick = bars?.let { offset + skeleton[it.last].endTick } ?: placed?.endTick
        val startAtMs = score.msOf(startTick)
        val endAtMs = endTick?.let(score::msOf) ?: Long.MAX_VALUE
        // 멈추는 때가 조금 늦어도 다음 마디의 음이 새어 나오지 않게 미리 뺀다.
        melodyPlayer.play(endTick?.let { score.withoutNotesFrom(it) } ?: score, startAtMs, pcmOf)
        heardSample = sample
        soundingFollower = viewModelScope.launch {
            var positionMs = startAtMs
            while (melodyPlayer.isPlaying && positionMs < endAtMs) {
                val sounding = ChordStudioUiState.Sounding(
                    sample = sample,
                    index = performance.chordIndexAt(positionMs)?.let { it - from },
                    // 마디가 시작하는 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 마디로 읽힌다.
                    bar = skeleton.indexOfLast { offset + it.startTick <= score.tickAt(positionMs + 1) }.takeIf { it >= 0 },
                )
                // 상태를 새로 만들 때마다 추천을 다시 계산하므로 울리는 화음이 바뀔 때만 만든다.
                if (_uiState.value.sounding != sounding) _uiState.update { it.copy(sounding = sounding) }
                delay(minOf(POSITION_POLLING_INTERVAL, (endAtMs - positionMs).milliseconds))
                positionMs = melodyPlayer.currentPositionMs ?: positionMs
            }
            melodyPlayer.pause()
            _uiState.update { it.copy(sounding = null) }
        }
    }

    private fun perform(sample: ChordSample): ChordPerformance {
        val state = _uiState.value
        val random = Random(heardSeeds.getOrPut(sample) { Random.nextInt() })
        return performChords(sample, state.pattern, state.instrument, random, state.placement)
    }

    private fun MelodyScore.withoutNotesFrom(tick: Int) = copy(
        layers = layers.map { layer ->
            if (layer is MelodyNoteLayer) layer.copy(notes = layer.notes.filter { it.startTick < tick }) else layer
        },
    )

    private fun stop() {
        soundingFollower?.cancel()
        melodyPlayer.pause()
        _uiState.update { it.copy(sounding = null) }
    }

    override fun onCleared() {
        melodyPlayer.release()
        super.onCleared()
    }

    private class Step(
        val progression: ChordProgression,
        val chosenVariation: ChordVariation?,
        val tune: Tune?,
        val variationOwner: Any,
    )

    /** 아직 얹지 않은 것도 되돌릴 자리다. */
    private class TuneStep(val tune: Tune?)

    private companion object {
        /** 한 번에 권하는 멜로디 수. */
        const val TUNE_COUNT = 6
        val POSITION_POLLING_INTERVAL = 100.milliseconds
    }
}
