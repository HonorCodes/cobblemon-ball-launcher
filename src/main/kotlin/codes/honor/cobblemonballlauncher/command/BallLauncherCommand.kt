package codes.honor.cobblemonballlauncher.command

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.ballistics.WeaponStatResolver
import com.cobblemon.mod.common.item.PokeBallItem
import com.mojang.brigadier.CommandDispatcher
import net.minecraft.ChatFormatting
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CrossbowItem
import java.util.Locale

object BallLauncherCommand {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(
            Commands
                .literal("balllauncher")
                .then(
                    Commands
                        .literal("inspect")
                        .executes { ctx ->
                            val player = ctx.source.playerOrException
                            val stack = player.mainHandItem
                            if (!BallAmmoHooks.isLauncherWeapon(stack)) {
                                ctx.source.sendFailure(
                                    Component.translatableWithFallback(
                                        "message.cobblemon_ball_launcher.not_launcher_weapon",
                                        "Hold an eligible bow or crossbow in your main hand to inspect its launcher ballistics.",
                                    ),
                                )
                                return@executes 0
                            }
                            val level = player.serverLevel()
                            val lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                            val preview = WeaponStatResolver.buildTooltipPreview(level, player, stack, lookup)
                            val nominalVel = if (stack.item is CrossbowItem) 3.15 else 3.0
                            val serverCatch = WeaponStatResolver.computeServerCatchMultiplier(level, player, stack, nominalVel)
                            val nextAmmo = player.getProjectile(stack)
                            val activeAmmoLabel =
                                if (!nextAmmo.isEmpty && nextAmmo.item is PokeBallItem) {
                                    nextAmmo.hoverName.copy().withStyle(ChatFormatting.RED)
                                } else if (!nextAmmo.isEmpty) {
                                    nextAmmo.hoverName.copy().withStyle(ChatFormatting.YELLOW)
                                } else {
                                    Component
                                        .translatableWithFallback("message.cobblemon_ball_launcher.none_ammo", "None")
                                        .withStyle(ChatFormatting.GRAY)
                                }

                            ctx.source.sendSuccess(
                                {
                                    Component.translatableWithFallback(
                                        "message.cobblemon_ball_launcher.inspect_summary",
                                        "[%s] Ball Speed: %s b/t | Catch Multiplier: %sx | Save Chance: %s%% basic / %s%% special | Queued Ammo: %s",
                                        stack.hoverName,
                                        String.format(Locale.ROOT, "%.2f", preview.fullDrawBallSpeed),
                                        String.format(Locale.ROOT, "%.2f", serverCatch),
                                        String.format(Locale.ROOT, "%.0f", preview.basicBallSaveChance * 100.0),
                                        String.format(Locale.ROOT, "%.0f", preview.specialBallSaveChance * 100.0),
                                        activeAmmoLabel,
                                    )
                                },
                                false,
                            )
                            1
                        },
                ),
        )
    }
}
