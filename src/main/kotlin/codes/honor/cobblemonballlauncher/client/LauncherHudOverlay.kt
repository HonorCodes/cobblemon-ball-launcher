package codes.honor.cobblemonballlauncher.client

import codes.honor.cobblemonballlauncher.Guard
import codes.honor.cobblemonballlauncher.ammo.AmmoMode
import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks
import codes.honor.cobblemonballlauncher.config.ClientConfig
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack

object LauncherHudOverlay {
    fun render(
        guiGraphics: GuiGraphics,
        deltaTracker: DeltaTracker,
    ) {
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

        val weapon = resolveHeldLauncher(player) ?: return
        Guard.run("LauncherHudOverlay.render") {
            val previewAmmo = resolveDisplayProjectile(player, weapon)
            val mode = BallAmmoHooks.getPlayerAmmoMode(player)
            if (previewAmmo.isEmpty && mode == AmmoMode.AUTO) {
                return@run
            }

            val x = mc.window.guiScaledWidth / 2 + ClientConfig.hudOffsetX.get()
            val y = mc.window.guiScaledHeight - 19 - ClientConfig.hudOffsetY.get()

            guiGraphics.fill(x - 2, y - 2, x + 18, y + 18, 0x66000000)

            if (!previewAmmo.isEmpty) {
                val totalCount =
                    if (CrossbowItem.isCharged(weapon)) {
                        1
                    } else {
                        countMatchingAmmo(player, previewAmmo)
                    }
                val label =
                    when {
                        player.abilities.instabuild && !CrossbowItem.isCharged(weapon) -> "∞"
                        totalCount > 999 -> "999+"
                        totalCount > 1 -> totalCount.toString()
                        else -> null
                    }
                guiGraphics.renderItem(previewAmmo, x, y)
                guiGraphics.renderItemDecorations(mc.font, previewAmmo, x, y, label)
            }

            if (mode != AmmoMode.AUTO) {
                val badgeText = if (mode == AmmoMode.BALLS_ONLY) "BALL" else "ARR"
                val badgeColor = if (mode == AmmoMode.BALLS_ONLY) 0xFFFF5555.toInt() else 0xFFFFDD55.toInt()
                val pose = guiGraphics.pose()
                pose.pushPose()
                pose.translate((x + 1).toFloat(), (y - 7).toFloat(), 200.0f)
                pose.scale(0.65f, 0.65f, 1.0f)
                guiGraphics.drawString(mc.font, badgeText, 0, 0, badgeColor, true)
                pose.popPose()
            }
        }
    }

    private fun resolveHeldLauncher(player: Player): ItemStack? {
        val main = player.mainHandItem
        if (BallAmmoHooks.isLauncherWeapon(main)) {
            return main
        }
        val off = player.offhandItem
        if (BallAmmoHooks.isLauncherWeapon(off)) {
            return off
        }
        return null
    }

    private fun resolveDisplayProjectile(
        player: Player,
        weapon: ItemStack,
    ): ItemStack {
        if (weapon.item is CrossbowItem) {
            val charged = weapon.get(DataComponents.CHARGED_PROJECTILES)
            val firstCharged = charged?.items?.firstOrNull()
            if (firstCharged != null && !firstCharged.isEmpty) {
                return firstCharged
            }
        }
        return player.getProjectile(weapon)
    }

    private fun countMatchingAmmo(
        player: Player,
        sample: ItemStack,
    ): Int {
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
