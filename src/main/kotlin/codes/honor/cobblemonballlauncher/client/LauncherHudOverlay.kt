package codes.honor.cobblemonballlauncher.client

import codes.honor.cobblemonballlauncher.Guard
import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.config.ClientConfig
import com.cobblemon.mod.common.item.PokeBallItem
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack

object LauncherHudOverlay {
    fun render(guiGraphics: GuiGraphics, deltaTracker: DeltaTracker) {
        if (!ClientConfig.SPEC.isLoaded || !ClientConfig.showHudAmmoIndicator.get()) {
            return
        }
        val mc = Minecraft.getInstance()
        if (mc.options.hideGui) {
            return
        }
        val player = mc.player ?: return
        if (player.isSpectator) {
            return
        }

        val weapon = player.mainHandItem
        if (!BallAmmoHooks.isLauncherWeapon(weapon)) {
            return
        }

        Guard.run("LauncherHudOverlay.render") {
            val previewAmmo = resolveDisplayProjectile(player, weapon)
            if (previewAmmo.isEmpty) {
                return@run
            }

            val x = mc.window.guiScaledWidth / 2 + ClientConfig.hudOffsetX.get()
            val y = mc.window.guiScaledHeight - 19 - ClientConfig.hudOffsetY.get()

            val isBall = previewAmmo.item is PokeBallItem
            val borderColor = if (isBall) 0x88CC3333.toInt() else 0x66000000
            guiGraphics.fill(x - 2, y - 2, x + 18, y + 18, borderColor)

            val isChargedCrossbow = weapon.item is CrossbowItem && CrossbowItem.isCharged(weapon)
            val totalCount =
                when {
                    isChargedCrossbow -> 1
                    isBall -> player.offhandItem.count
                    else -> countMatchingInventoryAmmo(player, previewAmmo)
                }
            val label =
                when {
                    player.abilities.instabuild && !isChargedCrossbow -> "∞"
                    totalCount > 999 -> "999+"
                    totalCount > 1 -> totalCount.toString()
                    else -> null
                }

            guiGraphics.renderItem(previewAmmo, x, y)
            guiGraphics.renderItemDecorations(mc.font, previewAmmo, x, y, label)

            if (isBall) {
                val badgeText = if (isChargedCrossbow) "LOADED" else "BALL"
                val pose = guiGraphics.pose()
                pose.pushPose()
                pose.translate(x.toFloat(), (y - 7).toFloat(), 200.0f)
                pose.scale(0.65f, 0.65f, 1.0f)
                guiGraphics.drawString(mc.font, badgeText, 0, 0, 0xFFFF6666.toInt(), true)
                pose.popPose()
            }
        }
    }

    private fun resolveDisplayProjectile(player: Player, weapon: ItemStack): ItemStack {
        if (weapon.item is CrossbowItem) {
            val charged = weapon.get(DataComponents.CHARGED_PROJECTILES)
            val firstCharged = charged?.items?.firstOrNull()
            if (firstCharged != null && !firstCharged.isEmpty) {
                return firstCharged
            }
        }
        return player.getProjectile(weapon)
    }

    private fun countMatchingInventoryAmmo(player: Player, sample: ItemStack): Int {
        var sum = 0
        for (slot in 0 until player.inventory.containerSize) {
            val s = player.inventory.getItem(slot)
            if (!s.isEmpty && ItemStack.isSameItemSameComponents(s, sample)) {
                sum += s.count
            }
        }
        return sum.coerceAtLeast(sample.count)
    }
}
