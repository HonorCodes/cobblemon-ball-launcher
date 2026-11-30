package codes.honor.cobblemonballlauncher.ammo

import com.mojang.serialization.Codec
import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.util.ByIdMap
import net.minecraft.util.StringRepresentable
import java.util.function.IntFunction

enum class AmmoMode(
    val id: Int,
    private val serialized: String,
    val translationKey: String,
) : StringRepresentable {
    AUTO(0, "auto", "mode.cobblemon_ball_launcher.auto"),
    BALLS_ONLY(1, "balls_only", "mode.cobblemon_ball_launcher.balls_only"),
    ARROWS_ONLY(2, "arrows_only", "mode.cobblemon_ball_launcher.arrows_only"),
    ;

    override fun getSerializedName(): String = serialized

    fun next(): AmmoMode =
        when (this) {
            AUTO -> BALLS_ONLY
            BALLS_ONLY -> ARROWS_ONLY
            ARROWS_ONLY -> AUTO
        }

    companion object {
        private val BY_ID: IntFunction<AmmoMode> =
            ByIdMap.continuous(AmmoMode::id, entries.toTypedArray(), ByIdMap.OutOfBoundsStrategy.ZERO)

        val CODEC: Codec<AmmoMode> = StringRepresentable.fromEnum(AmmoMode::values)
        val STREAM_CODEC: StreamCodec<ByteBuf, AmmoMode> = ByteBufCodecs.idMapper(BY_ID, AmmoMode::id)

        fun fromNameOrNull(name: String): AmmoMode? = entries.firstOrNull { it.serialized.equals(name, ignoreCase = true) }
    }
}
