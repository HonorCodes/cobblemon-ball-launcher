package codes.honor.cobblemonballlauncher.ballistics

import codes.honor.cobblemonballlauncher.Guard
import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.ammo.PendingBowShot
import codes.honor.cobblemonballlauncher.config.CommonConfig
import codes.honor.cobblemonballlauncher.registry.LauncherDataComponents
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity
import com.cobblemon.mod.common.item.PokeBallItem
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent

object BallLauncherHooks {
    fun createLaunchedBallProjectile(
        level: Level,
        shooter: LivingEntity,
        weapon: ItemStack,
        ammo: ItemStack,
    ): Projectile? {
        val ballItem = ammo.item as? PokeBallItem ?: return null
        BallAmmoHooks.markPendingShotFulfilled()

        val ballEntity = EmptyPokeBallEntity(ballItem.pokeBall, level, shooter)
        ballEntity.owner = shooter

        val token = ammo.get(LauncherDataComponents.SHOT_TOKEN.get())
        val hasIntangibleFlag = ammo.has(DataComponents.INTANGIBLE_PROJECTILE)

        if (token != null) {
            val firstClaim = LaunchedBallTracker.claimShotId(token.shotId)
            val synthesizedCopy = hasIntangibleFlag && !token.freeShot
            if (!firstClaim || synthesizedCopy) {
                LaunchedBallTracker.markCosmeticDud(ballEntity)
                return ballEntity
            }
            val weaponId = BuiltInRegistries.ITEM.getKey(weapon.item)
            LaunchedBallTracker.markLaunchedBall(
                entity = ballEntity,
                weaponId = weaponId,
                freeShot = token.freeShot || hasIntangibleFlag || shooter.hasInfiniteMaterials(),
                ammoSavedByRoll = token.ammoSavedByRoll,
                stabilized = token.stabilized,
                launchOrigin = shooter.eyePosition,
            )
        } else {
            val weaponId = BuiltInRegistries.ITEM.getKey(weapon.item)
            LaunchedBallTracker.markLaunchedBall(
                entity = ballEntity,
                weaponId = weaponId,
                freeShot = hasIntangibleFlag || shooter.hasInfiniteMaterials(),
                ammoSavedByRoll = false,
                stabilized = false,
                launchOrigin = shooter.eyePosition,
            )
        }

        return ballEntity
    }

    fun fireFallbackBowShot(
        level: Level,
        shooter: LivingEntity,
        timeLeft: Int,
        pending: PendingBowShot,
    ) {
        val serverLevel = level as? ServerLevel ?: return
        Guard.run("BallLauncherHooks.fireFallbackBowShot") {
            val totalUse = pending.weapon.getUseDuration(shooter)
            val chargeTicks = (totalUse - timeLeft).coerceAtLeast(1)
            val power = BowItem.getPowerForTime(chargeTicks)
            if (power < 0.1f) {
                return
            }
            val projectile =
                createLaunchedBallProjectile(serverLevel, shooter, pending.weapon, pending.ballAmmoWithToken)
                    ?: return
            projectile.shootFromRotation(shooter, shooter.xRot, shooter.yRot, 0.0f, power * 3.0f, 1.0f)
            serverLevel.addFreshEntity(projectile)
        }
    }

    fun onEntityJoinLevel(event: EntityJoinLevelEvent) {
        val level = event.level as? ServerLevel ?: return
        val entity = event.entity

        if (entity is AbstractArrow) {
            val pending = BallAmmoHooks.peekPendingBowShot()
            if (pending != null && !pending.fulfilledByCreateProjectile && entity.owner?.uuid == pending.shooterUuid) {
                event.isCanceled = true
                return
            }
        }

        if (entity !is EmptyPokeBallEntity) {
            return
        }

        if (LaunchedBallTracker.isCosmeticDud(entity)) {
            event.isCanceled = true
            return
        }

        if (!LaunchedBallTracker.isLaunchedBall(entity)) {
            return
        }

        val shooter = entity.owner as? LivingEntity ?: return
        Guard.run("BallLauncherHooks.applyBallisticsOnJoin") {
            val currentVel = entity.deltaMovement
            val rawSpeed = currentVel.length()
            if (rawSpeed <= 1.0e-4) {
                return
            }

            val record = LaunchedBallTracker.readRecord(entity) ?: return
            val weaponStack = resolveShooterWeapon(shooter, record.weaponId)

            val catchMult = WeaponStatResolver.computeServerCatchMultiplier(level, shooter, weaponStack, rawSpeed)
            if (!LaunchedBallTracker.markBallisticsApplied(entity, catchMult)) {
                return
            }

            val targetSpeed = WeaponStatResolver.computeLaunchVelocity(shooter, weaponStack, entity.pokeBall, rawSpeed)
            val baseDir = currentVel.normalize()
            val finalDir =
                if (LaunchedBallTracker.isStabilized(entity)) {
                    val aimDir = shooter.getViewVector(1.0f).normalize()
                    val blend = 1.0 - CommonConfig.multishotInaccuracyMultiplier.get().coerceIn(0.0, 1.0)
                    baseDir.lerp(aimDir, blend).normalize()
                } else {
                    baseDir
                }

            entity.deltaMovement = finalDir.scale(targetSpeed)
            level.playSound(
                null,
                shooter.x,
                shooter.y,
                shooter.z,
                SoundEvents.BREEZE_SHOOT,
                SoundSource.PLAYERS,
                0.35f,
                (1.15f + (targetSpeed.toFloat() / 6.5f) * 0.45f).coerceIn(0.8f, 1.8f),
            )
        }
    }

    private fun resolveShooterWeapon(
        shooter: LivingEntity,
        expectedWeaponId: net.minecraft.resources.ResourceLocation?,
    ): ItemStack {
        val useItem = shooter.useItem
        if (!useItem.isEmpty && (expectedWeaponId == null || BuiltInRegistries.ITEM.getKey(useItem.item) == expectedWeaponId)) {
            return useItem
        }
        val mainHand = shooter.mainHandItem
        if (!mainHand.isEmpty && (expectedWeaponId == null || BuiltInRegistries.ITEM.getKey(mainHand.item) == expectedWeaponId)) {
            return mainHand
        }
        val offHand = shooter.offhandItem
        if (!offHand.isEmpty && (expectedWeaponId == null || BuiltInRegistries.ITEM.getKey(offHand.item) == expectedWeaponId)) {
            return offHand
        }
        return if (!mainHand.isEmpty) mainHand else offHand
    }
}
