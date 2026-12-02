package com.file.transfer.document.babygames.model

import kotlin.random.Random

/** Every game has the same number of levels; level N unlocks when level N-1 is finished. */
const val LEVEL_COUNT = 8

object LevelPlan {
    /** Each drag-and-drop level is made of this many boards. */
    const val ROUNDS_PER_LEVEL = 2

    /** Boards grow from 2 pairs (level 1) to 4 pairs (levels 6–8), capped by screen size. */
    fun pairsFor(level: Int, maxPairs: Int): Int = (2 + level / 3).coerceAtMost(maxPairs)

    /** Memory pairs per level. */
    fun memoryPairs(level: Int): Int = listOf(3, 4, 4, 5, 6, 6, 8, 8)[(level - 1).coerceIn(0, LEVEL_COUNT - 1)]

    /**
     * A fixed, repeatable order through a pool of [size] items. Counting and ABC go in natural
     * order (1, 2, 3… / A, B, C…); everything else uses a per-game shuffle so neighbouring
     * levels always show different things.
     */
    fun order(size: Int, natural: Boolean, seed: Int): List<Int> =
        if (natural) (0 until size).toList() else (0 until size).shuffled(Random(seed))

    /** Items used by levels before [level], so each level continues where the last one stopped. */
    fun offset(level: Int, perLevel: (Int) -> Int): Int = (1 until level).sumOf(perLevel)
}

/** Builds the boards for one level of a drag-and-drop game. */
fun RoundGenerator.forLevel(
    category: GameCategory,
    level: Int,
    maxPairs: Int,
    random: Random = Random.Default,
): List<Round> {
    val pool = LearningContent.poolSize(category)
    val natural = category == GameCategory.Counting || category == GameCategory.Alphabets
    val order = LevelPlan.order(pool, natural, seed = 1009 * (category.ordinal + 1))
    val pairs = LevelPlan.pairsFor(level, maxPairs).coerceAtMost(pool)
    var cursor = LevelPlan.offset(level) { LevelPlan.ROUNDS_PER_LEVEL * LevelPlan.pairsFor(it, maxPairs) }
    return List(LevelPlan.ROUNDS_PER_LEVEL) {
        val chosen = List(pairs) { i -> LearningContent.pair(category, order[(cursor + i) % pool], random) }
        cursor += pairs
        arrange(chosen, random)
    }
}
