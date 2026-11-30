package codes.honor.cobblemonballlauncher.client

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.config.ClientConfig
import codes.honor.cobblemonballlauncher.id
import com.cobblemon.mod.common.item.PokeBallItem
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.ModelResourceLocation
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.neoforged.neoforge.client.ClientHooks
import net.neoforged.neoforge.client.event.ModelEvent

object WeaponBallDrawRenderer {
    val BOW_PULL_MODELS: Array<ModelResourceLocation> =
        arrayOf(
            ModelResourceLocation.standalone(id("item/bow_ball_pulling_0")),
            ModelResourceLocation.standalone(id("item/bow_ball_pulling_1")),
            ModelResourceLocation.standalone(id("item/bow_ball_pulling_2")),
        )

    val CROSSBOW_CHARGED_MODEL: ModelResourceLocation =
        ModelResourceLocation.standalone(id("item/crossbow_ball_charged"))

    private data class PendingBallOverlay(
        val weaponStack: ItemStack,
        val ballStack: ItemStack,
        val centerX: Float,
        val centerY: Float,
        val scale: Float,
    )

    private val pendingOverlay = ThreadLocal<PendingBallOverlay?>()
    private val renderingOverlay = ThreadLocal.withInitial { false }

    fun onRegisterAdditionalModels(event: ModelEvent.RegisterAdditional) {
        for (model in BOW_PULL_MODELS) {
            event.register(model)
        }
        event.register(CROSSBOW_CHARGED_MODEL)
    }

    fun resolveWeaponModelAndQueueBall(
        itemRenderer: ItemRenderer,
        weaponStack: ItemStack,
        level: Level?,
        entity: LivingEntity?,
        originalModel: BakedModel,
    ): BakedModel {
        if (renderingOverlay.get()) return originalModel
        pendingOverlay.remove()

        if (!isDrawVisualEnabled() || weaponStack.isEmpty || !BallAmmoHooks.isLauncherWeapon(weaponStack)) {
            return originalModel
        }

        val chargedBall = findChargedCrossbowBall(weaponStack)
        if (chargedBall != null) {
            pendingOverlay.set(
                PendingBallOverlay(
                    weaponStack = weaponStack,
                    ballStack = chargedBall.copyWithCount(1),
                    centerX = 5.2f,
                    centerY = 5.2f,
                    scale = 0.50f,
                ),
            )
            if (weaponStack.`is`(Items.CROSSBOW)) {
                return lookupStandaloneOrFallback(itemRenderer, CROSSBOW_CHARGED_MODEL, originalModel)
            }
            return originalModel
        }

        if (entity == null || !entity.isUsingItem) return originalModel
        val activeUseItem = entity.useItem
        if (activeUseItem !== weaponStack && !ItemStack.isSameItemSameComponents(activeUseItem, weaponStack)) {
            return originalModel
        }
        if (entity.mainHandItem !== weaponStack && !ItemStack.isSameItemSameComponents(entity.mainHandItem, weaponStack)) {
            return originalModel
        }

        val offhand = entity.offhandItem
        if (!BallAmmoHooks.isValidBallAmmo(offhand)) return originalModel

        if (weaponStack.item is CrossbowItem) {
            val chargeDuration = CrossbowItem.getChargeDuration(weaponStack, entity).coerceAtLeast(1)
            val elapsed = (weaponStack.getUseDuration(entity) - entity.useItemRemainingTicks).coerceAtLeast(0)
            val pull = (elapsed.toFloat() / chargeDuration.toFloat()).coerceIn(0f, 1f)
            pendingOverlay.set(
                PendingBallOverlay(
                    weaponStack = weaponStack,
                    ballStack = offhand.copyWithCount(1),
                    centerX = 4.6f + pull * 0.8f,
                    centerY = 4.6f + pull * 0.8f,
                    scale = 0.48f,
                ),
            )
            return originalModel
        }

        val elapsed = (weaponStack.getUseDuration(entity) - entity.useItemRemainingTicks).coerceAtLeast(0)
        val pull = (elapsed.toFloat() / 20.0f).coerceIn(0f, 1f)
        pendingOverlay.set(
            PendingBallOverlay(
                weaponStack = weaponStack,
                ballStack = offhand.copyWithCount(1),
                centerX = 7.8f + pull * 2.7f,
                centerY = 7.3f + pull * 2.7f,
                scale = 0.50f,
            ),
        )

        if (weaponStack.`is`(Items.BOW)) {
            val stage =
                when {
                    pull >= 0.90f -> 2
                    pull >= 0.65f -> 1
                    else -> 0
                }
            return lookupStandaloneOrFallback(itemRenderer, BOW_PULL_MODELS[stage], originalModel)
        }
        return originalModel
    }

