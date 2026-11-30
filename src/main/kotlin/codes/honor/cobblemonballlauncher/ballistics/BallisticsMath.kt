package codes.honor.cobblemonballlauncher.ballistics

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

data class VelocityParameters(
    val baseFullDrawVelocity: Double = 2.25,
    val minVelocity: Double = 0.35,
    val maxVelocity: Double = 6.50,
    val drawSpeedBonusWeight: Double = 0.25,
)

data class CatchRateParameters(
    val damageThreshold: Double = 4.0,
    val damageScale: Double = 6.0,
    val damageLogCoefficient: Double = 0.50,
    val minMultiplier: Double = 1.00,
    val maxMultiplier: Double = 2.50,
    val longshotStartDistance: Double = 24.0,
    val longshotFullDistance: Double = 56.0,
    val maxLongshotBonus: Double = 0.15,
)

object BallisticsMath {
    const val VANILLA_FULL_BOW_VELOCITY: Double = 3.0
    const val STANDARD_POKEBALL_THROW_POWER: Double = 1.25
    const val VANILLA_CROSSBOW_CHARGE_SECONDS: Double = 1.25

    fun computeBallVelocity(
        rawWeaponVelocity: Double,
        arrowVelocityMultiplier: Double,
        drawSpeedMultiplier: Double,
        crossbowChargeRatio: Double,
        pokeBallThrowPower: Double,
        params: VelocityParameters = VelocityParameters(),
    ): Double {
        val safeWeaponVel = sanitizePositive(rawWeaponVelocity, VANILLA_FULL_BOW_VELOCITY)
        val safeArrowVel = sanitizePositive(arrowVelocityMultiplier, 1.0).coerceIn(0.1, 10.0)
        val safeDrawSpeed = sanitizePositive(drawSpeedMultiplier, 1.0).coerceIn(0.25, 8.0)
        val safeChargeRatio = sanitizePositive(crossbowChargeRatio, 1.0).coerceIn(0.25, 4.0)
        val safeBallPower = sanitizePositive(pokeBallThrowPower, STANDARD_POKEBALL_THROW_POWER).coerceIn(0.25, 5.0)

        val weaponVelocityRatio = safeWeaponVel / VANILLA_FULL_BOW_VELOCITY
        val combinedDrawSpeed = safeDrawSpeed * safeChargeRatio
        val drawBonusMultiplier = (1.0 + params.drawSpeedBonusWeight * (combinedDrawSpeed - 1.0)).coerceAtLeast(0.25)
        val ballPowerRatio = safeBallPower / STANDARD_POKEBALL_THROW_POWER

        val unclamped =
            params.baseFullDrawVelocity *
                weaponVelocityRatio *
                safeArrowVel *
                drawBonusMultiplier *
                ballPowerRatio
        val low = min(params.minVelocity, params.maxVelocity)
        val high = max(params.minVelocity, params.maxVelocity)
        return unclamped.coerceIn(low, high)
    }

    fun computeCrossbowChargeSpeedRatio(modifiedChargeSeconds: Double): Double {
        if (!modifiedChargeSeconds.isFinite() || modifiedChargeSeconds <= 0.05) {
            return 2.5
        }
        return (VANILLA_CROSSBOW_CHARGE_SECONDS / modifiedChargeSeconds).coerceIn(0.25, 2.5)
    }

    fun computeDamageCatchMultiplier(
        effectiveWeaponDamage: Double,
        params: CatchRateParameters = CatchRateParameters(),
    ): Double {
        val low = min(params.minMultiplier, params.maxMultiplier)
        val high = max(params.minMultiplier, params.maxMultiplier)
        if (!effectiveWeaponDamage.isFinite()) {
            return low
        }
        val safeScale = max(0.5, sanitizePositive(params.damageScale, 6.0))
        val safeCoeff = max(0.0, sanitizeNonNegative(params.damageLogCoefficient, 0.50))
        val excessDamage = max(0.0, effectiveWeaponDamage - sanitizeNonNegative(params.damageThreshold, 4.0))
        val raw = 1.0 + safeCoeff * ln(1.0 + excessDamage / safeScale)
        return raw.coerceIn(low, high)
    }

    fun computeLongshotMultiplier(
        shotDistanceBlocks: Double,
        params: CatchRateParameters = CatchRateParameters(),
    ): Double {
        if (!shotDistanceBlocks.isFinite() || params.maxLongshotBonus <= 0.0) {
            return 1.0
        }
        val start = max(0.0, params.longshotStartDistance)
        val full = max(start + 1.0, params.longshotFullDistance)
        if (shotDistanceBlocks <= start) {
            return 1.0
        }
        val progress = ((shotDistanceBlocks - start) / (full - start)).coerceIn(0.0, 1.0)
        return 1.0 + progress * params.maxLongshotBonus.coerceIn(0.0, 2.0)
    }

    fun combineCatchMultipliers(
        baseWeaponMultiplier: Double,
        longshotMultiplier: Double,
        params: CatchRateParameters = CatchRateParameters(),
    ): Double {
        val low = min(params.minMultiplier, params.maxMultiplier)
        val high = max(params.minMultiplier, params.maxMultiplier)
        val product =
            sanitizePositive(baseWeaponMultiplier, 1.0) *
                sanitizePositive(longshotMultiplier, 1.0)
        return product.coerceIn(low, high)
    }

    fun computeBallSaveChance(
        arrowSaveProbability: Double,
        divisor: Double = 2.0,
        maxSaveChance: Double = 0.50,
    ): Double {
        if (!arrowSaveProbability.isFinite() || arrowSaveProbability <= 0.0) {
            return 0.0
        }
        val safeDivisor = max(1.0, sanitizePositive(divisor, 2.0))
        val safeMax = sanitizeNonNegative(maxSaveChance, 0.50).coerceIn(0.0, 1.0)
        val scaled = arrowSaveProbability.coerceIn(0.0, 1.0) / safeDivisor
        return scaled.coerceIn(0.0, safeMax)
    }

    private fun sanitizePositive(
        value: Double,
        fallback: Double,
    ): Double = if (value.isFinite() && value > 0.0) value else fallback

    private fun sanitizeNonNegative(
        value: Double,
        fallback: Double,
    ): Double = if (value.isFinite() && value >= 0.0) value else fallback
}
