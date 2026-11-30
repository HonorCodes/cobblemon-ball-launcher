package codes.honor.cobblemonballlauncher.mixin;

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks;
import codes.honor.cobblemonballlauncher.ammo.PendingBowShot;
import codes.honor.cobblemonballlauncher.ballistics.BallLauncherHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "releaseUsing", at = @At("HEAD"))
    private void cobblemonBallLauncher$beforeReleaseUsing(
        Level level,
        LivingEntity livingEntity,
        int timeLeft,
        CallbackInfo ci
    ) {
        BallAmmoHooks.INSTANCE.clearPendingBowShot();
    }

    @Inject(method = "releaseUsing", at = @At("RETURN"))
    private void cobblemonBallLauncher$afterReleaseUsing(
        Level level,
        LivingEntity livingEntity,
        int timeLeft,
        CallbackInfo ci
    ) {
        PendingBowShot unfulfilled = BallAmmoHooks.INSTANCE.clearAndTakeUnfulfilledBowShot();
        if (unfulfilled != null) {
            BallLauncherHooks.INSTANCE.fireFallbackBowShot(level, livingEntity, timeLeft, unfulfilled);
        }
    }
}
