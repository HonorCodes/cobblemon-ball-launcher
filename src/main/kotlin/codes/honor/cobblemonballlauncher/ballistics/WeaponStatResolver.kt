package codes.honor.cobblemonballlauncher.ballistics

import codes.honor.cobblemonballlauncher.Guard
import codes.honor.cobblemonballlauncher.config.CommonConfig
import codes.honor.cobblemonballlauncher.tag.LauncherTags
import com.cobblemon.mod.common.pokeball.PokeBall
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.projectile.Arrow
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.ProjectileWeaponItem
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.Level

data class WeaponTooltipPreview(
    val velocityMultiplierVsThrow: Double,
    val fullDrawBallSpeed: Double,
    val fullDrawCatchMultiplier: Double,
    val basicBallSaveChance: Double,
    val specialBallSaveChance: Double,
    val stabilizedByMultishot: Boolean,
)

object WeaponStatResolver {
    private val APOTHIC_DRAW_SPEED = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "draw_speed")
    private val APOTHIC_ARROW_VELOCITY = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "arrow_velocity")
    private val APOTHIC_ARROW_DAMAGE = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "arrow_damage")
    private val APOTHIC_PROJ_DAMAGE = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "projectile_damage")
    private val ENDLESS_QUIVER_ID = ResourceLocation.fromNamespaceAndPath("apothic_enchanting", "endless_quiver")

    fun velocityParameters(): VelocityParameters =
        VelocityParameters(
            baseFullDrawVelocity = CommonConfig.baseFullDrawBallVelocity.get(),
            minVelocity = CommonConfig.minBallVelocity.get(),
            maxVelocity = CommonConfig.maxBallVelocity.get(),
            drawSpeedBonusWeight = CommonConfig.drawSpeedVelocityBonusWeight.get(),
        )

    fun catchRateParameters(): CatchRateParameters =
        CatchRateParameters(
            damageThreshold = CommonConfig.damageThreshold.get(),
            damageScale = CommonConfig.damageScale.get(),
            damageLogCoefficient = CommonConfig.damageLogCoefficient.get(),
            minMultiplier = CommonConfig.minCatchRateMultiplier.get(),
            maxMultiplier = CommonConfig.maxCatchRateMultiplier.get(),
            longshotStartDistance = CommonConfig.longshotStartDistance.get(),
            longshotFullDistance = CommonConfig.longshotFullDistance.get(),
            maxLongshotBonus = CommonConfig.maxLongshotBonus.get(),
        )

    fun computeLaunchVelocity(
        shooter: LivingEntity,
        weapon: ItemStack,
        pokeBall: PokeBall,
        rawWeaponVelocity: Double,
    ): Double {
        val arrowVelocityMult = readOptionalAttribute(shooter, APOTHIC_ARROW_VELOCITY, 1.0)
        val drawSpeedMult = readOptionalAttribute(shooter, APOTHIC_DRAW_SPEED, 1.0)
        val chargeRatio =
            if (weapon.item is CrossbowItem) {
                val secs = EnchantmentHelper.modifyCrossbowChargingTime(weapon, shooter, 1.25f).toDouble()
                BallisticsMath.computeCrossbowChargeSpeedRatio(secs)
            } else {
                1.0
            }
        return BallisticsMath.computeBallVelocity(
            rawWeaponVelocity = rawWeaponVelocity,
            arrowVelocityMultiplier = arrowVelocityMult,
            drawSpeedMultiplier = drawSpeedMult,
            crossbowChargeRatio = chargeRatio,
            pokeBallThrowPower = pokeBall.throwPower.toDouble(),
            params = velocityParameters(),
        )
    }

    fun computeServerCatchMultiplier(
        level: ServerLevel,
        shooter: LivingEntity,
        weapon: ItemStack,
        rawWeaponVelocity: Double,
    ): Double {
        val effectiveDamage = resolveServerEffectiveDamage(level, shooter, weapon, rawWeaponVelocity)
        return BallisticsMath.computeDamageCatchMultiplier(effectiveDamage, catchRateParameters())
    }

    fun resolveServerEffectiveDamage(
        level: ServerLevel,
        shooter: LivingEntity,
        weapon: ItemStack,
        rawWeaponVelocity: Double,
    ): Double {
        val probeArrowStack = Items.ARROW.defaultInstance
        val baseArrowDamage =
            Guard.runOrDefault("WeaponStatResolver.customArrow", 2.0) {
                val dummyArrow = Arrow(level, shooter, probeArrowStack, weapon)
                val customized =
                    (weapon.item as? ProjectileWeaponItem)?.customArrow(dummyArrow, probeArrowStack, weapon)
                        ?: dummyArrow
                val enchantedBase =
                    EnchantmentHelper
                        .modifyDamage(
                            level,
                            weapon,
                            dummyArrow,
                            level.damageSources().arrow(customized, shooter),
                            customized.baseDamage.toFloat(),
                        ).toDouble()
                enchantedBase.coerceAtLeast(0.5)
            }

        val arrowDamageMult = readOptionalAttribute(shooter, APOTHIC_ARROW_DAMAGE, 1.0)
        val projDamageMult = readOptionalAttribute(shooter, APOTHIC_PROJ_DAMAGE, 1.0)
        val bonusItemAttack = readExplicitWeaponAttackBonus(weapon)
        val safeVelocity = if (rawWeaponVelocity.isFinite() && rawWeaponVelocity > 0.0) rawWeaponVelocity else 3.0

        return (baseArrowDamage * safeVelocity + bonusItemAttack * 0.5) * arrowDamageMult * projDamageMult
    }

    fun rollServerBallSave(
        level: ServerLevel,
        weapon: ItemStack,
        ballStack: ItemStack,
    ): Boolean {
        val ballItem = ballStack.item as? com.cobblemon.mod.common.item.PokeBallItem ?: return false
        if (ballStack.`is`(LauncherTags.NEVER_SAVE_BALLS)) {
            return false
        }
        if (ballItem.pokeBall.catchRateModifier.isGuaranteed() && !CommonConfig.allowSavingGuaranteedBalls.get()) {
            return false
        }

        val useBasicProbe =
            ballStack.`is`(LauncherTags.BASIC_BALLS) || CommonConfig.infinitySavesSpecialBalls.get()
        val probeAmmo = if (useBasicProbe) Items.ARROW.defaultInstance else Items.TIPPED_ARROW.defaultInstance
        val consumedCount =
            Guard.runOrDefault("WeaponStatResolver.processAmmoUse", 1) {
                EnchantmentHelper.processAmmoUse(level, weapon, probeAmmo, 1)
            }
        if (consumedCount > 0) {
            return false
        }

        val perZeroTrialChance =
            BallisticsMath.computeBallSaveChance(
                arrowSaveProbability = 1.0,
                divisor = CommonConfig.ammoSaveDivisor.get(),
                maxSaveChance = CommonConfig.maxBallSaveChance.get(),
            )
        return perZeroTrialChance > 0.0 && level.random.nextDouble() < perZeroTrialChance
    }

    fun buildTooltipPreview(
        level: Level?,
        holder: LivingEntity?,
        weapon: ItemStack,
        enchantmentLookup: HolderLookup.RegistryLookup<Enchantment>?,
    ): WeaponTooltipPreview {
        val nominalWeaponVel = if (weapon.item is CrossbowItem) 3.15 else 3.0
        val arrowVelMult = holder?.let { readOptionalAttribute(it, APOTHIC_ARROW_VELOCITY, 1.0) } ?: 1.0
        val drawSpeedMult = holder?.let { readOptionalAttribute(it, APOTHIC_DRAW_SPEED, 1.0) } ?: 1.0
        val chargeRatio =
            if (weapon.item is CrossbowItem && holder != null) {
                val secs = EnchantmentHelper.modifyCrossbowChargingTime(weapon, holder, 1.25f).toDouble()
                BallisticsMath.computeCrossbowChargeSpeedRatio(secs)
            } else {
                1.0
            }

        val fullSpeed =
            BallisticsMath.computeBallVelocity(
                rawWeaponVelocity = nominalWeaponVel,
                arrowVelocityMultiplier = arrowVelMult,
                drawSpeedMultiplier = drawSpeedMult,
                crossbowChargeRatio = chargeRatio,
                pokeBallThrowPower = BallisticsMath.STANDARD_POKEBALL_THROW_POWER,
                params = velocityParameters(),
            )

        val powerLevel = getEnchantmentLevel(weapon, enchantmentLookup, Enchantments.POWER.location())
        val multishotLevel = getEnchantmentLevel(weapon, enchantmentLookup, Enchantments.MULTISHOT.location())
        val infinityLevel = getEnchantmentLevel(weapon, enchantmentLookup, Enchantments.INFINITY.location())
        val endlessLevel = getEnchantmentLevel(weapon, enchantmentLookup, ENDLESS_QUIVER_ID)

        val baseArrowDamage =
            if (level != null && holder != null) {
                Guard.runOrDefault("WeaponStatResolver.previewCustomArrow", 2.0) {
                    val probe = Items.ARROW.defaultInstance
                    val dummy = Arrow(level, holder, probe, weapon)
                    val customized = (weapon.item as? ProjectileWeaponItem)?.customArrow(dummy, probe, weapon) ?: dummy
                    customized.baseDamage
                }
            } else {
                2.0
            }
        val powerBonus = if (powerLevel > 0) 0.5 * powerLevel else 0.0
        val arrowDmgMult = holder?.let { readOptionalAttribute(it, APOTHIC_ARROW_DAMAGE, 1.0) } ?: 1.0
        val projDmgMult = holder?.let { readOptionalAttribute(it, APOTHIC_PROJ_DAMAGE, 1.0) } ?: 1.0
        val bonusAttack = readExplicitWeaponAttackBonus(weapon)
        val estimatedDamage =
            ((baseArrowDamage + powerBonus) * nominalWeaponVel + bonusAttack * 0.5) * arrowDmgMult * projDmgMult

        val catchMult = BallisticsMath.computeDamageCatchMultiplier(estimatedDamage, catchRateParameters())

        val basicArrowSave = if (infinityLevel > 0 || endlessLevel > 0) 1.0 else 0.0
        val specialArrowSave =
            if (endlessLevel > 0 || (infinityLevel > 0 && CommonConfig.infinitySavesSpecialBalls.get())) 1.0 else 0.0
        val divisor = CommonConfig.ammoSaveDivisor.get()
        val maxSave = CommonConfig.maxBallSaveChance.get()

        return WeaponTooltipPreview(
            velocityMultiplierVsThrow = fullSpeed / BallisticsMath.STANDARD_POKEBALL_THROW_POWER,
            fullDrawBallSpeed = fullSpeed,
            fullDrawCatchMultiplier = catchMult,
            basicBallSaveChance = BallisticsMath.computeBallSaveChance(basicArrowSave, divisor, maxSave),
            specialBallSaveChance = BallisticsMath.computeBallSaveChance(specialArrowSave, divisor, maxSave),
            stabilizedByMultishot = multishotLevel > 0,
        )
    }

    private fun readOptionalAttribute(
        entity: LivingEntity,
        attributeId: ResourceLocation,
        defaultValue: Double,
    ): Double {
        val holder = BuiltInRegistries.ATTRIBUTE.getHolder(attributeId).orElse(null) ?: return defaultValue
        val instance = entity.getAttribute(holder) ?: return defaultValue
        val value = instance.value
        return if (value.isFinite() && value > 0.0) value else defaultValue
    }

    private fun readExplicitWeaponAttackBonus(weapon: ItemStack): Double {
        val modifiers = weapon.get(DataComponents.ATTRIBUTE_MODIFIERS) ?: return 0.0
        var flatBonus = 0.0
        for (entry in modifiers.modifiers()) {
            if (entry.attribute() == Attributes.ATTACK_DAMAGE && entry.slot().test(EquipmentSlot.MAINHAND)) {
                if (entry.modifier().operation == AttributeModifier.Operation.ADD_VALUE) {
                    flatBonus += entry.modifier().amount
                }
            }
        }
        return flatBonus.coerceAtLeast(0.0)
    }

    private fun getEnchantmentLevel(
        weapon: ItemStack,
        lookup: HolderLookup.RegistryLookup<Enchantment>?,
        enchantmentId: ResourceLocation,
    ): Int {
        if (lookup != null) {
            val key = net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT, enchantmentId)
            val holder = lookup.get(key).orElse(null)
            if (holder != null) {
                return weapon.getEnchantmentLevel(holder)
            }
        }
        val stored = weapon.get(DataComponents.ENCHANTMENTS) ?: return 0
        for (entry in stored.entrySet()) {
            if (entry.key.unwrapKey().map { it.location() == enchantmentId }.orElse(false)) {
                return entry.intValue
            }
        }
        return 0
    }
}
