package codes.honor.cobblemonballlauncher.ballistics

import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.phys.Vec3
import java.util.Collections
import java.util.UUID

data class LaunchedShotRecord(
    val weaponId: ResourceLocation?,
    val baseCatchMultiplier: Double,
    val launchOrigin: Vec3,
    val freeShot: Boolean,
    val ammoSavedByRoll: Boolean,
)

object LaunchedBallTracker {
    private const val TAG_LAUNCHED = "cobblemon_ball_launcher:launched"
    private const val TAG_APPLIED = "cobblemon_ball_launcher:ballistics_applied"
    private const val TAG_NON_RECOVERABLE = "cobblemon_ball_launcher:non_recoverable"
    private const val TAG_COSMETIC_DUD = "cobblemon_ball_launcher:cosmetic_dud"
    private const val TAG_AMMO_SAVED = "cobblemon_ball_launcher:ammo_saved"
    private const val TAG_STABILIZED = "cobblemon_ball_launcher:stabilized"
    private const val TAG_CATCH_MULT = "cobblemon_ball_launcher:catch_multiplier"
    private const val TAG_LAUNCH_X = "cobblemon_ball_launcher:launch_x"
    private const val TAG_LAUNCH_Y = "cobblemon_ball_launcher:launch_y"
    private const val TAG_LAUNCH_Z = "cobblemon_ball_launcher:launch_z"
    private const val TAG_WEAPON_ID = "cobblemon_ball_launcher:weapon_id"
    private const val MAX_TRACKED_SHOT_IDS = 2048

    private val materializedShotIds: MutableSet<UUID> =
        Collections.synchronizedSet(
            Collections.newSetFromMap(
                object : LinkedHashMap<UUID, Boolean>(256, 0.75f, true) {
                    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<UUID, Boolean>?): Boolean =
                        size > MAX_TRACKED_SHOT_IDS
                },
            ),
        )

    fun claimShotId(shotId: UUID): Boolean = materializedShotIds.add(shotId)

    fun isShotIdAlreadyClaimed(shotId: UUID): Boolean = materializedShotIds.contains(shotId)

    fun markLaunchedBall(
        entity: EmptyPokeBallEntity,
        weaponId: ResourceLocation?,
        freeShot: Boolean,
        ammoSavedByRoll: Boolean,
        stabilized: Boolean,
        launchOrigin: Vec3,
    ) {
        val tag = entity.persistentData
        tag.putBoolean(TAG_LAUNCHED, true)
        tag.putBoolean(TAG_NON_RECOVERABLE, freeShot)
        tag.putBoolean(TAG_AMMO_SAVED, ammoSavedByRoll)
        tag.putBoolean(TAG_STABILIZED, stabilized)
        tag.putDouble(TAG_CATCH_MULT, 1.0)
        tag.putDouble(TAG_LAUNCH_X, launchOrigin.x)
        tag.putDouble(TAG_LAUNCH_Y, launchOrigin.y)
        tag.putDouble(TAG_LAUNCH_Z, launchOrigin.z)
        if (weaponId != null) {
            tag.putString(TAG_WEAPON_ID, weaponId.toString())
        }
    }

    fun markCosmeticDud(entity: EmptyPokeBallEntity) {
        val tag = entity.persistentData
        tag.putBoolean(TAG_COSMETIC_DUD, true)
        tag.putBoolean(TAG_NON_RECOVERABLE, true)
    }

    fun isCosmeticDud(entity: EmptyPokeBallEntity): Boolean = entity.persistentData.getBoolean(TAG_COSMETIC_DUD)

    fun isLaunchedBall(entity: EmptyPokeBallEntity): Boolean = entity.persistentData.getBoolean(TAG_LAUNCHED)

    fun isNonRecoverable(entity: EmptyPokeBallEntity): Boolean = entity.persistentData.getBoolean(TAG_NON_RECOVERABLE)

    fun isStabilized(entity: EmptyPokeBallEntity): Boolean = entity.persistentData.getBoolean(TAG_STABILIZED)

    fun markBallisticsApplied(
        entity: EmptyPokeBallEntity,
        baseCatchMultiplier: Double,
    ): Boolean {
        val tag = entity.persistentData
        if (tag.getBoolean(TAG_APPLIED)) {
            return false
        }
        tag.putBoolean(TAG_APPLIED, true)
        tag.putDouble(TAG_CATCH_MULT, baseCatchMultiplier)
        return true
    }

    fun readRecord(entity: EmptyPokeBallEntity): LaunchedShotRecord? {
        val tag = entity.persistentData
        if (!tag.getBoolean(TAG_LAUNCHED) || tag.getBoolean(TAG_COSMETIC_DUD)) {
            return null
        }
        val weaponStr = tag.getString(TAG_WEAPON_ID)
        val weaponId = if (weaponStr.isNotEmpty()) ResourceLocation.tryParse(weaponStr) else null
        val mult = tag.getDouble(TAG_CATCH_MULT).let { if (it > 0.0 && it.isFinite()) it else 1.0 }
        val origin =
            Vec3(
                tag.getDouble(TAG_LAUNCH_X),
                tag.getDouble(TAG_LAUNCH_Y),
                tag.getDouble(TAG_LAUNCH_Z),
            )
        return LaunchedShotRecord(
            weaponId = weaponId,
            baseCatchMultiplier = mult,
            launchOrigin = origin,
            freeShot = tag.getBoolean(TAG_NON_RECOVERABLE),
            ammoSavedByRoll = tag.getBoolean(TAG_AMMO_SAVED),
        )
    }
}
