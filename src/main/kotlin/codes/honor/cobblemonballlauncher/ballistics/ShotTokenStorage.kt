package codes.honor.cobblemonballlauncher.ballistics

import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import java.util.UUID

data class LaunchedBallToken(val shotId: UUID, val freeShot: Boolean, val ammoSavedByRoll: Boolean, val stabilized: Boolean)

object ShotTokenStorage {
    private const val ROOT_KEY = "cobblemon_ball_launcher"
    private const val KEY_SHOT_ID = "shot_id"
    private const val KEY_FREE_SHOT = "free_shot"
    private const val KEY_AMMO_SAVED = "ammo_saved"
    private const val KEY_STABILIZED = "stabilized"

    fun write(stack: ItemStack, token: LaunchedBallToken) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack) { root ->
            val sub = CompoundTag()
            sub.putUUID(KEY_SHOT_ID, token.shotId)
            sub.putBoolean(KEY_FREE_SHOT, token.freeShot)
            sub.putBoolean(KEY_AMMO_SAVED, token.ammoSavedByRoll)
            sub.putBoolean(KEY_STABILIZED, token.stabilized)
            root.put(ROOT_KEY, sub)
        }
    }

    fun read(stack: ItemStack): LaunchedBallToken? {
        val customData = stack.get(DataComponents.CUSTOM_DATA) ?: return null
        if (!customData.contains(ROOT_KEY)) {
            return null
        }
        val root = customData.copyTag()
        if (!root.contains(ROOT_KEY, 10)) {
            return null
        }
        val sub = root.getCompound(ROOT_KEY)
        if (!sub.hasUUID(KEY_SHOT_ID)) {
            return null
        }
        return LaunchedBallToken(
            shotId = sub.getUUID(KEY_SHOT_ID),
            freeShot = sub.getBoolean(KEY_FREE_SHOT),
            ammoSavedByRoll = sub.getBoolean(KEY_AMMO_SAVED),
            stabilized = sub.getBoolean(KEY_STABILIZED),
        )
    }
}
