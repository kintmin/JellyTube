package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.Training

/** [training] 은 아직 읽지 못했으면 null 이다. */
data class TrainingUiState(val training: Training? = null)
