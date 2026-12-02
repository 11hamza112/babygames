package com.file.transfer.document.babygames

import com.file.transfer.document.babygames.model.GameCategory
import com.file.transfer.document.babygames.model.LearningContent
import com.file.transfer.document.babygames.model.RoundGenerator
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoundGeneratorTest {

    @Test
    fun everyCategoryProducesMatchingTargetsAndItems() {
        for (category in GameCategory.entries) {
            repeat(20) { seed ->
                val round = RoundGenerator.generate(category, pairCount = 4, random = Random(seed))
                assertEquals(4, round.targets.size, "$category targets")
                assertEquals(round.ids, round.items.map { it.id }.toSet(), "$category items match targets")
                assertEquals(4, round.ids.size, "$category ids are unique")
            }
        }
    }

    @Test
    fun itemsNeverLineUpWithTheirTargets() {
        repeat(50) { seed ->
            val round = RoundGenerator.generate(GameCategory.Shapes, pairCount = 3, random = Random(seed))
            assertTrue(round.items.zip(round.targets).none { (a, b) -> a.id == b.id })
        }
    }

    @Test
    fun nextRoundAvoidsPreviousPairs() {
        val first = RoundGenerator.generate(GameCategory.Colors, pairCount = 3, random = Random(1))
        val second = RoundGenerator.generate(GameCategory.Colors, pairCount = 3, exclude = first.ids, random = Random(2))
        assertTrue(first.ids.intersect(second.ids).isEmpty())
    }

    @Test
    fun contentIdsAreUniqueWithinEachCategory() {
        for (category in GameCategory.entries) {
            val ids = (0 until LearningContent.poolSize(category)).map { LearningContent.pair(category, it).id }
            assertEquals(ids.size, ids.toSet().size, "$category has duplicate ids")
        }
    }
}
