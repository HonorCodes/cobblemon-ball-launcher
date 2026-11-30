package codes.honor.cobblemonballlauncher.event

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.ballistics.BallLauncherHooks
import codes.honor.cobblemonballlauncher.command.BallLauncherCommand
import codes.honor.cobblemonballlauncher.network.LauncherNetwork
import net.minecraft.server.level.ServerPlayer
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent
import net.neoforged.neoforge.event.entity.player.PlayerEvent

object LauncherEvents {
    fun register(forgeBus: IEventBus) {
        forgeBus.addListener(EventPriority.HIGH, ::onGetProjectile)
        forgeBus.addListener(EventPriority.NORMAL, BallLauncherHooks::onEntityJoinLevel)
        forgeBus.addListener(::onRegisterCommands)
        forgeBus.addListener(::onPlayerLoggedIn)
        forgeBus.addListener(::onPlayerRespawn)
        forgeBus.addListener(::onPlayerChangedDimension)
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

    private fun onRegisterCommands(event: RegisterCommandsEvent) {
        BallLauncherCommand.register(event.dispatcher)
    }

    private fun onPlayerLoggedIn(event: PlayerEvent.PlayerLoggedInEvent) {
        val player = event.entity as? ServerPlayer ?: return
        LauncherNetwork.syncToPlayer(player)
    }

    private fun onPlayerRespawn(event: PlayerEvent.PlayerRespawnEvent) {
        val player = event.entity as? ServerPlayer ?: return
        LauncherNetwork.syncToPlayer(player)
    }

    private fun onPlayerChangedDimension(event: PlayerEvent.PlayerChangedDimensionEvent) {
        val player = event.entity as? ServerPlayer ?: return
        LauncherNetwork.syncToPlayer(player)
    }
}
