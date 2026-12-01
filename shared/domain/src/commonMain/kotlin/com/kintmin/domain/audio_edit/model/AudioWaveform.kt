package com.kintmin.domain.audio_edit.model

/**
 * 파형 표시용 진폭. 원본을 [peaks] 크기만큼 고르게 나눈 구간별 최대 진폭이다.
 *
 * 긴 음원은 끝까지 읽는 데 오래 걸려 채워지는 대로 여러 번 흘러온다. 아직 읽지 않은 칸은
 * [NOT_READ] 이고, 소리가 없어서 0인 칸과 구분된다 — 나눠 읽으면 여러 자리가 동시에 차므로
 * "앞에서부터 몇 칸" 이라는 수 하나로는 어디가 찼는지 가릴 수 없다.
 * [loadedBucketCount]는 그중 채운 칸 수이고 진행 정도를 보일 때 쓴다.
 *
 * 값은 16비트 기준 절대 진폭(0~[FULL_SCALE_PEAK])이다. 그릴 때 [FULL_SCALE_PEAK]를 최대 높이로 고정해,
 * 곡마다나 읽는 도중에 파형 높이가 달라지지 않게 한다(일반 오디오 편집기의 0 dBFS 기준과 같다).
 */
data class AudioWaveform(
    val peaks: List<Int>,
    val loadedBucketCount: Int,
) {

    val isComplete: Boolean get() = loadedBucketCount >= peaks.size

    companion object {

        /** 디지털 최대 음량(0 dBFS)에 해당하는 진폭. */
        const val FULL_SCALE_PEAK = 32_767

        /** 아직 읽지 않은 칸. 진폭은 0 이상이라 음수가 그 자리를 대신한다. */
        const val NOT_READ = -1

        val EMPTY = AudioWaveform(peaks = emptyList(), loadedBucketCount = 0)
    }
}
