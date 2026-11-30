package com.kintmin.domain

import com.kintmin.domain.audio_edit.model.AudioEditPart
import com.kintmin.domain.audio_edit.model.AudioEditClip
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.model.AudioEditTimeline.Edge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEditTimelineTest {

    private companion object {

        const val ORIGIN_DURATION_MS = 300_000L
    }

    private val initial = AudioEditTimeline.initial(ORIGIN_DURATION_MS)

    /** 옮기지 않은 조각은 타임라인 위치가 원본 시각과 같다. */
    private fun clip(startMs: Long, endMs: Long, positionMs: Long = startMs) =
        AudioEditClip(sourceStartMs = startMs, sourceEndMs = endMs, positionMs = positionMs)

    private fun audio(startMs: Long, endMs: Long) = AudioEditPart.Audio(startMs, endMs)

    private fun silence(durationMs: Long) = AudioEditPart.Silence(durationMs)

    @Test
    fun `처음에는 원본 전체가 조각 하나이고 끝 표시는 원본 끝이다`() {
        assertEquals(listOf(clip(0, ORIGIN_DURATION_MS)), initial.clips)
        assertEquals(ORIGIN_DURATION_MS, initial.endMs)
        assertFalse(initial.isDirty)
        assertEquals(listOf(audio(0, ORIGIN_DURATION_MS)), initial.toParts())
    }

    @Test
    fun `기준선에서 자르면 조각이 둘로 나뉜다`() {
        val result = initial.split(100_000)

        assertEquals(listOf(clip(0, 100_000), clip(100_000, ORIGIN_DURATION_MS)), result.clips)
        assertTrue(result.isDirty)
        // 나누기만 해서는 소리가 그대로 이어진다
        assertEquals(listOf(audio(0, 100_000), audio(100_000, ORIGIN_DURATION_MS)), result.toParts())
    }

    @Test
    fun `조각 끝에 너무 가까우면 자를 수 없다`() {
        assertFalse(initial.canSplit(50))
        assertFalse(initial.canSplit(ORIGIN_DURATION_MS - 50))
        assertEquals(initial, initial.split(50))
    }

    @Test
    fun `빈칸에서는 자를 수 없다`() {
        val timeline = initial.split(100_000).delete(0)

        assertFalse(timeline.canSplit(50_000))
    }

    @Test
    fun `조각을 지우면 그 자리는 무음으로 남는다`() {
        val result = initial.split(100_000).split(200_000).delete(1)

        assertEquals(
            listOf(audio(0, 100_000), silence(100_000), audio(200_000, ORIGIN_DURATION_MS)),
            result.toParts(),
        )
    }

    @Test
    fun `앞 조각을 지우면 결과 앞에 무음이 들어간다`() {
        val result = initial.split(10_000).delete(0)

        assertEquals(listOf(silence(10_000), audio(10_000, ORIGIN_DURATION_MS)), result.toParts())
    }

    @Test
    fun `빈칸 쪽으로 경계를 끌면 원본 소리가 되살아난다`() {
        val timeline = initial.split(100_000).split(200_000).delete(1)

        val result = timeline.resizeEdge(index = 0, edge = Edge.End, toMs = 150_000)

        assertEquals(clip(0, 150_000), result.clips[0])
    }

    @Test
    fun `경계를 안쪽으로 끌면 조각이 줄어든다`() {
        val result = initial.resizeEdge(index = 0, edge = Edge.Start, toMs = 20_000)

        assertEquals(listOf(clip(20_000, ORIGIN_DURATION_MS)), result.clips)
        assertEquals(listOf(silence(20_000), audio(20_000, ORIGIN_DURATION_MS)), result.toParts())
    }

    @Test
    fun `경계는 이웃 조각을 넘어 겹칠 수 없다`() {
        val timeline = initial.split(100_000).split(200_000).delete(1)

        val result = timeline.resizeEdge(index = 0, edge = Edge.End, toMs = 250_000)

        assertEquals(clip(0, 200_000), result.clips[0])
    }

    @Test
    fun `경계는 0초 이전이나 원본 끝 이후로 갈 수 없다`() {
        val shrunk = initial
            .resizeEdge(index = 0, edge = Edge.Start, toMs = 10_000)
            .resizeEdge(index = 0, edge = Edge.End, toMs = 290_000)

        val result = shrunk
            .resizeEdge(index = 0, edge = Edge.Start, toMs = -5_000)
            .resizeEdge(index = 0, edge = Edge.End, toMs = 400_000)

        assertEquals(listOf(clip(0, ORIGIN_DURATION_MS)), result.clips)
    }

    @Test
    fun `경계를 끌어도 최소 길이보다 짧아지지 않는다`() {
        val result = initial.resizeEdge(index = 0, edge = Edge.Start, toMs = ORIGIN_DURATION_MS)

        assertEquals(
            clip(ORIGIN_DURATION_MS - AudioEditTimeline.MIN_CLIP_MS, ORIGIN_DURATION_MS),
            result.clips[0],
        )
    }

    @Test
    fun `끝 표시를 늘리면 뒤에 무음이 붙는다`() {
        val result = initial.withEnd(320_000)

        assertEquals(listOf(audio(0, ORIGIN_DURATION_MS), silence(20_000)), result.toParts())
    }

    @Test
    fun `끝 표시를 앞당기면 그 뒤 소리가 잘린다`() {
        val result = initial.split(200_000).withEnd(150_000)

        assertEquals(listOf(audio(0, 150_000)), result.toParts())
    }

    @Test
    fun `끝 표시는 상한과 하한을 넘지 않는다`() {
        assertEquals(initial.maxEndMs, initial.withEnd(Long.MAX_VALUE).endMs)
        assertEquals(AudioEditTimeline.MIN_CLIP_MS, initial.withEnd(0).endMs)
    }

    @Test
    fun `끝 표시에 걸려 너무 짧아진 조각은 무음으로 바뀐다`() {
        val result = initial.split(100_000).withEnd(100_050)

        assertEquals(listOf(audio(0, 100_000), silence(50)), result.toParts())
    }

    @Test
    fun `조각을 모두 지우면 소리가 없다`() {
        val result = initial.delete(0)

        assertFalse(result.hasAudio)
        assertEquals(listOf(silence(ORIGIN_DURATION_MS)), result.toParts())
    }

    @Test
    fun `위치로 조각을 찾고 빈칸이면 null이다`() {
        val timeline = initial.split(100_000).split(200_000).delete(1)

        assertEquals(0, timeline.clipIndexAt(50_000))
        assertNull(timeline.clipIndexAt(150_000))
        assertEquals(1, timeline.clipIndexAt(250_000))
        assertNull(timeline.clipIndexAt(ORIGIN_DURATION_MS))
    }

    @Test
    fun `조각을 빈칸 안에서 옮기면 원본 구간은 그대로고 위치만 바뀐다`() {
        val timeline = initial.split(100_000).split(200_000).delete(1)

        val result = timeline.move(index = 0, toPositionMs = 50_000)

        assertEquals(clip(0, 100_000, positionMs = 50_000), result.clips[0])
        assertEquals(
            listOf(silence(50_000), audio(0, 100_000), silence(50_000), audio(200_000, ORIGIN_DURATION_MS)),
            result.toParts(),
        )
    }

    @Test
    fun `조각은 이웃 조각과 겹치도록 옮길 수 없다`() {
        val timeline = initial.split(100_000).split(200_000).delete(1)

        assertEquals(clip(0, 100_000, positionMs = 100_000), timeline.move(0, 150_000).clips[0])
        assertEquals(clip(0, 100_000, positionMs = 0), timeline.move(0, -10_000).clips[0])
    }

    @Test
    fun `조각을 끝 표시 너머로 옮기면 끝 표시가 따라 늘어나 앞에 무음이 생긴다`() {
        val result = initial.move(index = 0, toPositionMs = 10_000)

        assertEquals(310_000, result.endMs)
        assertEquals(listOf(silence(10_000), audio(0, ORIGIN_DURATION_MS)), result.toParts())
    }

    @Test
    fun `조각을 앞으로 옮겨도 끝 표시는 줄어들지 않는다`() {
        val result = initial.move(index = 0, toPositionMs = 10_000).move(index = 0, toPositionMs = 0)

        assertEquals(310_000, result.endMs)
        assertEquals(listOf(audio(0, ORIGIN_DURATION_MS), silence(10_000)), result.toParts())
    }

    @Test
    fun `경계를 끝 표시 너머로 늘리면 끝 표시가 따라 늘어난다`() {
        // 끝 표시를 200초로 당겨 뒤를 잘라낸 상태에서, 조각 끝도 150초로 줄였다가 다시 늘린다
        val timeline = initial.withEnd(200_000).resizeEdge(index = 0, edge = Edge.End, toMs = 150_000)

        val result = timeline.resizeEdge(index = 0, edge = Edge.End, toMs = 250_000)

        assertEquals(250_000, result.endMs)
    }

    @Test
    fun `옮긴 조각의 경계를 끌면 원본 범위 안에서만 되살아난다`() {
        // 원본 100~200초 조각을 타임라인 150초로 옮긴 상태
        val timeline = initial.split(100_000).split(200_000).delete(2).delete(0)
            .move(index = 0, toPositionMs = 150_000)

        val extended = timeline.resizeEdge(index = 0, edge = Edge.Start, toMs = 0)

        // 원본 0초까지만 되살아나므로 타임라인 50초에서 멈춘다
        assertEquals(clip(0, 200_000, positionMs = 50_000), extended.clips[0])
    }

    @Test
    fun `옮긴 조각에서 자르면 원본 시각 기준으로 나뉜다`() {
        val timeline = initial.split(100_000).split(200_000).delete(2).delete(0)
            .move(index = 0, toPositionMs = 150_000)

        val result = timeline.split(170_000)

        assertEquals(
            listOf(clip(100_000, 120_000, positionMs = 150_000), clip(120_000, 200_000, positionMs = 170_000)),
            result.clips,
        )
    }

    @Test
    fun `끝 표시로 잘라 둔 조각은 앞 경계를 건드려도 잘린 길이가 유지된다`() {
        val timeline = initial.withEnd(150_000)

        val result = timeline.resizeEdge(index = 0, edge = Edge.Start, toMs = 20_000)

        assertEquals(150_000, result.endMs)
    }

    @Test
    fun `끝 표시로 잘라 둔 조각을 뒤로 옮기면 옮긴 만큼만 끝 표시가 따라간다`() {
        val timeline = initial.withEnd(150_000).resizeEdge(index = 0, edge = Edge.Start, toMs = 20_000)

        val result = timeline.move(index = 0, toPositionMs = 30_000)

        assertEquals(160_000, result.endMs)
    }

    /** 원본 0~100초 조각과, 원본 200~300초 조각을 100초로 옮겨 맞붙인 상태. 원본에서 이어지지 않는다. */
    private val touchingNonContiguous = initial.split(100_000).split(200_000).delete(1)
        .move(index = 1, toPositionMs = 100_000)

    @Test
    fun `자른 자리에서 병합하면 원래 한 조각으로 돌아간다`() {
        val result = initial.split(100_000).merge(100_000)

        assertEquals(initial, result)
    }

    @Test
    fun `처음과 끝, 빈칸과 맞닿은 경계에서는 병합할 수 없다`() {
        val split = initial.split(100_000)
        assertFalse(split.canMerge(0))
        assertFalse(split.canMerge(ORIGIN_DURATION_MS))

        val withGap = initial.split(100_000).split(200_000).delete(1)
        assertFalse(withGap.canMerge(100_000))
        assertFalse(withGap.canMerge(200_000))
    }

    @Test
    fun `원본이 이어지지 않은 두 조각을 병합하면 한 묶음이 되고 소리는 그대로 이어진다`() {
        val result = touchingNonContiguous.merge(100_000)

        assertTrue(result.clips[1].isLinkedToPrevious)
        assertEquals(listOf(0..1), result.groupRanges)
        assertFalse(result.canMerge(100_000))
        assertEquals(
            listOf(audio(0, 100_000), audio(200_000, ORIGIN_DURATION_MS), silence(100_000)),
            result.toParts(),
        )
    }

    @Test
    fun `묶음은 같이 움직인다`() {
        val merged = touchingNonContiguous.merge(100_000)

        val result = merged.move(index = 1, toPositionMs = 150_000)

        assertEquals(50_000, result.clips[0].positionMs)
        assertEquals(150_000, result.clips[1].positionMs)
    }

    @Test
    fun `묶음 안쪽 경계는 끌 수 없고 바깥 경계만 끌 수 있다`() {
        val merged = touchingNonContiguous.merge(100_000)

        assertEquals(merged, merged.resizeEdge(index = 0, edge = Edge.End, toMs = 50_000))
        assertEquals(merged, merged.resizeEdge(index = 1, edge = Edge.Start, toMs = 150_000))
        assertEquals(
            clip(20_000, 100_000),
            merged.resizeEdge(index = 0, edge = Edge.Start, toMs = 20_000).clips[0],
        )
    }

    @Test
    fun `묶음 안에서 자르면 그 자리에서 묶음이 둘로 나뉜다`() {
        val merged = touchingNonContiguous.merge(100_000)

        val result = merged.split(150_000)

        assertEquals(listOf(0..1, 2..2), result.groupRanges)
        assertEquals(
            AudioEditClip(sourceStartMs = 250_000, sourceEndMs = ORIGIN_DURATION_MS, positionMs = 150_000),
            result.clips[2],
        )
    }

    @Test
    fun `묶음은 통째로 지워진다`() {
        val merged = touchingNonContiguous.merge(100_000)

        assertTrue(merged.delete(1).clips.isEmpty())
    }

    @Test
    fun `묶음을 끝 표시 너머로 옮기면 넘긴 만큼 끝 표시가 따라 늘어난다`() {
        val merged = touchingNonContiguous.merge(100_000)

        val result = merged.move(index = 0, toPositionMs = 150_000)

        assertEquals(350_000, result.endMs)
    }

    @Test
    fun `원본이 이어진 조각끼리 병합하면 이음매가 남지 않는다`() {
        val result = initial.split(100_000).merge(100_000)

        assertTrue(result.seamPositionsMs.isEmpty())
    }

    @Test
    fun `원본이 이어지지 않은 조각을 병합하면 그 자리가 이음매로 남는다`() {
        val merged = touchingNonContiguous.merge(100_000)

        assertEquals(listOf(100_000L), merged.seamPositionsMs)
    }

    @Test
    fun `이음매에서 자르면 병합이 풀려 원래 두 조각으로 돌아간다`() {
        val merged = touchingNonContiguous.merge(100_000)

        assertTrue(merged.canSplit(100_000))
        val result = merged.split(100_000)

        assertEquals(touchingNonContiguous, result)
        assertTrue(result.canMerge(100_000))
    }

    @Test
    fun `원본 길이가 같으면 배치가 그대로다`() {
        val edited = initial.split(100_000).delete(0)

        assertEquals(edited, edited.clampTo(ORIGIN_DURATION_MS))
    }

    @Test
    fun `원본이 길어지면 배치는 그대로고 원본 길이만 바뀐다`() {
        val result = initial.clampTo(ORIGIN_DURATION_MS + 1_000)

        assertEquals(listOf(clip(0, ORIGIN_DURATION_MS)), result.clips)
        assertEquals(ORIGIN_DURATION_MS, result.endMs)
        assertEquals(ORIGIN_DURATION_MS + 1_000, result.originDurationMs)
    }

    @Test
    fun `원본이 짧아지면 끝을 넘은 조각은 자르고 밖으로 나간 조각은 버린다`() {
        val result = initial.split(100_000).clampTo(50_000)

        assertEquals(listOf(clip(0, 50_000)), result.clips)
        // 끝 표시 상한도 새 원본 길이에서 나온다
        assertEquals(150_000, result.endMs)
    }

    @Test
    fun `앞 조각이 짧아져 떨어지면 병합이 풀린다`() {
        val merged = AudioEditTimeline(
            originDurationMs = ORIGIN_DURATION_MS,
            clips = listOf(
                clip(200_000, ORIGIN_DURATION_MS, positionMs = 0),
                AudioEditClip(sourceStartMs = 0, sourceEndMs = 50_000, positionMs = 100_000, isLinkedToPrevious = true),
            ),
            endMs = ORIGIN_DURATION_MS,
        )

        val result = merged.clampTo(250_000)

        assertEquals(
            listOf(
                AudioEditClip(sourceStartMs = 200_000, sourceEndMs = 250_000, positionMs = 0),
                AudioEditClip(sourceStartMs = 0, sourceEndMs = 50_000, positionMs = 100_000),
            ),
            result.clips,
        )
        assertTrue(result.seamPositionsMs.isEmpty())
    }
}
