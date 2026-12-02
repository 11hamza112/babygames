package com.file.transfer.document.babygames.model

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

enum class GameCategory(
    val title: String,
    val emoji: String,
    val instruction: String,
    val voicePrompt: String,
    val startColor: Color,
    val endColor: Color,
) {
    Colors(
        title = "Colors",
        emoji = "🎨",
        instruction = "Drag each paint into the bucket with the same color",
        voicePrompt = "Match the colors!",
        startColor = Color(0xFFFF6B6B),
        endColor = Color(0xFFFF9F1C),
    ),
    Counting(
        title = "Counting",
        emoji = "🔢",
        instruction = "Count the pictures, then drag the right number",
        voicePrompt = "Let's count!",
        startColor = Color(0xFF3D8BFF),
        endColor = Color(0xFF4ECDC4),
    ),
    Alphabets(
        title = "ABC",
        emoji = "🔤",
        instruction = "Drag each letter to the picture that starts with it",
        voicePrompt = "Find the first letter!",
        startColor = Color(0xFF9B5DE5),
        endColor = Color(0xFFFF70A6),
    ),
    Animals(
        title = "Animals",
        emoji = "🐘",
        instruction = "Drag each animal to its shadow",
        voicePrompt = "Find the animal shadows!",
        startColor = Color(0xFF6BCB77),
        endColor = Color(0xFF4ECDC4),
    ),
    Shapes(
        title = "Shapes",
        emoji = "🔷",
        instruction = "Drag each shape into the outline that fits",
        voicePrompt = "Match the shapes!",
        startColor = Color(0xFFFFB800),
        endColor = Color(0xFFFF9F1C),
    ),
    Fruits(
        title = "Fruits",
        emoji = "🍓",
        instruction = "Drag each fruit and veggie to its shadow",
        voicePrompt = "Find the fruit shadows!",
        startColor = Color(0xFFFF70A6),
        endColor = Color(0xFFFF6B6B),
    ),
    Vehicles(
        title = "Vehicles",
        emoji = "🚗",
        instruction = "Drag each vehicle to its shadow",
        voicePrompt = "Vroom! Find the vehicle shadows!",
        startColor = Color(0xFF3D8BFF),
        endColor = Color(0xFF9B5DE5),
    ),
    FeedMe(
        title = "Feed Me",
        emoji = "🐰",
        instruction = "Drag each hungry animal to the food it loves",
        voicePrompt = "The animals are hungry! Feed them!",
        startColor = Color(0xFFFF9F1C),
        endColor = Color(0xFF6BCB77),
    ),
}

enum class ShapeType(val title: String) {
    Circle("Circle"),
    Square("Square"),
    Triangle("Triangle"),
    Star("Star"),
    Heart("Heart"),
    Rectangle("Rectangle"),
    Oval("Oval"),
    Diamond("Diamond"),
    Pentagon("Pentagon"),
    Hexagon("Hexagon"),
}

/** Everything that can be drawn on a draggable item or a drop target. */
sealed interface Visual {
    data class Emoji(val emoji: String, val silhouette: Boolean = false, val label: String? = null) : Visual
    data class Glyph(val text: String, val color: Color) : Visual
    data class PaintBlob(val color: Color) : Visual
    data class PaintBucket(val color: Color, val name: String, val filled: Boolean) : Visual
    data class ShapeVisual(val shape: ShapeType, val color: Color, val outline: Boolean, val label: String? = null) : Visual
    data class CountGroup(val count: Int, val emoji: String, val showNumber: Boolean) : Visual
    data class Picture(val emoji: String, val word: String, val revealed: Boolean) : Visual
}

/**
 * One matching pair: [item] is dragged onto [target]; once matched the target shows [revealed].
 * [speech] is read aloud when the item is picked up or matched.
 */
data class MatchPair(
    val id: String,
    val speech: String,
    val item: Visual,
    val target: Visual,
    val revealed: Visual,
    /** Words substituted into a templated [speech] such as "%1 loves %2!". */
    val parts: List<String> = emptyList(),
)

/** A single round: the same pairs in two independent orders. */
data class Round(val targets: List<MatchPair>, val items: List<MatchPair>) {
    val ids: Set<String> get() = targets.mapTo(mutableSetOf()) { it.id }
}

private data class NamedColor(val name: String, val color: Color)
private data class Word(val letter: Char, val word: String, val emoji: String)
private data class Thing(val name: String, val emoji: String)

object LearningContent {
    private val colors = listOf(
        NamedColor("Red", Color(0xFFFF3B3B)),
        NamedColor("Orange", Color(0xFFFF9500)),
        NamedColor("Yellow", Color(0xFFFFD60A)),
        NamedColor("Green", Color(0xFF34C759)),
        NamedColor("Blue", Color(0xFF1E7BFF)),
        NamedColor("Purple", Color(0xFF9B5DE5)),
        NamedColor("Pink", Color(0xFFFF6FB5)),
        NamedColor("Brown", Color(0xFF8B5A2B)),
        NamedColor("Black", Color(0xFF2B2B2B)),
        NamedColor("White", Color(0xFFFFFFFF)),
    )

