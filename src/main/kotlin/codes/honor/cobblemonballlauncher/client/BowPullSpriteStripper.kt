package codes.honor.cobblemonballlauncher.client

object BowPullSpriteStripper {
    const val SPRITE_SIZE = 16
    private const val TOTAL_PIXELS = SPRITE_SIZE * SPRITE_SIZE

    private val arrowCoordsByStage: Array<List<Pair<Int, Int>>> =
        arrayOf(
            listOf(
                1 to 0, 1 to 1, 2 to 1, 2 to 2, 3 to 2, 3 to 3, 4 to 3, 4 to 4, 5 to 4,
                5 to 5, 6 to 5, 6 to 6, 7 to 6, 7 to 7, 8 to 7, 8 to 8, 9 to 8, 9 to 9, 10 to 9,
            ),
            listOf(
                2 to 1, 2 to 2, 3 to 2, 3 to 3, 4 to 3, 4 to 4, 5 to 4,
                5 to 5, 6 to 5, 6 to 6, 7 to 6, 7 to 7, 8 to 7, 8 to 8, 9 to 8, 9 to 9, 10 to 9,
                10 to 10, 11 to 10,
            ),
            listOf(
                3 to 2, 3 to 3, 4 to 3, 4 to 4, 5 to 4,
                5 to 5, 6 to 5, 6 to 6, 7 to 6, 7 to 7, 8 to 7, 8 to 8, 9 to 8, 9 to 9, 10 to 9,
                10 to 10, 11 to 10, 11 to 11, 12 to 11,
            ),
        )

    private val gripRestoreCoords: List<Pair<Int, Int>> =
        listOf(5 to 4, 5 to 5, 6 to 5, 6 to 6)

    private val stringBridgeCoordsByStage: Array<List<Pair<Int, Int>>> =
        arrayOf(
            emptyList(),
            listOf(12 to 10),
            listOf(12 to 11),
        )

    private val stringSampleCoordByStage: Array<Pair<Int, Int>> =
        arrayOf(
            13 to 6,
            12 to 9,
            13 to 10,
        )

    fun stripArrowFromVanillaBowPull(bowIdleRgba: IntArray, bowPullRgba: IntArray, stage: Int): IntArray {
        require(stage in 0..2) { "Bow pull stage out of range: $stage" }
        require(bowIdleRgba.size == TOTAL_PIXELS && bowPullRgba.size == TOTAL_PIXELS) {
            "Expected 16x16 RGBA pixel arrays"
        }

        val result = bowPullRgba.copyOf()
        val sampleCoord = stringSampleCoordByStage[stage]
        val stringColor = bowPullRgba[pixelIndex(sampleCoord.first, sampleCoord.second)]

        for ((x, y) in arrowCoordsByStage[stage]) {
            result[pixelIndex(x, y)] = 0
        }
        for ((x, y) in gripRestoreCoords) {
            val idx = pixelIndex(x, y)
            result[idx] = bowIdleRgba[idx]
        }
        for ((x, y) in stringBridgeCoordsByStage[stage]) {
            result[pixelIndex(x, y)] = stringColor
        }
        return result
    }

    fun pixelIndex(x: Int, y: Int): Int = y * SPRITE_SIZE + x
}
