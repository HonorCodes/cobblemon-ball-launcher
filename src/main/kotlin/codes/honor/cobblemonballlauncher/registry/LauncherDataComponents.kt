package codes.honor.cobblemonballlauncher.registry

import codes.honor.cobblemonballlauncher.MOD_ID
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import io.netty.buffer.ByteBuf
import net.minecraft.core.UUIDUtil
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.Registries
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.UUID

data class LaunchedBallToken(
    val shotId: UUID,
    val freeShot: Boolean,
    val ammoSavedByRoll: Boolean,
    val stabilized: Boolean,
) {
    companion object {
        val CODEC: Codec<LaunchedBallToken> =
            RecordCodecBuilder.create { instance ->
                instance
                    .group(
                        UUIDUtil.CODEC.fieldOf("shot_id").forGetter(LaunchedBallToken::shotId),
                        Codec.BOOL.fieldOf("free_shot").forGetter(LaunchedBallToken::freeShot),
                        Codec.BOOL.optionalFieldOf("ammo_saved", false).forGetter(LaunchedBallToken::ammoSavedByRoll),
                        Codec.BOOL.optionalFieldOf("stabilized", false).forGetter(LaunchedBallToken::stabilized),
                    ).apply(instance, ::LaunchedBallToken)
            }

        val STREAM_CODEC: StreamCodec<ByteBuf, LaunchedBallToken> =
            StreamCodec.composite(
                UUIDUtil.STREAM_CODEC,
                LaunchedBallToken::shotId,
                ByteBufCodecs.BOOL,
                LaunchedBallToken::freeShot,
                ByteBufCodecs.BOOL,
                LaunchedBallToken::ammoSavedByRoll,
                ByteBufCodecs.BOOL,
                LaunchedBallToken::stabilized,
                ::LaunchedBallToken,
            )
    }
}

object LauncherDataComponents {
    val REGISTRY: DeferredRegister.DataComponents =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID)

    val SHOT_TOKEN: DeferredHolder<DataComponentType<*>, DataComponentType<LaunchedBallToken>> =
        REGISTRY.registerComponentType("shot_token") { builder ->
            builder.persistent(LaunchedBallToken.CODEC).networkSynchronized(LaunchedBallToken.STREAM_CODEC)
        }
}