    fun renderQueuedBallOverlay(
        itemRenderer: ItemRenderer,
        weaponStack: ItemStack,
        displayContext: ItemDisplayContext,
        leftHand: Boolean,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        combinedLight: Int,
        combinedOverlay: Int,
        weaponModel: BakedModel,
    ) {
        if (renderingOverlay.get()) return
        val overlay = consumeMatchingOverlay(weaponStack) ?: return
        val ballModel = resolveBall2dModel(itemRenderer, overlay.ballStack)

        renderingOverlay.set(true)
        poseStack.pushPose()
        try {
            ClientHooks.handleCameraTransforms(poseStack, weaponModel, displayContext, leftHand)
            poseStack.translate(-0.5f, -0.5f, -0.5f)
            poseStack.translate(
                overlay.centerX / 16.0f,
                (16.0f - overlay.centerY) / 16.0f,
                0.5f,
            )
            poseStack.scale(overlay.scale, overlay.scale, 1.35f)
            poseStack.translate(-0.5f, -0.5f, -0.5f)

            for (pass in ballModel.getRenderPasses(overlay.ballStack, true)) {
                for (renderType in pass.getRenderTypes(overlay.ballStack, true)) {
                    val consumer =
                        ItemRenderer.getFoilBufferDirect(
                            buffer,
                            renderType,
                            true,
                            overlay.ballStack.hasFoil(),
                        )
                    itemRenderer.renderModelLists(
                        pass,
                        overlay.ballStack,
                        combinedLight,
                        combinedOverlay,
                        poseStack,
                        consumer,
                    )
                }
            }
        } finally {
            poseStack.popPose()
            renderingOverlay.set(false)
        }
    }

    private fun consumeMatchingOverlay(weaponStack: ItemStack): PendingBallOverlay? {
        val queued = pendingOverlay.get()
        pendingOverlay.remove()
        if (queued != null && queued.weaponStack === weaponStack) {
            return queued
        }
        if (!isDrawVisualEnabled() || weaponStack.isEmpty) return null
        val chargedBall = findChargedCrossbowBall(weaponStack) ?: return null
        return PendingBallOverlay(
            weaponStack = weaponStack,
            ballStack = chargedBall.copyWithCount(1),
            centerX = 5.2f,
            centerY = 5.2f,
            scale = 0.50f,
        )
    }

    private fun findChargedCrossbowBall(weaponStack: ItemStack): ItemStack? {
        if (weaponStack.item !is CrossbowItem || !CrossbowItem.isCharged(weaponStack)) return null
        val charged = weaponStack.get(DataComponents.CHARGED_PROJECTILES) ?: return null
        return charged.items.firstOrNull { BallAmmoHooks.isValidBallAmmo(it) }
    }

    private fun resolveBall2dModel(itemRenderer: ItemRenderer, ballStack: ItemStack): BakedModel {
        val modelManager = itemRenderer.itemModelShaper.modelManager
        val missing = modelManager.missingModel
        val item = ballStack.item
        if (item is PokeBallItem) {
            val mrl = ModelResourceLocation.inventory(item.pokeBall.model2d)
            val model2d = modelManager.getModel(mrl)
            if (model2d !== missing) {
                return model2d
            }
        }
        return itemRenderer.itemModelShaper.getItemModel(ballStack)
    }

    private fun lookupStandaloneOrFallback(itemRenderer: ItemRenderer, location: ModelResourceLocation, fallback: BakedModel): BakedModel {
        val modelManager = itemRenderer.itemModelShaper.modelManager
        val baked = modelManager.getModel(location)
        return if (baked !== modelManager.missingModel) baked else fallback
    }

    private fun isDrawVisualEnabled(): Boolean = runCatching { ClientConfig.renderBallInWeaponDraw.get() }.getOrDefault(true)
}
