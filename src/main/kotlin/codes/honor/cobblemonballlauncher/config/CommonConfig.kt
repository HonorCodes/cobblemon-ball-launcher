package codes.honor.cobblemonballlauncher.config

import net.neoforged.neoforge.common.ModConfigSpec

object CommonConfig {
    val SPEC: ModConfigSpec

    val enabled: ModConfigSpec.BooleanValue
    val preventOffhandBallThrowWithRangedWeapon: ModConfigSpec.BooleanValue
    val allowSavingGuaranteedBalls: ModConfigSpec.BooleanValue
    val infinitySavesSpecialBalls: ModConfigSpec.BooleanValue
    val ammoSaveDivisor: ModConfigSpec.DoubleValue
    val maxBallSaveChance: ModConfigSpec.DoubleValue

    val baseFullDrawBallVelocity: ModConfigSpec.DoubleValue
    val minBallVelocity: ModConfigSpec.DoubleValue
    val maxBallVelocity: ModConfigSpec.DoubleValue
    val drawSpeedVelocityBonusWeight: ModConfigSpec.DoubleValue
    val multishotInaccuracyMultiplier: ModConfigSpec.DoubleValue

    val damageThreshold: ModConfigSpec.DoubleValue
    val damageScale: ModConfigSpec.DoubleValue
    val damageLogCoefficient: ModConfigSpec.DoubleValue
    val minCatchRateMultiplier: ModConfigSpec.DoubleValue
    val maxCatchRateMultiplier: ModConfigSpec.DoubleValue
    val longshotStartDistance: ModConfigSpec.DoubleValue
    val longshotFullDistance: ModConfigSpec.DoubleValue
    val maxLongshotBonus: ModConfigSpec.DoubleValue

    init {
        val builder = ModConfigSpec.Builder()

        builder.push("ammo")
        enabled =
            builder
                .comment("Enable launching offhand Cobblemon Poke Balls from mainhand bows and crossbows.")
                .define("enabled", true)
        preventOffhandBallThrowWithRangedWeapon =
            builder
                .comment("Prevent Poke Balls in the offhand from being hand-thrown while holding a ranged weapon in the mainhand.")
                .define("preventOffhandBallThrowWithRangedWeapon", true)
        allowSavingGuaranteedBalls =
            builder
                .comment("Allow ammo-conservation effects (such as Endless Quiver) to save guaranteed-catch balls.")
                .define("allowSavingGuaranteedBalls", false)
        infinitySavesSpecialBalls =
            builder
                .comment("Allow vanilla Infinity to conserve non-basic Poke Balls in addition to basic 1x Poke Balls.")
                .define("infinitySavesSpecialBalls", false)
        ammoSaveDivisor =
            builder
                .comment("Divisor applied to arrow non-consumption probability when firing Poke Balls (2.0 = half rate, e.g. 100% -> 50%).")
                .defineInRange("ammoSaveDivisor", 2.0, 1.0, 100.0)
        maxBallSaveChance =
            builder
                .comment("Maximum probability [0.0..1.0] that a launched Poke Ball is not consumed.")
                .defineInRange("maxBallSaveChance", 0.50, 0.0, 1.0)
        builder.pop()

        builder.push("velocity")
        baseFullDrawBallVelocity =
            builder
                .comment("Base launch speed (blocks/tick) for a standard Poke Ball fired from a full-draw unenchanted bow.")
                .defineInRange("baseFullDrawBallVelocity", 2.25, 0.5, 6.0)
        minBallVelocity =
            builder
                .comment("Minimum clamped launch speed (blocks/tick) for any launched Poke Ball.")
                .defineInRange("minBallVelocity", 0.35, 0.1, 3.0)
        maxBallVelocity =
            builder
                .comment("Maximum clamped launch speed (blocks/tick) to prevent entity tunneling and chunk spikes.")
                .defineInRange("maxBallVelocity", 6.50, 1.0, 12.0)
        drawSpeedVelocityBonusWeight =
            builder
                .comment("Fraction of bonus draw/charge speed converted into extra projectile velocity.")
                .defineInRange("drawSpeedVelocityBonusWeight", 0.25, 0.0, 2.0)
        multishotInaccuracyMultiplier =
            builder
                .comment("Inaccuracy multiplier when Multishot stabilizes a single launched Poke Ball.")
                .defineInRange("multishotInaccuracyMultiplier", 0.25, 0.0, 1.0)
        builder.pop()

        builder.push("catch_rate")
        damageThreshold =
            builder
                .comment("Effective arrow damage below which no bonus catch rate is granted (prevents uncharged tap-shot spam).")
                .defineInRange("damageThreshold", 4.0, 0.0, 50.0)
        damageScale =
            builder
                .comment("Scale denominator inside the logarithmic weapon-damage-to-catch-rate curve.")
                .defineInRange("damageScale", 6.0, 0.5, 100.0)
        damageLogCoefficient =
            builder
                .comment("Multiplier on ln(1 + (effectiveDamage - damageThreshold) / damageScale).")
                .defineInRange("damageLogCoefficient", 0.50, 0.0, 5.0)
        minCatchRateMultiplier =
            builder
                .comment("Minimum catch-rate multiplier applied to a launched Poke Ball.")
                .defineInRange("minCatchRateMultiplier", 1.00, 0.1, 5.0)
        maxCatchRateMultiplier =
            builder
                .comment("Maximum total catch-rate multiplier (including longshot bonus) applied to a launched Poke Ball.")
                .defineInRange("maxCatchRateMultiplier", 2.50, 1.0, 10.0)
        longshotStartDistance =
            builder
                .comment("Shot distance in blocks at which the marksman longshot catch bonus begins.")
                .defineInRange("longshotStartDistance", 24.0, 4.0, 128.0)
        longshotFullDistance =
            builder
                .comment("Shot distance in blocks at which the marksman longshot catch bonus reaches its maximum.")
                .defineInRange("longshotFullDistance", 56.0, 8.0, 256.0)
        maxLongshotBonus =
            builder
                .comment("Maximum multiplicative bonus (0.15 = +15%) granted for long-distance sniper hits.")
                .defineInRange("maxLongshotBonus", 0.15, 0.0, 2.0)
        builder.pop()

        SPEC = builder.build()
    }
}
