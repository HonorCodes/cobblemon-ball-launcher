package codes.honor.cobblemonballlauncher

import codes.honor.cobblemonballlauncher.ballistics.BallisticsMath
import codes.honor.cobblemonballlauncher.ballistics.CatchRateParameters
import codes.honor.cobblemonballlauncher.ballistics.VelocityParameters
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BallisticsMathTest {
    @Test
    fun `vanilla full draw bow launches standard poke ball at configured base velocity`() {
        val speed =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = 3.0,
                arrowVelocityMultiplier = 1.0,
                drawSpeedMultiplier = 1.0,
                crossbowChargeRatio = 1.0,
                pokeBallThrowPower = 1.25,
            )
        assertEquals(2.25, speed, 1.0e-6)
    }

    @Test
    fun `partial bow draw scales velocity linearly above minimum clamp`() {
        val halfDraw =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = 1.5,
                arrowVelocityMultiplier = 1.0,
                drawSpeedMultiplier = 1.0,
                crossbowChargeRatio = 1.0,
                pokeBallThrowPower = 1.25,
            )
        assertEquals(1.125, halfDraw, 1.0e-6)
    }

    @Test
    fun `apothic arrow velocity and draw speed increase ball velocity and clamp safely`() {
        val boosted =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = 3.15,
                arrowVelocityMultiplier = 1.6,
                drawSpeedMultiplier = 1.8,
                crossbowChargeRatio = BallisticsMath.computeCrossbowChargeSpeedRatio(0.5),
                pokeBallThrowPower = 1.25,
            )
        assertTrue(boosted > 4.0)
        assertTrue(boosted <= 6.50)

        val extreme =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = 9.0,
                arrowVelocityMultiplier = 10.0,
                drawSpeedMultiplier = 4.0,
                crossbowChargeRatio = BallisticsMath.computeCrossbowChargeSpeedRatio(0.0),
                pokeBallThrowPower = 2.5,
                params = VelocityParameters(maxVelocity = 6.50),
            )
        assertEquals(6.50, extreme, 1.0e-6)
    }

    @Test
    fun `jet ball and heavy ball preserve relative throw power ratios`() {
        val heavy =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = 3.0,
                arrowVelocityMultiplier = 1.0,
                drawSpeedMultiplier = 1.0,
                crossbowChargeRatio = 1.0,
                pokeBallThrowPower = 0.75,
            )
        val jet =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = 3.0,
                arrowVelocityMultiplier = 1.0,
                drawSpeedMultiplier = 1.0,
                crossbowChargeRatio = 1.0,
                pokeBallThrowPower = 2.0,
            )
        assertTrue(heavy < 2.25)
        assertTrue(jet > 2.25)
    }

    @Test
    fun `weapon damage scales catch rate monotonically with anti-spam floor and mythic ceiling`() {
        val tapShot = BallisticsMath.computeDamageCatchMultiplier(1.5)
        val vanillaBow = BallisticsMath.computeDamageCatchMultiplier(6.0)
        val powerFiveBow = BallisticsMath.computeDamageCatchMultiplier(13.5)
        val midApotheosis = BallisticsMath.computeDamageCatchMultiplier(25.0)
        val mythicApotheosis = BallisticsMath.computeDamageCatchMultiplier(60.0)
        val extreme = BallisticsMath.computeDamageCatchMultiplier(500.0)

        assertEquals(1.0, tapShot, 1.0e-6)
        assertTrue(vanillaBow > 1.10 && vanillaBow < 1.20)
        assertTrue(powerFiveBow > vanillaBow)
        assertTrue(midApotheosis > powerFiveBow)
        assertTrue(mythicApotheosis > midApotheosis)
        assertEquals(2.50, extreme, 1.0e-6)
    }

    @Test
    fun `longshot bonus interpolates between start and full distance and obeys total cap`() {
        val params = CatchRateParameters(longshotStartDistance = 24.0, longshotFullDistance = 56.0, maxLongshotBonus = 0.15)
        assertEquals(1.0, BallisticsMath.computeLongshotMultiplier(12.0, params), 1.0e-6)
        assertEquals(1.0, BallisticsMath.computeLongshotMultiplier(24.0, params), 1.0e-6)
        assertEquals(1.075, BallisticsMath.computeLongshotMultiplier(40.0, params), 1.0e-6)
        assertEquals(1.15, BallisticsMath.computeLongshotMultiplier(70.0, params), 1.0e-6)
        assertEquals(2.50, BallisticsMath.combineCatchMultipliers(2.40, 1.15, params), 1.0e-6)
    }

    @Test
    fun `ammo save chance divides arrow save probability by two and clamps at max`() {
        assertEquals(0.0, BallisticsMath.computeBallSaveChance(0.0), 1.0e-6)
        assertEquals(0.50, BallisticsMath.computeBallSaveChance(1.0), 1.0e-6)
        assertEquals(0.20, BallisticsMath.computeBallSaveChance(0.40), 1.0e-6)
        assertEquals(0.0, BallisticsMath.computeBallSaveChance(Double.NaN), 1.0e-6)
    }

    @Test
    fun `non-finite inputs degrade safely without NaN or Infinity`() {
        val speed =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = Double.NaN,
                arrowVelocityMultiplier = Double.POSITIVE_INFINITY,
                drawSpeedMultiplier = -5.0,
                crossbowChargeRatio = Double.NaN,
                pokeBallThrowPower = 0.0,
            )
        assertTrue(speed.isFinite())
        val catchMult = BallisticsMath.computeDamageCatchMultiplier(Double.NaN)
        assertEquals(1.0, catchMult, 1.0e-6)
    }
}
