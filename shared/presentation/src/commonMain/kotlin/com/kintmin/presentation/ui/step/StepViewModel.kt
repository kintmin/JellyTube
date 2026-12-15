package com.kintmin.presentation.ui.step

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.common.toBasicIsoString
import com.kintmin.domain.step_count.model.YearMonth
import com.kintmin.domain.step_count.rule.StepSlot
import com.kintmin.domain.step_count.usecase.GetHalfHourlyStepsUseCase
import com.kintmin.domain.step_count.usecase.GetMonthlyDailyStepsUseCase
import com.kintmin.presentation.mvi.collectIntents
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class StepViewModel constructor(
    private val getHalfHourlyStepsUseCase: GetHalfHourlyStepsUseCase,
    private val getMonthlyDailyStepsUseCase: GetMonthlyDailyStepsUseCase,
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    )
    private val _selectedSlot = MutableStateFlow<Int?>(currentHalfHourlySlot())
    private val _chartAnimationKey = MutableStateFlow(0L)

    private val halfHourlyStepsFlow = _selectedDate.flatMapLatest { date ->
        getHalfHourlyStepsUseCase(date.toBasicIsoString())
    }

    private val monthlyStepsFlow = _selectedDate.map { YearMonth.from(it) }
        .flatMapLatest { yearMonth ->
            getMonthlyDailyStepsUseCase(yearMonth)
        }

    val uiState: StateFlow<StepUiState> = combine(
        _selectedDate,
        halfHourlyStepsFlow,
        monthlyStepsFlow,
        _selectedSlot,
        _chartAnimationKey,
    ) { selectedDate, halfHourlySteps, dailyStepsByDate, selectedSlot, chartAnimationKey ->
        StepUiState(
            isLoading = false,
            selectedDate = selectedDate,
            halfHourlySteps = halfHourlySteps,
            dailyStepsByDate = dailyStepsByDate,
            selectedSlot = selectedSlot ?: currentHalfHourlySlot(),
            chartAnimationKey = chartAnimationKey,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        StepUiState(),
    )

    private val intents = Channel<StepIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: StepIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: StepIntent) {
        when (intent) {
            StepIntent.OnInit -> Unit
            is StepIntent.OnSelectHour -> {
                _selectedSlot.update { intent.hour }
            }
            is StepIntent.OnSelectDate -> {
                _selectedDate.update { intent.date }
                _chartAnimationKey.update { it + 1L }
            }
        }
    }

    private fun currentHalfHourlySlot(): Int {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        return StepSlot.indexOf(now.hour, now.minute)
    }
}

