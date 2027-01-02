package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.NotedPair
import com.kintmin.domain.ear_training.model.WrongAnswerNote
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.usecase.FetchWrongAnswerNoteFlowUseCase
import com.kintmin.presentation.ui.ear_training.common.VirtualMelodyPlayer
import com.kintmin.presentation.ui.ear_training.training.choiceSounds
import com.kintmin.presentation.ui.ear_training.training.choiceTexts
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WrongAnswerNoteViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val melodyPlayer = VirtualMelodyPlayer(dispatcher.scheduler)
    private val pairs = listOf(EarLesson.INTERVAL_THIRD, EarLesson.CHORD_TRIAD).map { lesson ->
        val choices = checkNotNull(lesson.questions.choiceNames).take(2)
        ConfusedPair(lesson, choices, missCounts = mapOf(choices.first() to 1), solvedDayCount = 0, lastMissedAtMillis = 0)
    }
    private val viewModel by lazy {
        val note = WrongAnswerNote(pairs.map { NotedPair(it, recentAnswers = emptyList(), isSolvedToday = false) }, solvedPairCount = 0)
        val fetchNoteFlow = mockk<FetchWrongAnswerNoteFlowUseCase> { every { this@mockk.invoke() } returns flowOf(note) }
        WrongAnswerNoteViewModel(melodyPlayer, mockk(relaxed = true), fetchNoteFlow)
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `어느 과에서든 보기마다 글과 소리가 하나씩 있다`() = EarLesson.entries.forEach { lesson ->
        val names = lesson.questions.choiceNames ?: return@forEach
        assertEquals("$lesson 글", names.size, lesson.questions.choiceTexts.distinct().size)
        assertEquals("$lesson 소리", names.size, lesson.questions.choiceSounds().distinct().size)
    }

    @Test
    fun `두 소리를 번갈아 눌러도 같은 높이에서 울린다`() = runTest(dispatcher) {
        val heard = listOf(0, 1, 0, 1).map { choice ->
            viewModel.sendIntent(WrongAnswerNoteIntent.OnClickSound(pairs.first(), choice))
            melodyPlayer.playing
        }

        assertEquals(2, heard.distinct().size)
        assertEquals(heard.take(2), heard.drop(2))
    }

    @Test
    fun `누른 짝의 소리만 울리는 동안 울리는 것으로 보인다`() = runTest(dispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val playing = { viewModel.uiState.value.let { it.playingPair to it.playingChoice } }

        viewModel.sendIntent(WrongAnswerNoteIntent.OnClickSound(pairs.first(), 1))
        assertEquals(pairs.first() to 1, playing())
        viewModel.sendIntent(WrongAnswerNoteIntent.OnClickSound(pairs.last(), 1))
        assertEquals(pairs.last() to 1, playing())

        viewModel.sendIntent(WrongAnswerNoteIntent.OnClickSound(pairs.last(), 1))
        assertNull(melodyPlayer.playing)
        viewModel.sendIntent(WrongAnswerNoteIntent.OnClickSound(pairs.first(), 0))
        advanceUntilIdle()
        assertEquals("다 울렸다", null to null, playing())
    }
}
