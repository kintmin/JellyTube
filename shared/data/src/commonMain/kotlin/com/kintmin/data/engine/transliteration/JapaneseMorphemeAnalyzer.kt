package com.kintmin.data.engine.transliteration

internal class Morpheme(
    val surface: String,
    /** 가타카나. 사전에 없는 말은 표기 그대로다. */
    val reading: String,
    /** 조동사·접속조사처럼 앞 말에 붙여 읽는 것. */
    val attachesToPrevious: Boolean,
)

/**
 * MeCab 과 같은 방식으로 단어 비용과 연결 비용의 합이 가장 작은 경로를 고른다.
 * 사전 포맷은 `scripts/build-ipadic-dictionary.py` 가 정한다.
 */
internal class JapaneseMorphemeAnalyzer(private val dictionary: MappedBytes) {

    private class Category(val invoke: Boolean, val group: Boolean, val length: Int, val unknownIds: IntArray, val unknownCosts: IntArray)

    private val categories: List<Category>
    private val rangeStarts: IntArray
    private val rangeEnds: IntArray
    private val rangeCategories: ByteArray
    private val matrixCols: Int
    private val maxSurfaceLength: Int
    private val surfaceCount: Int

    // 아래는 큰 구역이라 배열로 읽지 않고 파일 안의 시작 위치만 둔다.
    private val matrix: Int
    private val surfaceChars: Int
    private val surfaceOffsets: Int
    private val entryStarts: Int
    private val ids: Int
    private val costs: Int
    private val flags: Int
    private val readingOffsets: Int
    private val readingChars: Int

    init {
        val r = LittleEndianReader(dictionary)
        check(CharArray(MAGIC.length) { r.u8().toChar() }.concatToString() == MAGIC) { "Not a dictionary" }
        check(r.u32() == VERSION) { "Unsupported dictionary version" }

        categories = List(r.u16()) {
            val invoke = r.u8() == 1
            val group = r.u8() == 1
            val length = r.u8()
            val count = r.u16()
            val unknownIds = IntArray(count)
            val unknownCosts = IntArray(count)
            repeat(count) { i ->
                unknownIds[i] = r.u16()
                unknownCosts[i] = r.i16()
            }
            Category(invoke, group, length, unknownIds, unknownCosts)
        }
        val rangeCount = r.u32()
        rangeStarts = IntArray(rangeCount)
        rangeEnds = IntArray(rangeCount)
        rangeCategories = ByteArray(rangeCount)
        repeat(rangeCount) { i ->
            rangeStarts[i] = r.u32()
            rangeEnds[i] = r.u32()
            rangeCategories[i] = r.u8().toByte()
        }

        val matrixRows = r.u16()
        matrixCols = r.u16()
        matrix = r.skip(matrixRows * matrixCols * Short.SIZE_BYTES)

        surfaceCount = r.u32()
        maxSurfaceLength = r.u8()
        surfaceChars = r.skip(r.u32() * Char.SIZE_BYTES)
        surfaceOffsets = r.skip((surfaceCount + 1) * Int.SIZE_BYTES)
        entryStarts = r.skip((surfaceCount + 1) * Int.SIZE_BYTES)
        val entryCount = r.u32()
        ids = r.skip(entryCount * Short.SIZE_BYTES)
        costs = r.skip(entryCount * Short.SIZE_BYTES)
        flags = r.skip(entryCount)
        readingOffsets = r.skip((entryCount + 1) * Int.SIZE_BYTES)
        readingChars = r.skip(r.u32() * Char.SIZE_BYTES)
    }

    private fun matrix(index: Int): Int = dictionary.i16(matrix + index * Short.SIZE_BYTES).toInt()
    private fun surfaceChar(index: Int): Char = dictionary.i16(surfaceChars + index * Char.SIZE_BYTES).toInt().toChar()
    private fun surfaceOffset(index: Int): Int = dictionary.i32(surfaceOffsets + index * Int.SIZE_BYTES)
    private fun entryStart(index: Int): Int = dictionary.i32(entryStarts + index * Int.SIZE_BYTES)
    private fun id(entry: Int): Int = dictionary.i16(ids + entry * Short.SIZE_BYTES).toInt() and 0xFFFF
    private fun cost(entry: Int): Int = dictionary.i16(costs + entry * Short.SIZE_BYTES).toInt()
    private fun flag(entry: Int): Int = dictionary.u8(flags + entry)
    private fun readingOffset(entry: Int): Int = dictionary.i32(readingOffsets + entry * Int.SIZE_BYTES)

    private fun reading(entry: Int): String {
        val start = readingOffset(entry)
        return CharArray(readingOffset(entry + 1) - start) {
            dictionary.i16(readingChars + (start + it) * Char.SIZE_BYTES).toInt().toChar()
        }.concatToString()
    }

    private class Node(
        val start: Int,
        val end: Int,
        val wordId: Int,
        val wordCost: Int,
        /** 사전 항목 번호. 미등록어는 -1. */
        val entry: Int,
        val attachesToPrevious: Boolean,
    ) {
        var totalCost = Int.MAX_VALUE
        var previous: Node? = null
    }

