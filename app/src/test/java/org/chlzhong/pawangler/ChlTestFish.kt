package org.chlzhong.pawangler

/** A [Fish] for tests: only the fields a test cares about need to be given. */
internal fun testFish(
    id: String = "fish",
    name: String = id,
    pinyin: String = id,
    initial: Char = 'A',
    fight: Int = 1,
    gear: String? = null,
    locations: List<String> = emptyList(),
    times: List<String> = emptyList(),
    weather: List<String> = emptyList(),
    seasons: List<String> = emptyList(),
    rodKinds: Set<String> = emptySet(),
    usableRods: List<Rod> = emptyList(),
    prices: List<Int> = listOf(1, 2, 3, 4, 5),
) = Fish(
    id = id, name = name, pinyin = pinyin, initial = initial, description = "",
    gear = gear, fight = fight,
    locations = locations, times = times, weather = weather, seasons = seasons,
    prices = prices, rarityNames = null, rodKinds = rodKinds, usableRods = usableRods,
)

/** Every quality of [fishId] collected. */
internal fun allQualities(fishId: String): Set<String> = (0 until QUALITY_COUNT).map { key(fishId, it) }.toSet()
