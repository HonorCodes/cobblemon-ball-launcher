package codes.honor.cobblemonballlauncher.network

import codes.honor.cobblemonballlauncher.ammo.AmmoMode
import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.id
import io.netty.buffer.ByteBuf
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.network.handling.IPayloadContext

object CycleAmmoModePayload : CustomPacketPayload {
    val TYPE: CustomPacketPayload.Type<CycleAmmoModePayload> = CustomPacketPayload.Type(id("cycle_ammo_mode"))
    val STREAM_CODEC: StreamCodec<ByteBuf, CycleAmmoModePayload> = StreamCodec.unit(CycleAmmoModePayload)

    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE
}

data class SyncAmmoModePayload(
    val mode: AmmoMode,
) : CustomPacketPayload {
    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    companion object {
        val TYPE: CustomPacketPayload.Type<SyncAmmoModePayload> = CustomPacketPayload.Type(id("sync_ammo_mode"))
        val STREAM_CODEC: StreamCodec<ByteBuf, SyncAmmoModePayload> =
            StreamCodec.composite(
                AmmoMode.STREAM_CODEC,
                SyncAmmoModePayload::mode,
                ::SyncAmmoModePayload,
            )
    }
}

object LauncherNetwork {
    fun register(event: RegisterPayloadHandlersEvent) {
        val registrar = event.registrar("1").optional()
        registrar.playToServer(
            CycleAmmoModePayload.TYPE,
            CycleAmmoModePayload.STREAM_CODEC,
            ::handleCycleModeOnServer,
        )
        registrar.playToClient(
            SyncAmmoModePayload.TYPE,
            SyncAmmoModePayload.STREAM_CODEC,
            ::handleSyncModeOnClient,
        )
    }

    fun syncToPlayer(player: ServerPlayer) {
        val mode = BallAmmoHooks.getPlayerAmmoMode(player)
        PacketDistributor.sendToPlayer(player, SyncAmmoModePayload(mode))
    }

    fun applyModeAndNotify(
        player: ServerPlayer,
        nextMode: AmmoMode,
    ) {
        BallAmmoHooks.setPlayerAmmoMode(player, nextMode)
        syncToPlayer(player)
        val color =
            when (nextMode) {
                AmmoMode.AUTO -> ChatFormatting.AQUA
                AmmoMode.BALLS_ONLY -> ChatFormatting.RED
                AmmoMode.ARROWS_ONLY -> ChatFormatting.YELLOW
            }
        val modeLabel = Component.translatable(nextMode.translationKey).withStyle(color)
        player.displayClientMessage(
            Component.translatable("message.cobblemon_ball_launcher.ammo_mode_changed", modeLabel),
            true,
        )
    }

    private fun handleCycleModeOnServer(
        payload: CycleAmmoModePayload,
        context: IPayloadContext,
    ) {
        context.enqueueWork {
            val serverPlayer = context.player() as? ServerPlayer ?: return@enqueueWork
            val next = BallAmmoHooks.getPlayerAmmoMode(serverPlayer).next()
            applyModeAndNotify(serverPlayer, next)
        }
    }

    private fun handleSyncModeOnClient(
        payload: SyncAmmoModePayload,
        context: IPayloadContext,
    ) {
        context.enqueueWork {
            val player = context.player()
            BallAmmoHooks.setPlayerAmmoMode(player, payload.mode)
        }
    }
}