    private val numberWords = listOf(
        "Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
    )

    private val countingEmojis = listOf("🍎", "⭐", "🐟", "🎈", "🍓", "🐞", "🌼", "🚗", "🍪", "🦆", "🐥", "⚽")

    private val words = listOf(
        Word('A', "Apple", "🍎"),
        Word('B', "Ball", "⚽"),
        Word('C', "Cat", "🐱"),
        Word('D', "Dog", "🐶"),
        Word('E', "Elephant", "🐘"),
        Word('F', "Fish", "🐟"),
        Word('G', "Grapes", "🍇"),
        Word('H', "House", "🏠"),
        Word('I', "Ice cream", "🍦"),
        Word('J', "Jeans", "👖"),
        Word('K', "Key", "🔑"),
        Word('L', "Lion", "🦁"),
        Word('M', "Moon", "🌙"),
        Word('N', "Nose", "👃"),
        Word('O', "Orange", "🍊"),
        Word('P', "Panda", "🐼"),
        Word('Q', "Queen", "👸"),
        Word('R', "Rabbit", "🐰"),
        Word('S', "Sun", "☀️"),
        Word('T', "Tree", "🌳"),
        Word('U', "Umbrella", "☂️"),
        Word('V', "Violin", "🎻"),
        Word('W', "Watermelon", "🍉"),
        Word('X', "Xmas tree", "🎄"),
        Word('Y', "Yacht", "⛵"),
        Word('Z', "Zebra", "🦓"),
    )

    // Full-body emoji only, so every shadow has a distinctive outline.
    private val animals = listOf(
        Thing("Elephant", "🐘"),
        Thing("Giraffe", "🦒"),
        Thing("Turtle", "🐢"),
        Thing("Rabbit", "🐇"),
        Thing("Horse", "🐎"),
        Thing("Cow", "🐄"),
        Thing("Pig", "🐖"),
        Thing("Sheep", "🐑"),
        Thing("Monkey", "🐒"),
        Thing("Rooster", "🐓"),
        Thing("Penguin", "🐧"),
        Thing("Duck", "🦆"),
        Thing("Crocodile", "🐊"),
        Thing("Camel", "🐫"),
        Thing("Snake", "🐍"),
        Thing("Dolphin", "🐬"),
        Thing("Butterfly", "🦋"),
        Thing("Snail", "🐌"),
        Thing("Crab", "🦀"),
    )

    private val fruits = listOf(
        Thing("Apple", "🍎"),
        Thing("Banana", "🍌"),
        Thing("Grapes", "🍇"),
        Thing("Watermelon", "🍉"),
        Thing("Strawberry", "🍓"),
        Thing("Pineapple", "🍍"),
        Thing("Cherries", "🍒"),
        Thing("Pear", "🍐"),
        Thing("Orange", "🍊"),
        Thing("Carrot", "🥕"),
        Thing("Avocado", "🥑"),
        Thing("Lemon", "🍋"),
        Thing("Corn", "🌽"),
        Thing("Eggplant", "🍆"),
        Thing("Broccoli", "🥦"),
    )

    private val vehicles = listOf(
        Thing("Car", "🚗"),
        Thing("Bus", "🚌"),
        Thing("Fire truck", "🚒"),
        Thing("Ambulance", "🚑"),
        Thing("Police car", "🚓"),
        Thing("Tractor", "🚜"),
        Thing("Bicycle", "🚲"),
        Thing("Motorbike", "🏍️"),
        Thing("Airplane", "✈️"),
        Thing("Helicopter", "🚁"),
        Thing("Rocket", "🚀"),
        Thing("Sailboat", "⛵"),
        Thing("Train", "🚂"),
        Thing("Truck", "🚚"),
        Thing("Scooter", "🛴"),
    )

    private data class Meal(val animal: String, val animalEmoji: String, val food: String, val foodEmoji: String)

    private val meals = listOf(
        Meal("Rabbit", "🐰", "Carrot", "🥕"),
        Meal("Monkey", "🐵", "Banana", "🍌"),
        Meal("Panda", "🐼", "Bamboo", "🎋"),
        Meal("Dog", "🐶", "Bone", "🦴"),
        Meal("Cat", "🐱", "Fish", "🐟"),
        Meal("Mouse", "🐭", "Cheese", "🧀"),
        Meal("Bee", "🐝", "Flower", "🌻"),
        Meal("Bear", "🐻", "Honey", "🍯"),
        Meal("Squirrel", "🐿️", "Nuts", "🌰"),
        Meal("Cow", "🐮", "Grass", "🌾"),
        Meal("Koala", "🐨", "Leaves", "🌿"),
        Meal("Chick", "🐥", "Corn", "🌽"),
    )

