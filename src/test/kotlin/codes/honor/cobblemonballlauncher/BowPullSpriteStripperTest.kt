package codes.honor.cobblemonballlauncher

import codes.honor.cobblemonballlauncher.client.BowPullSpriteStripper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import javax.imageio.ImageIO

class BowPullSpriteStripperTest {
    @Test
    fun `strips painted arrow pixels while preserving bow grip and string continuity across all stages`() {
        val idlePixels = loadVanillaSprite("/assets/minecraft/textures/item/bow.png")
        val pull0 = loadVanillaSprite("/assets/minecraft/textures/item/bow_pulling_0.png")
        val pull1 = loadVanillaSprite("/assets/minecraft/textures/item/bow_pulling_1.png")
        val pull2 = loadVanillaSprite("/assets/minecraft/textures/item/bow_pulling_2.png")

        val stripped0 = BowPullSpriteStripper.stripArrowFromVanillaBowPull(idlePixels, pull0, 0)
        val stripped1 = BowPullSpriteStripper.stripArrowFromVanillaBowPull(idlePixels, pull1, 1)
        val stripped2 = BowPullSpriteStripper.stripArrowFromVanillaBowPull(idlePixels, pull2, 2)

        assertEquals(0, stripped0[BowPullSpriteStripper.pixelIndex(1, 0)])
        assertEquals(0, stripped0[BowPullSpriteStripper.pixelIndex(8, 8)])
        assertEquals(0, stripped1[BowPullSpriteStripper.pixelIndex(2, 1)])
        assertEquals(0, stripped1[BowPullSpriteStripper.pixelIndex(9, 9)])
        assertEquals(0, stripped2[BowPullSpriteStripper.pixelIndex(3, 2)])
        assertEquals(0, stripped2[BowPullSpriteStripper.pixelIndex(10, 10)])

        for ((gx, gy) in listOf(5 to 4, 5 to 5, 6 to 5, 6 to 6)) {
            val idx = BowPullSpriteStripper.pixelIndex(gx, gy)
            assertNotEquals(0, idlePixels[idx])
            assertEquals(idlePixels[idx], stripped0[idx])
            assertEquals(idlePixels[idx], stripped1[idx])
            assertEquals(idlePixels[idx], stripped2[idx])
        }

        assertNotEquals(0, stripped0[BowPullSpriteStripper.pixelIndex(11, 9)])
        assertNotEquals(0, stripped1[BowPullSpriteStripper.pixelIndex(12, 10)])
        assertNotEquals(0, stripped2[BowPullSpriteStripper.pixelIndex(12, 11)])
    }

    private fun loadVanillaSprite(resourcePath: String): IntArray {
        val stream = BowPullSpriteStripperTest::class.java.getResourceAsStream(resourcePath)
            ?: error("Missing classpath sprite $resourcePath")
        val img = stream.use { ImageIO.read(it) }
        val out = IntArray(BowPullSpriteStripper.SPRITE_SIZE * BowPullSpriteStripper.SPRITE_SIZE)
        for (y in 0 until BowPullSpriteStripper.SPRITE_SIZE) {
            for (x in 0 until BowPullSpriteStripper.SPRITE_SIZE) {
                out[BowPullSpriteStripper.pixelIndex(x, y)] = img.getRGB(x, y)
            }
        }
        return out
    }
}
