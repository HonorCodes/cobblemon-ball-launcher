package codes.honor.cobblemonballlauncher.command

import codes.honor.cobblemonballlauncher.ammo.AmmoMode
import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.ballistics.WeaponStatResolver
import codes.honor.cobblemonballlauncher.network.LauncherNetwork
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import net.minecraft.ChatFormatting
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.SharedSuggestionProvider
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
                        .literal("mode")
                        .executes { ctx ->
                            val player = ctx.source.playerOrException
                            val current = BallAmmoHooks.getPlayerAmmoMode(player)
                            ctx.source.sendSuccess(
                                {
                                    Component.translatable(
                                        "message.cobblemon_ball_launcher.ammo_mode_current",
                                        Component.translatable(current.translationKey).withStyle(ChatFormatting.AQUA),
                                    )
                                },
                                false,
                            )
                            1
                        }.then(
                            Commands
                                .argument("mode", StringArgumentType.word())
                                .suggests { _, builder ->
                                    SharedSuggestionProvider.suggest(
                                        AmmoMode.entries.map { it.serializedName },
                                        builder,
                                    )
                                }.executes { ctx ->
                                    val player = ctx.source.playerOrException
                                    val raw = StringArgumentType.getString(ctx, "mode")
                                    val parsed = AmmoMode.fromNameOrNull(raw)
                                    if (parsed == null) {
                                        ctx.source.sendFailure(
                                            Component.translatable("message.cobblemon_ball_launcher.invalid_mode", raw),
                                        )
                                        return@executes 0
                                    }
                                    LauncherNetwork.applyModeAndNotify(player, parsed)
                                    1
                                },
                        ),
                ).then(
                    Commands
                        .literal("inspect")
                        .executes { ctx ->
                            val player = ctx.source.playerOrException
                            val stack = player.mainHandItem
                            if (!BallAmmoHooks.isLauncherWeapon(stack)) {
                                ctx.source.sendFailure(
                                    Component.translatable("message.cobblemon_ball_launcher.not_launcher_weapon"),
                                )
                                return@executes 0
                            }
                            val level = player.serverLevel()
                            val lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                            val preview = WeaponStatResolver.buildTooltipPreview(level, player, stack, lookup)
                            val nominalVel = if (stack.item is CrossbowItem) 3.15 else 3.0
                            val serverCatch = WeaponStatResolver.computeServerCatchMultiplier(level, player, stack, nominalVel)

                            ctx.source.sendSuccess(
                                {
                                    Component.translatable(
                                        "message.cobblemon_ball_launcher.inspect_summary",
                                        stack.hoverName,
                                        String.format(Locale.ROOT, "%.2f", preview.fullDrawBallSpeed),
                                        String.format(Locale.ROOT, "%.2f", serverCatch),
                                        String.format(Locale.ROOT, "%.0f", preview.basicBallSaveChance * 100.0),
                                        String.format(Locale.ROOT, "%.0f", preview.specialBallSaveChance * 100.0),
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
