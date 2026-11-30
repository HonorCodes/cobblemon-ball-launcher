package codes.honor.cobblemonballlauncher.advancement

import codes.honor.cobblemonballlauncher.MOD_ID
import net.minecraft.advancements.CriterionTrigger
import net.minecraft.core.registries.Registries
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Supplier

object LauncherCriteria {
    val REGISTRY: DeferredRegister<CriterionTrigger<*>> =
        DeferredRegister.create(Registries.TRIGGER_TYPE, MOD_ID)

    val LAUNCHED_CAPTURE: DeferredHolder<CriterionTrigger<*>, LaunchedCaptureTrigger> =
        REGISTRY.register("launched_capture", Supplier { LaunchedCaptureTrigger() })
}
