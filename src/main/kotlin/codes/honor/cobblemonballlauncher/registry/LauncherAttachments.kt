package codes.honor.cobblemonballlauncher.registry

import codes.honor.cobblemonballlauncher.MOD_ID
import codes.honor.cobblemonballlauncher.ammo.AmmoMode
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.function.Supplier

object LauncherAttachments {
    val REGISTRY: DeferredRegister<AttachmentType<*>> =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MOD_ID)

    val AMMO_MODE: DeferredHolder<AttachmentType<*>, AttachmentType<AmmoMode>> =
        REGISTRY.register(
            "ammo_mode",
            Supplier {
                AttachmentType
                    .builder(Supplier { AmmoMode.AUTO })
                    .serialize(AmmoMode.CODEC)
                    .copyOnDeath()
                    .build()
            },
        )
}
