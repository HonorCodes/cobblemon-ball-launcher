package codes.honor.cobblemonballlauncher.ammo

import codes.honor.cobblemonballlauncher.Guard
import codes.honor.cobblemonballlauncher.ballistics.LaunchedBallTracker
import codes.honor.cobblemonballlauncher.ballistics.WeaponStatResolver
import codes.honor.cobblemonballlauncher.config.CommonConfig
import codes.honor.cobblemonballlauncher.registry.LaunchedBallToken
import codes.honor.cobblemonballlauncher.registry.LauncherDataComponents
import codes.honor.cobblemonballlauncher.tag.LauncherTags
import com.cobblemon.mod.common.item.PokeBallItem
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Unit
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.ProjectileWeaponItem
import net.minecraft.world.item.component.ChargedProjectiles
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.neoforged.neoforge.common.Tags
import net.neoforged.neoforge.common.util.FakePlayer
import java.util.UUID
import java.util.function.Predicate

data class PendingBowShot(
    val shooterUuid: UUID,
    val weapon: ItemStack,
    val ballAmmoWithToken: ItemStack,
    var fulfilledByCreateProjectile: Boolean = false,
)

object BallAmmoHooks {
    private val CRESCENDO_SHOTS_ID = ResourceLocation.fromNamespaceAndPath("apothic_enchanting", "crescendo_shots")
    private val CRESCENDO_PROJ_ID = ResourceLocation.fromNamespaceAndPath("apothic_enchanting", "crescendo_projectiles")

