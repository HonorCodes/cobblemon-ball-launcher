package codes.honor.cobblemonballlauncher

import codes.honor.cobblemonballlauncher.advancement.LaunchedCaptureTrigger
import codes.honor.cobblemonballlauncher.ammo.AmmoMode
import codes.honor.cobblemonballlauncher.ballistics.LaunchedBallTracker
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Optional
import java.util.UUID

class AmmoModeAndTokenTest {
    @Test
    fun `ammo mode cycles deterministically and parses names`() {
        assertEquals(AmmoMode.BALLS_ONLY, AmmoMode.AUTO.next())
        assertEquals(AmmoMode.ARROWS_ONLY, AmmoMode.BALLS_ONLY.next())
        assertEquals(AmmoMode.AUTO, AmmoMode.ARROWS_ONLY.next())

        assertEquals(AmmoMode.AUTO, AmmoMode.fromNameOrNull("auto"))
        assertEquals(AmmoMode.BALLS_ONLY, AmmoMode.fromNameOrNull("BALLS_ONLY"))
        assertEquals(AmmoMode.ARROWS_ONLY, AmmoMode.fromNameOrNull("arrows_only"))
        assertNull(AmmoMode.fromNameOrNull("invalid"))
    }

    @Test
    fun `shot id tracker accepts first claim and rejects duplicate multi-bow claims`() {
        val shotId = UUID.randomUUID()
        assertFalse(LaunchedBallTracker.isShotIdAlreadyClaimed(shotId))
        assertTrue(LaunchedBallTracker.claimShotId(shotId))
        assertTrue(LaunchedBallTracker.isShotIdAlreadyClaimed(shotId))
        assertFalse(LaunchedBallTracker.claimShotId(shotId))
    }

    @Test
    fun `shot id tracker evicts oldest entries cleanly above capacity`() {
        val first = UUID.randomUUID()
        assertTrue(LaunchedBallTracker.claimShotId(first))
        repeat(2100) {
            assertTrue(LaunchedBallTracker.claimShotId(UUID.randomUUID()))
        }
        assertFalse(LaunchedBallTracker.isShotIdAlreadyClaimed(first))
    }

    @Test
    fun `launched capture trigger conditions evaluate distance multiplier and conservation`() {
        val sniperCondition =
            LaunchedCaptureTrigger.TriggerInstance(
                playerPredicate = Optional.empty(),
                minDistance = Optional.of(40.0),
                minMultiplier = Optional.empty(),
                requireAmmoSaved = Optional.empty(),
            )
        assertFalse(sniperCondition.matches(39.9, 1.5, false))
        assertTrue(sniperCondition.matches(40.0, 1.0, false))

        val luckyCondition =
            LaunchedCaptureTrigger.TriggerInstance(
                playerPredicate = Optional.empty(),
                minDistance = Optional.empty(),
                minMultiplier = Optional.empty(),
                requireAmmoSaved = Optional.of(true),
            )
        assertFalse(luckyCondition.matches(50.0, 2.0, false))
        assertTrue(luckyCondition.matches(10.0, 1.1, true))
    }
}
