package codes.honor.cobblemonballlauncher

import codes.honor.cobblemonballlauncher.advancement.LauncherCriteria
import codes.honor.cobblemonballlauncher.compat.CobblemonCaptureHook
import codes.honor.cobblemonballlauncher.config.CommonConfig
import codes.honor.cobblemonballlauncher.event.LauncherEvents
import codes.honor.cobblemonballlauncher.network.LauncherNetwork
import codes.honor.cobblemonballlauncher.registry.LauncherAttachments
import codes.honor.cobblemonballlauncher.registry.LauncherDataComponents
import com.mojang.logging.LogUtils
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.config.ModConfig
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent
import net.neoforged.neoforge.common.NeoForge
import org.slf4j.Logger

@Mod(MOD_ID)
class CobblemonBallLauncher(
    modBus: IEventBus,
    container: ModContainer,
) {
    init {
        LOGGER.info("Cobblemon Ball Launcher {} initializing", container.modInfo.version)
        container.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC)

        LauncherDataComponents.REGISTRY.register(modBus)
        LauncherAttachments.REGISTRY.register(modBus)
        LauncherCriteria.REGISTRY.register(modBus)

        modBus.addListener(LauncherNetwork::register)
        modBus.addListener(::onCommonSetup)

        LauncherEvents.register(NeoForge.EVENT_BUS)
    }

    private fun onCommonSetup(event: FMLCommonSetupEvent) {
        event.enqueueWork {
            CobblemonCaptureHook.register()
        }
    }

    companion object {
        val LOGGER: Logger = LogUtils.getLogger()
    }
}