    private val insideBaseCheck: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }
    private val activePendingShot: ThreadLocal<PendingBowShot?> = ThreadLocal.withInitial { null }

    fun isLauncherWeapon(weapon: ItemStack): Boolean {
        if (weapon.isEmpty || !isConfigEnabled()) {
            return false
        }
        val item = weapon.item
        if (item !is ProjectileWeaponItem) {
            return false
        }
        if (weapon.`is`(LauncherTags.EXCLUDED_WEAPONS)) {
            return false
        }
        if (weapon.`is`(LauncherTags.INCLUDED_LAUNCHERS) || item is BowItem || item is CrossbowItem) {
            return true
        }
        if (insideBaseCheck.get()) {
            return false
        }
        insideBaseCheck.set(true)
        return try {
            item.getAllSupportedProjectiles(weapon).test(Items.ARROW.defaultInstance)
        } finally {
            insideBaseCheck.set(false)
        }
    }

    fun isRangedWeapon(stack: ItemStack): Boolean {
        if (stack.isEmpty) {
            return false
        }
        if (stack.item is ProjectileWeaponItem) {
            return true
        }
        return stack.`is`(Tags.Items.RANGED_WEAPON_TOOLS) ||
            stack.`is`(Tags.Items.TOOLS_BOW) ||
            stack.`is`(Tags.Items.TOOLS_CROSSBOW) ||
            stack.`is`(LauncherTags.INCLUDED_LAUNCHERS)
    }

    fun shouldBlockOffhandBallThrow(player: Player): Boolean {
        if (!isOffhandThrowBlockedByConfig()) {
            return false
        }
        return isRangedWeapon(player.mainHandItem)
    }

    fun isValidBallAmmo(stack: ItemStack): Boolean {
        if (stack.isEmpty || !isConfigEnabled()) {
            return false
        }
        if (stack.item !is PokeBallItem) {
            return false
        }
        return !stack.`is`(LauncherTags.EXCLUDED_BALLS)
    }

    fun wrapHeldPredicate(weapon: ItemStack, basePredicate: Predicate<ItemStack>): Predicate<ItemStack> {
        if (insideBaseCheck.get() || !isLauncherWeapon(weapon)) {
            return basePredicate
        }
        return Predicate { candidate ->
            basePredicate.test(candidate) || isValidBallAmmo(candidate)
        }
    }

    fun adjustResolvedProjectile(shooter: LivingEntity, weapon: ItemStack, currentAmmo: ItemStack): ItemStack {
        if (!isLauncherWeapon(weapon)) {
            return currentAmmo
        }
        if (shooter !is Player || shooter is FakePlayer) {
            return if (currentAmmo.item is PokeBallItem) ItemStack.EMPTY else currentAmmo
        }

        val isMainHandWeapon =
            shooter.mainHandItem === weapon ||
                (!isLauncherWeapon(shooter.offhandItem) && ItemStack.isSameItemSameComponents(shooter.mainHandItem, weapon))

        if (isMainHandWeapon) {
            val offhand = shooter.getItemInHand(InteractionHand.OFF_HAND)
            if (isValidBallAmmo(offhand)) {
                return offhand
            }
        }

        if (currentAmmo.item is PokeBallItem) {
            return findArrowOnlyForWeapon(shooter, weapon)
        }
        return currentAmmo
    }

    private fun findArrowOnlyForWeapon(player: Player, weapon: ItemStack): ItemStack {
        val weaponItem = weapon.item as? ProjectileWeaponItem ?: return ItemStack.EMPTY
        insideBaseCheck.set(true)
        return try {
            val heldPred = weaponItem.getSupportedHeldProjectiles(weapon)
            val held = ProjectileWeaponItem.getHeldProjectile(player, heldPred)
            if (!held.isEmpty && held.item !is PokeBallItem) {
                return held
            }
            val allPred = weaponItem.getAllSupportedProjectiles(weapon)
            for (slot in 0 until player.inventory.containerSize) {
                val stack = player.inventory.getItem(slot)
                if (!stack.isEmpty && stack.item !is PokeBallItem && allPred.test(stack)) {
                    return stack
                }
            }
            if (player.abilities.instabuild) weaponItem.getDefaultCreativeAmmo(player, weapon) else ItemStack.EMPTY
        } finally {
            insideBaseCheck.set(false)
        }
    }

    fun drawBallAmmo(weapon: ItemStack, ammo: ItemStack, shooter: LivingEntity): List<ItemStack> {
        if (ammo.isEmpty || ammo.item !is PokeBallItem) {
            return emptyList()
        }
        if (shooter !is Player || shooter is FakePlayer) {
            return emptyList()
        }

        val serverLevel = shooter.level() as? ServerLevel
        val stabilized =
            if (serverLevel != null) {
                EnchantmentHelper.processProjectileCount(serverLevel, weapon, shooter, 1) > 1
            } else {
                false
            }

        if (serverLevel == null) {
            val clientPreview = ammo.copyWithCount(1)
            clientPreview.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE)
            return listOf(clientPreview)
        }

        val creative = shooter.hasInfiniteMaterials()
        val savedByRoll = !creative && WeaponStatResolver.rollServerBallSave(serverLevel, weapon, ammo)
        val freeShot = creative || savedByRoll

        val drawnStack =
            if (freeShot) {
                ammo.copyWithCount(1).also {
                    it.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE)
                }
            } else {
                val split = ammo.split(1)
                if (ammo.isEmpty) {
                    shooter.inventory.removeItem(ammo)
                }
                split
            }

        if (drawnStack.isEmpty) {
            return emptyList()
        }

        val token =
            LaunchedBallToken(
                shotId = UUID.randomUUID(),
                freeShot = freeShot,
                ammoSavedByRoll = savedByRoll,
                stabilized = stabilized,
            )
        drawnStack.set(LauncherDataComponents.SHOT_TOKEN.get(), token)

        if (savedByRoll && shooter is ServerPlayer) {
            serverLevel.playSound(
                null,
                shooter.x,
                shooter.y,
                shooter.z,
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                0.55f,
                1.35f,
            )
        }

        if (weapon.item !is CrossbowItem) {
            activePendingShot.set(PendingBowShot(shooter.uuid, weapon, drawnStack.copy()))
        }

        return listOf(drawnStack)
    }

    fun postCrescendoShootReload(level: ServerLevel, player: Player, crossbow: ItemStack) {
        Guard.run("BallAmmoHooks.postCrescendoShootReload") {
            val charged = crossbow.get(DataComponents.CHARGED_PROJECTILES) ?: return
            if (charged.isEmpty) {
                return
            }
            val firstLoaded = charged.items.firstOrNull() ?: return
            val targetBallItem = firstLoaded.item as? PokeBallItem ?: return
            val existingToken = firstLoaded.get(LauncherDataComponents.SHOT_TOKEN.get())
            val needsFreshAmmo =
                existingToken == null ||
                    LaunchedBallTracker.isShotIdAlreadyClaimed(existingToken.shotId)
            if (!needsFreshAmmo) {
                return
            }

            @Suppress("UNCHECKED_CAST")
            val crescendoShotsType =
                BuiltInRegistries.DATA_COMPONENT_TYPE.get(CRESCENDO_SHOTS_ID) as? DataComponentType<Int>

            @Suppress("UNCHECKED_CAST")
            val crescendoProjType =
                BuiltInRegistries.DATA_COMPONENT_TYPE.get(CRESCENDO_PROJ_ID)
                    as? DataComponentType<ChargedProjectiles>

            val offhand = player.getItemInHand(InteractionHand.OFF_HAND)
            val hasMatchingOffhand = !offhand.isEmpty && offhand.item === targetBallItem && isValidBallAmmo(offhand)

            if (!hasMatchingOffhand && !player.hasInfiniteMaterials()) {
                crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                if (crescendoShotsType != null) crossbow.remove(crescendoShotsType)
                if (crescendoProjType != null) crossbow.remove(crescendoProjType)
                return
            }

            val sourceForRoll = if (hasMatchingOffhand) offhand else firstLoaded
            val drawnList = drawBallAmmo(crossbow, sourceForRoll, player)
            if (drawnList.isEmpty()) {
                crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                if (crescendoShotsType != null) crossbow.remove(crescendoShotsType)
                if (crescendoProjType != null) crossbow.remove(crescendoProjType)
                return
            }

            val updatedCharged = ChargedProjectiles.of(drawnList)
            crossbow.set(DataComponents.CHARGED_PROJECTILES, updatedCharged)
            if (crescendoProjType != null && crossbow.has(crescendoProjType)) {
                crossbow.set(crescendoProjType, updatedCharged)
            }
        }
    }

    fun peekPendingBowShot(): PendingBowShot? = activePendingShot.get()

    fun markPendingShotFulfilled() {
        activePendingShot.get()?.fulfilledByCreateProjectile = true
    }

    fun clearAndTakeUnfulfilledBowShot(): PendingBowShot? {
        val shot = activePendingShot.get()
        activePendingShot.remove()
        return if (shot != null && !shot.fulfilledByCreateProjectile) shot else null
    }

    fun clearPendingBowShot() {
        activePendingShot.remove()
    }

    private fun isConfigEnabled(): Boolean = if (CommonConfig.SPEC.isLoaded) CommonConfig.enabled.get() else true

    private fun isOffhandThrowBlockedByConfig(): Boolean =
        if (CommonConfig.SPEC.isLoaded) CommonConfig.preventOffhandBallThrowWithRangedWeapon.get() else true
}
