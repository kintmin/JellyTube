package com.kintmin.domain.app_setting.model

/** 갈래마다 하나씩 고른다. 모두 없음이면 움직일 것이 없다. */
data class ListeningModeEffects(
    val weather: ListeningModeWeather,
    val screen: ListeningModeScreenEffect,
    val camera: ListeningModeCamera,
) {
    val isStatic: Boolean
        get() = weather == ListeningModeWeather.NONE &&
            screen == ListeningModeScreenEffect.NONE &&
            camera == ListeningModeCamera.NONE
}
