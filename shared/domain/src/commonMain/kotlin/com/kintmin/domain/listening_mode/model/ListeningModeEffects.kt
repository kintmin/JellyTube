package com.kintmin.domain.listening_mode.model

/** 갈래마다 하나씩 고른다. */
data class ListeningModeEffects(
    val weather: ListeningModeWeather,
    val screen: ListeningModeScreenEffect,
    val camera: ListeningModeCamera,
)
