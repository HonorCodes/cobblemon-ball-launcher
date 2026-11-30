package codes.honor.cobblemonballlauncher.config

import net.neoforged.neoforge.common.ModConfigSpec

object ClientConfig {
    val SPEC: ModConfigSpec

    val showWeaponTooltips: ModConfigSpec.BooleanValue
    val compactTooltipsUntilShift: ModConfigSpec.BooleanValue
    val showHudAmmoIndicator: ModConfigSpec.BooleanValue
    val hudOffsetX: ModConfigSpec.IntValue
    val hudOffsetY: ModConfigSpec.IntValue
    val playSaveChime: ModConfigSpec.BooleanValue
    val renderBallInWeaponDraw: ModConfigSpec.BooleanValue

    init {
        val builder = ModConfigSpec.Builder()

        builder.push("ui")
        showWeaponTooltips =
            builder
                .comment("Display computed Poke Ball velocity, catch rate, and ammo conservation stats on eligible bows and crossbows.")
                .define("showWeaponTooltips", true)
        compactTooltipsUntilShift =
            builder
                .comment("Show a single summary line on weapon tooltips until Shift is held.")
                .define("compactTooltipsUntilShift", true)
        showHudAmmoIndicator =
            builder
                .comment("Render a compact next-projectile icon and ammo-mode badge beside the hotbar while holding a launcher weapon.")
                .define("showHudAmmoIndicator", true)
        hudOffsetX =
            builder
                .comment("Horizontal pixel offset from screen center for the HUD ammo indicator.")
                .defineInRange("hudOffsetX", 98, -400, 400)
        hudOffsetY =
            builder
                .comment("Vertical pixel offset from the bottom hotbar baseline for the HUD ammo indicator.")
                .defineInRange("hudOffsetY", 3, -200, 200)
        playSaveChime =
            builder
                .comment("Play a subtle audio chime when ammo conservation saves a Poke Ball.")
                .define("playSaveChime", true)
        renderBallInWeaponDraw =
            builder
                .comment("Render the queued Poke Ball on the bowstring or crossbow rail instead of an arrow while drawing or charged.")
                .define("renderBallInWeaponDraw", true)
        builder.pop()

        SPEC = builder.build()
    }
}