    private val glyphColors = listOf(
        Color(0xFFFF5A5F), Color(0xFFFF9500), Color(0xFF2EB872), Color(0xFF1E7BFF),
        Color(0xFF9B5DE5), Color(0xFFFF4FA0), Color(0xFF00B3B3),
    )

    private val shapeColors = listOf(
        Color(0xFFFF5A5F), Color(0xFFFF9500), Color(0xFFFFC300), Color(0xFF2EB872),
        Color(0xFF1E7BFF), Color(0xFF9B5DE5), Color(0xFFFF4FA0), Color(0xFF00B3B3),
    )

    private val shadowColor = Color(0xFF3D3A5C)

    fun poolSize(category: GameCategory): Int = when (category) {
        GameCategory.Colors -> colors.size
        GameCategory.Counting -> 10
        GameCategory.Alphabets -> words.size
        GameCategory.Animals -> animals.size
        GameCategory.Shapes -> ShapeType.entries.size
        GameCategory.Fruits -> fruits.size
        GameCategory.Vehicles -> vehicles.size
        GameCategory.FeedMe -> meals.size
    }

    fun pair(category: GameCategory, index: Int, random: Random = Random.Default): MatchPair = when (category) {
        GameCategory.Colors -> colors[index].let { c ->
            MatchPair(
                id = "color-${c.name}",
                speech = c.name,
                item = Visual.PaintBlob(c.color),
                target = Visual.PaintBucket(c.color, c.name, filled = false),
                revealed = Visual.PaintBucket(c.color, c.name, filled = true),
            )
        }

        GameCategory.Counting -> (index + 1).let { n ->
            val emoji = countingEmojis.random(random)
            MatchPair(
                id = "count-$n",
                speech = numberWords[n],
                item = Visual.Glyph("$n", glyphColors[n % glyphColors.size]),
                target = Visual.CountGroup(n, emoji, showNumber = false),
                revealed = Visual.CountGroup(n, emoji, showNumber = true),
            )
        }

        GameCategory.Alphabets -> words[index].let { w ->
            MatchPair(
                id = "abc-${w.letter}",
                speech = "${w.letter} is for ${w.word}",
                item = Visual.Glyph(w.letter.toString(), glyphColors[index % glyphColors.size]),
                target = Visual.Picture(w.emoji, w.word, revealed = false),
                revealed = Visual.Picture(w.emoji, w.word, revealed = true),
            )
        }

        GameCategory.Animals -> shadowPair("animal", animals[index])
        GameCategory.Fruits -> shadowPair("fruit", fruits[index])
        GameCategory.Vehicles -> shadowPair("vehicle", vehicles[index])

        GameCategory.FeedMe -> meals[index].let { m ->
            MatchPair(
                id = "meal-${m.animal}",
                speech = "%1 loves %2!",
                parts = listOf(m.animal, m.food),
                item = Visual.Emoji(m.animalEmoji),
                target = Visual.Emoji(m.foodEmoji),
                revealed = Visual.Emoji(m.animalEmoji, label = m.food),
            )
        }

        GameCategory.Shapes -> ShapeType.entries[index].let { s ->
            val color = shapeColors[index % shapeColors.size]
            MatchPair(
                id = "shape-${s.name}",
                speech = s.title,
                item = Visual.ShapeVisual(s, color, outline = false),
                target = Visual.ShapeVisual(s, shadowColor, outline = true),
                revealed = Visual.ShapeVisual(s, color, outline = false, label = s.title),
            )
        }
    }

    private fun shadowPair(prefix: String, thing: Thing) = MatchPair(
        id = "$prefix-${thing.name}",
        speech = thing.name,
        item = Visual.Emoji(thing.emoji),
        target = Visual.Emoji(thing.emoji, silhouette = true),
        revealed = Visual.Emoji(thing.emoji, label = thing.name),
    )
}

object RoundGenerator {
    /**
     * Builds a round of [pairCount] pairs. Pairs from [exclude] (usually the previous round)
     * are avoided when the pool is large enough, and items never line up with their targets.
     */
    fun generate(
        category: GameCategory,
        pairCount: Int,
        exclude: Set<String> = emptySet(),
        random: Random = Random.Default,
    ): Round {
        val all = (0 until LearningContent.poolSize(category)).map { LearningContent.pair(category, it, random) }
        val count = pairCount.coerceIn(1, all.size)
        val fresh = all.filter { it.id !in exclude }
        val source = if (fresh.size >= count) fresh else all
        return arrange(source.shuffled(random).take(count), random)
    }

    /** Shuffles [chosen] into targets and items so no item lines up with its own target. */
    fun arrange(chosen: List<MatchPair>, random: Random = Random.Default): Round {
        val targets = chosen.shuffled(random)
        var items = chosen.shuffled(random)
        var attempts = 0
        while (chosen.size > 1 && items.zip(targets).any { (a, b) -> a.id == b.id } && attempts < 30) {
            items = chosen.shuffled(random)
            attempts++
        }
        return Round(targets = targets, items = items)
    }
}
