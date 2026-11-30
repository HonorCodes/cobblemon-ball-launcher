package codes.honor.cobblemonballlauncher.event

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.ballistics.BallLauncherHooks
import codes.honor.cobblemonballlauncher.command.BallLauncherCommand
import com.cobblemon.mod.common.item.PokeBallItem
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent

object LauncherEvents {
    fun register(forgeBus: IEventBus) {
        forgeBus.addListener(EventPriority.LOWEST, ::onGetProjectile)
        forgeBus.addListener(EventPriority.HIGHEST, ::onRightClickItem)
        forgeBus.addListener(EventPriority.NORMAL, BallLauncherHooks::onEntityJoinLevel)
        forgeBus.addListener(::onRegisterCommands)
    }

    private fun onGetProjectile(event: LivingGetProjectileEvent) {
        val adjusted =
            BallAmmoHooks.adjustResolvedProjectile(
                event.entity,
                event.projectileWeaponItemStack,
                event.projectileItemStack,
            )
        if (adjusted !== event.projectileItemStack) {
            event.projectileItemStack = adjusted
        }
    }

    private fun onRightClickItem(event: PlayerInteractEvent.RightClickItem) {
        if (event.hand != InteractionHand.OFF_HAND) {
            return
        }
        if (event.itemStack.item !is PokeBallItem) {
            return
        }
        if (BallAmmoHooks.shouldBlockOffhandBallThrow(event.entity)) {
            event.cancellationResult = InteractionResult.FAIL
            event.isCanceled = true
        }
    }

    private fun onRegisterCommands(event: RegisterCommandsEvent) {
        BallLauncherCommand.register(event.dispatcher)
    }
}