    fun analyze(text: String): List<Morpheme> {
        if (text.isEmpty()) return emptyList()
        val endingAt = Array(text.length + 1) { mutableListOf<Node>() }
        endingAt[0] += Node(0, 0, BOS_EOS_ID, 0, -1, false).apply { totalCost = 0 }

        for (start in text.indices) {
            if (endingAt[start].isEmpty()) continue
            val starting = mutableListOf<Node>()
            addDictionaryNodes(text, start, starting)
            addUnknownNodes(text, start, dictionaryFound = starting.isNotEmpty(), starting)
            for (node in starting) {
                connect(endingAt[start], node)
                endingAt[node.end] += node
            }
        }

        val eos = Node(text.length, text.length, BOS_EOS_ID, 0, -1, false)
        connect(endingAt[text.length], eos)

        val path = generateSequence(eos.previous) { it.previous }.takeWhile { it.end > 0 }.toList().asReversed()
        return path.map { node ->
            val surface = text.substring(node.start, node.end)
            Morpheme(
                surface = surface,
                reading = if (node.entry < 0) surface else reading(node.entry),
                attachesToPrevious = node.attachesToPrevious,
            )
        }
    }

    private fun connect(previousNodes: List<Node>, node: Node) {
        for (previous in previousNodes) {
            val cost = previous.totalCost + matrix(previous.wordId * matrixCols + node.wordId) + node.wordCost
            if (cost < node.totalCost) {
                node.totalCost = cost
                node.previous = previous
            }
        }
    }

    private fun addDictionaryNodes(text: String, start: Int, into: MutableList<Node>) {
        for (length in 1..minOf(maxSurfaceLength, text.length - start)) {
            val surface = findSurface(text, start, length)
            if (surface < 0) continue
            for (entry in entryStart(surface) until entryStart(surface + 1)) {
                into += Node(
                    start = start,
                    end = start + length,
                    wordId = id(entry),
                    wordCost = cost(entry),
                    entry = entry,
                    attachesToPrevious = (flag(entry) and FLAG_ATTACH) != 0,
                )
            }
        }
    }

    /** MeCab 의 미등록어 처리. 같은 범주의 문자는 한 덩어리로 묶고, `length` 까지의 짧은 조각도 후보로 둔다. */
    private fun addUnknownNodes(text: String, start: Int, dictionaryFound: Boolean, into: MutableList<Node>) {
        val categoryIndex = categoryOf(text[start])
        val category = categories[categoryIndex]
        if (dictionaryFound && !category.invoke) return

        var runEnd = start + 1
        while (runEnd < text.length && runEnd - start < MAX_GROUPING_SIZE && categoryOf(text[runEnd]) == categoryIndex) runEnd++
        val runLength = runEnd - start

        val lengths = buildSet {
            if (category.group) add(runLength)
            for (length in 1..minOf(category.length, runLength)) add(length)
            if (isEmpty()) add(1)
        }
        for (length in lengths) {
            for (i in category.unknownIds.indices) {
                into += Node(start, start + length, category.unknownIds[i], category.unknownCosts[i], -1, false)
            }
        }
    }

    /** 뒤에 정의된 범위가 앞의 것을 덮는다. 어디에도 없으면 DEFAULT(0번)다. */
    private fun categoryOf(char: Char): Int {
        val code = char.code
        for (i in rangeStarts.indices.reversed()) {
            if (code in rangeStarts[i]..rangeEnds[i]) return rangeCategories[i].toInt()
        }
        return 0
    }

    private fun findSurface(text: String, start: Int, length: Int): Int {
        var low = 0
        var high = surfaceCount - 1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val compared = compareSurface(mid, text, start, length)
            when {
                compared < 0 -> low = mid + 1
                compared > 0 -> high = mid - 1
                else -> return mid
            }
        }
        return -1
    }

    private fun compareSurface(index: Int, text: String, start: Int, length: Int): Int {
        val offset = surfaceOffset(index)
        val surfaceLength = surfaceOffset(index + 1) - offset
        for (i in 0 until minOf(surfaceLength, length)) {
            val compared = surfaceChar(offset + i).compareTo(text[start + i])
            if (compared != 0) return compared
        }
        return surfaceLength - length
    }

    private companion object {
        const val MAGIC = "JTIPADIC"
        const val VERSION = 1
        const val FLAG_ATTACH = 1
        const val BOS_EOS_ID = 0

        // MeCab 의 `max-grouping-size` 기본값.
        const val MAX_GROUPING_SIZE = 24
    }
}

private class LittleEndianReader(private val data: MappedBytes) {
    private var position = 0

    fun u8(): Int = data.u8(position++)
    fun u16(): Int = u8() or (u8() shl 8)
    fun i16(): Int = u16().toShort().toInt()
    fun u32(): Int = u16() or (u16() shl 16)

    /** 건너뛴 구역의 시작 위치를 돌려준다. */
    fun skip(count: Int): Int = position.also { position += count }
}
