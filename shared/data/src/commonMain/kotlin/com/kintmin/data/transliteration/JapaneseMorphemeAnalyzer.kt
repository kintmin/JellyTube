package com.kintmin.data.transliteration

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
internal class JapaneseMorphemeAnalyzer(dictionary: ByteArray) {

    private class Category(val invoke: Boolean, val group: Boolean, val length: Int, val unknownIds: IntArray, val unknownCosts: IntArray)

    private val categories: List<Category>
    private val rangeStarts: IntArray
    private val rangeEnds: IntArray
    private val rangeCategories: ByteArray
    private val matrixCols: Int
    private val matrix: ShortArray
    private val maxSurfaceLength: Int
    private val surfaceChars: CharArray
    private val surfaceOffsets: IntArray
    private val entryStarts: IntArray
    private val ids: ShortArray
    private val costs: ShortArray
    private val flags: ByteArray
    private val readingOffsets: IntArray
    private val readingChars: CharArray

    init {
        val r = LittleEndianReader(dictionary)
        check(r.bytes(MAGIC.length).decodeToString() == MAGIC) { "Not a dictionary" }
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
        matrix = r.shorts(matrixRows * matrixCols)

        val surfaceCount = r.u32()
        maxSurfaceLength = r.u8()
        surfaceChars = r.chars(r.u32())
        surfaceOffsets = r.ints(surfaceCount + 1)
        entryStarts = r.ints(surfaceCount + 1)
        val entryCount = r.u32()
        ids = r.shorts(entryCount)
        costs = r.shorts(entryCount)
        flags = r.bytes(entryCount)
        readingOffsets = r.ints(entryCount + 1)
        readingChars = r.chars(r.u32())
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
                reading = if (node.entry < 0) surface else readingChars.concatToString(readingOffsets[node.entry], readingOffsets[node.entry + 1]),
                attachesToPrevious = node.attachesToPrevious,
            )
        }
    }

    private fun connect(previousNodes: List<Node>, node: Node) {
        for (previous in previousNodes) {
            val cost = previous.totalCost + matrix[previous.wordId * matrixCols + node.wordId] + node.wordCost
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
            for (entry in entryStarts[surface] until entryStarts[surface + 1]) {
                into += Node(
                    start = start,
                    end = start + length,
                    wordId = ids[entry].toInt() and 0xFFFF,
                    wordCost = costs[entry].toInt(),
                    entry = entry,
                    attachesToPrevious = (flags[entry].toInt() and FLAG_ATTACH) != 0,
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
        var high = surfaceOffsets.size - 2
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
        val offset = surfaceOffsets[index]
        val surfaceLength = surfaceOffsets[index + 1] - offset
        for (i in 0 until minOf(surfaceLength, length)) {
            val compared = surfaceChars[offset + i].compareTo(text[start + i])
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

private class LittleEndianReader(private val data: ByteArray) {
    private var position = 0

    fun u8(): Int = data[position++].toInt() and 0xFF
    fun u16(): Int = u8() or (u8() shl 8)
    fun i16(): Int = u16().toShort().toInt()
    fun u32(): Int = u16() or (u16() shl 16)

    fun bytes(count: Int): ByteArray = data.copyOfRange(position, position + count).also { position += count }
    fun shorts(count: Int): ShortArray = ShortArray(count) { i16().toShort() }
    fun ints(count: Int): IntArray = IntArray(count) { u32() }
    fun chars(count: Int): CharArray = CharArray(count) { u16().toChar() }
}
