package codes.honor.cobblemonballlauncher.client

import codes.honor.cobblemonballlauncher.MOD_ID
import codes.honor.cobblemonballlauncher.config.ClientConfig
import codes.honor.cobblemonballlauncher.id
import codes.honor.cobblemonballlauncher.network.CycleAmmoModePayload
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.config.ModConfig
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.gui.ConfigurationScreen
import net.neoforged.neoforge.client.gui.IConfigScreenFactory
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import net.neoforged.neoforge.client.settings.KeyConflictContext
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.network.PacketDistributor

@Mod(value = MOD_ID, dist = [Dist.CLIENT])
class BallLauncherClient(
    modBus: IEventBus,
    container: ModContainer,
) {
    init {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC)
        container.registerExtensionPoint(
            IConfigScreenFactory::class.java,
            IConfigScreenFactory { modContainer, parent -> ConfigurationScreen(modContainer, parent) },
        )

        modBus.addListener(::onRegisterKeyMappings)
        modBus.addListener(::onRegisterGuiLayers)

        NeoForge.EVENT_BUS.addListener(LauncherTooltipHandler::onItemTooltip)
        NeoForge.EVENT_BUS.addListener(::onClientTickPost)
    }

    private fun onRegisterKeyMappings(event: RegisterKeyMappingsEvent) {
        event.register(CYCLE_AMMO_MODE_KEY)
    }

    private fun onRegisterGuiLayers(event: RegisterGuiLayersEvent) {
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            id("ammo_indicator"),
            LauncherHudOverlay::render,
        )
    }

    private fun onClientTickPost(event: ClientTickEvent.Post) {
        val mc = Minecraft.getInstance()
        if (mc.player == null || mc.screen != null) {
            return
        }
        while (CYCLE_AMMO_MODE_KEY.consumeClick()) {
            PacketDistributor.sendToServer(CycleAmmoModePayload)
        }
    }

    companion object {
        val CYCLE_AMMO_MODE_KEY: KeyMapping =
            KeyMapping(
                "key.cobblemon_ball_launcher.cycle_ammo_mode",
                KeyConflictContext.IN_GAME,
                InputConstants.UNKNOWN,
                "key.categories.cobblemon_ball_launcher",
            )
    }
}
