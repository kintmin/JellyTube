package com.kintmin.data.engine.melody_sound

import com.kintmin.domain.melody_studio.model.MelodySound
import kotlinx.coroutines.flow.Flow

/** 멜로디에 얹을 음원을 원하는 자리부터 읽을 수 있게 연다. */
interface MelodySoundOpener {

    /** 수집하는 동안만 열려 있고 스스로 끝나지 않는다. [location] 을 읽지 못하면 던진다. */
    fun open(location: String): Flow<MelodySound>
}

/**
 * 채널을 번갈아 담은 [source] 를 스테레오로 바꿔 [out] 의 [outFrame] 번째부터 담는다.
 * 셋째 채널부터는 양쪽에 나눠 넣는다. 5.1 의 목소리가 가운데 채널에 있어 버리면 사라진다.
 */
internal fun writeStereo(source: FloatArray, channelCount: Int, frameCount: Int, out: FloatArray, outFrame: Int) {
    for (i in 0 until frameCount) {
        val at = i * channelCount
        var shared = 0f
        for (channel in 2 until channelCount) shared += source[at + channel] * 0.5f
        out[(outFrame + i) * 2] = source[at] + shared
        out[(outFrame + i) * 2 + 1] = source[if (channelCount > 1) at + 1 else at] + shared
    }
}
