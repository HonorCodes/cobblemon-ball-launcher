package codes.honor.cobblemonballlauncher.client

import codes.honor.cobblemonballlauncher.MOD_ID
import codes.honor.cobblemonballlauncher.config.ClientConfig
import codes.honor.cobblemonballlauncher.id
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.config.ModConfig
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.gui.ConfigurationScreen
import net.neoforged.neoforge.client.gui.IConfigScreenFactory
import net.neoforged.neoforge.client.gui.VanillaGuiLayers
import net.neoforged.neoforge.common.NeoForge

@Mod(value = MOD_ID, dist = [Dist.CLIENT])
class BallLauncherClient(modBus: IEventBus, container: ModContainer) {
    init {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC)
        container.registerExtensionPoint(
            IConfigScreenFactory::class.java,
            IConfigScreenFactory { modContainer, parent -> ConfigurationScreen(modContainer, parent) },
        )

        modBus.addListener(DynamicBowPackResources::onAddPackFinders)
        modBus.addListener(WeaponBallDrawRenderer::onRegisterAdditionalModels)
        modBus.addListener(::onRegisterGuiLayers)
        NeoForge.EVENT_BUS.addListener(LauncherTooltipHandler::onItemTooltip)
    }

    private fun onRegisterGuiLayers(event: RegisterGuiLayersEvent) {
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            id("ammo_indicator"),
            LauncherHudOverlay::render,
        )
    }
}
