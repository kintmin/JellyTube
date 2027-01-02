package com.kintmin.domain.ear_training.model

/** 바다 생물이 자란 길이. 아무것도 맞히지 않았으면 첫 생물의 길이다. */
data class SeaCreatureGrowth(val lengthMillimeters: Int = SeaCreature.entries.first().metAtMillimeters) {

    val creature: SeaCreature get() = SeaCreature.entries.last(::hasMet)

    /** 다음에 만날 생물. 마지막 생물까지 만났으면 null 이다. */
    val next: SeaCreature? get() = SeaCreature.entries.getOrNull(creature.ordinal + 1)

    /** 다음 생물까지, 마지막 생물이면 다 자랄 때까지 온 비율. */
    val progress: Float
        get() {
            val from = creature.metAtMillimeters
            val to = next?.metAtMillimeters ?: FULL_GROWN_MILLIMETERS
            return (lengthMillimeters - from) / (to - from).toFloat()
        }

    fun hasMet(creature: SeaCreature): Boolean = lengthMillimeters >= creature.metAtMillimeters

    /** [previous] 에서 여기까지 자라며 새로 만난 생물. 한 번에 여럿을 지나기도 한다. */
    fun creaturesMetSince(previous: SeaCreatureGrowth): List<SeaCreature> =
        SeaCreature.entries.filter { hasMet(it) && !previous.hasMet(it) }

    fun grownBy(millimeters: Int): SeaCreatureGrowth =
        copy(lengthMillimeters = (lengthMillimeters + millimeters).coerceAtMost(FULL_GROWN_MILLIMETERS))

    companion object {
        /** 가장 큰 대왕고래의 몸길이. */
        const val FULL_GROWN_MILLIMETERS = 30_000
    }
}
