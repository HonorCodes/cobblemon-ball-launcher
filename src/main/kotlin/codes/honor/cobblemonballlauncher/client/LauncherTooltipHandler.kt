package codes.honor.cobblemonballlauncher.client

import codes.honor.cobblemonballlauncher.Guard
import codes.honor.cobblemonballlauncher.ammo.AmmoMode
import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.ballistics.WeaponStatResolver
import codes.honor.cobblemonballlauncher.config.ClientConfig
import codes.honor.cobblemonballlauncher.registry.LauncherDataComponents
import com.cobblemon.mod.common.item.PokeBallItem
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CrossbowItem
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent
import java.util.Locale

object LauncherTooltipHandler {
    fun onItemTooltip(event: ItemTooltipEvent) {
        if (!ClientConfig.SPEC.isLoaded || !ClientConfig.showWeaponTooltips.get()) {
            return
        }
        val stack = event.itemStack
        if (!BallAmmoHooks.isLauncherWeapon(stack)) {
            return
        }

        Guard.run("LauncherTooltipHandler.onItemTooltip") {
            val player = event.entity
            val level = player?.level()
            val lookup = event.context.registries()?.lookup(Registries.ENCHANTMENT)?.orElse(null)
            val preview = WeaponStatResolver.buildTooltipPreview(level, player, stack, lookup)
            val lines = event.toolTip

            if (stack.item is CrossbowItem) {
                val charged = stack.get(DataComponents.CHARGED_PROJECTILES)
                val first = charged?.items?.firstOrNull()
                if (first != null && first.item is PokeBallItem) {
                    val token = first.get(LauncherDataComponents.SHOT_TOKEN.get())
                    val isFree = (token != null && token.freeShot) || first.has(DataComponents.INTANGIBLE_PROJECTILE)
                    if (isFree) {
                        lines.add(
                            Component
                                .translatable("tooltip.cobblemon_ball_launcher.charged_free_shot")
                                .withStyle(ChatFormatting.AQUA),
                        )
                    }
                }
            }

            val speedPct = String.format(Locale.ROOT, "%.2fx", preview.velocityMultiplierVsThrow)
            val catchPct = String.format(Locale.ROOT, "%.2fx", preview.fullDrawCatchMultiplier)
            val bestSave = maxOf(preview.basicBallSaveChance, preview.specialBallSaveChance)
            val savePct = String.format(Locale.ROOT, "%.0f%%", bestSave * 100.0)

            val showExpanded = !ClientConfig.compactTooltipsUntilShift.get() || Screen.hasShiftDown()
            if (!showExpanded) {
                lines.add(
                    Component
                        .translatable("tooltip.cobblemon_ball_launcher.compact", speedPct, catchPct, savePct)
                        .withStyle(ChatFormatting.GRAY),
                )
                return@run
            }

            lines.add(
                Component
                    .translatable("tooltip.cobblemon_ball_launcher.header")
                    .withStyle(ChatFormatting.GOLD),
            )
            lines.add(
                Component
                    .translatable(
                        "tooltip.cobblemon_ball_launcher.velocity",
                        speedPct,
                        String.format(Locale.ROOT, "%.2f", preview.fullDrawBallSpeed),
                    ).withStyle(ChatFormatting.AQUA),
            )
            lines.add(
                Component
                    .translatable("tooltip.cobblemon_ball_launcher.catch_rate", catchPct)
                    .withStyle(ChatFormatting.GREEN),
            )

            if (preview.specialBallSaveChance > 0.0) {
                lines.add(
                    Component
                        .translatable(
                            "tooltip.cobblemon_ball_launcher.save_all",
                            String.format(Locale.ROOT, "%.0f%%", preview.specialBallSaveChance * 100.0),
                        ).withStyle(ChatFormatting.LIGHT_PURPLE),
                )
            } else if (preview.basicBallSaveChance > 0.0) {
                lines.add(
                    Component
                        .translatable(
                            "tooltip.cobblemon_ball_launcher.save_basic",
                            String.format(Locale.ROOT, "%.0f%%", preview.basicBallSaveChance * 100.0),
                        ).withStyle(ChatFormatting.LIGHT_PURPLE),
                )
            }

            if (preview.stabilizedByMultishot) {
                lines.add(
                    Component
                        .translatable("tooltip.cobblemon_ball_launcher.stabilized")
                        .withStyle(ChatFormatting.DARK_AQUA),
                )
            }

            if (player != null) {
                val mode = BallAmmoHooks.getPlayerAmmoMode(player)
                if (mode != AmmoMode.AUTO) {
                    lines.add(
                        Component
                            .translatable(
                                "tooltip.cobblemon_ball_launcher.active_mode",
                                Component.translatable(mode.translationKey),
                            ).withStyle(ChatFormatting.YELLOW),
                    )
                }
            }
        }
    }
}
