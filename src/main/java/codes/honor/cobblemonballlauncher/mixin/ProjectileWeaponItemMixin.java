package codes.honor.cobblemonballlauncher.mixin;

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks;
import codes.honor.cobblemonballlauncher.ballistics.BallLauncherHooks;
import com.cobblemon.mod.common.item.PokeBallItem;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {

    @Inject(
        method = "getSupportedHeldProjectiles(Lnet/minecraft/world/item/ItemStack;)Ljava/util/function/Predicate;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void cobblemonBallLauncher$wrapHeldProjectiles(
        ItemStack stack,
        CallbackInfoReturnable<Predicate<ItemStack>> cir
    ) {
        cir.setReturnValue(BallAmmoHooks.INSTANCE.wrapHeldPredicate(stack, cir.getReturnValue()));
    }

    @Inject(
        method = "getAllSupportedProjectiles(Lnet/minecraft/world/item/ItemStack;)Ljava/util/function/Predicate;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void cobblemonBallLauncher$wrapAllProjectiles(
        ItemStack stack,
        CallbackInfoReturnable<Predicate<ItemStack>> cir
    ) {
        cir.setReturnValue(BallAmmoHooks.INSTANCE.wrapInventoryPredicate(stack, cir.getReturnValue()));
    }

    @Inject(
        method = "draw",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void cobblemonBallLauncher$drawPokeBall(
        ItemStack weapon,
        ItemStack ammo,
        LivingEntity shooter,
        CallbackInfoReturnable<List<ItemStack>> cir
    ) {
        if (!ammo.isEmpty() && ammo.getItem() instanceof PokeBallItem && BallAmmoHooks.INSTANCE.isLauncherWeapon(weapon)) {
            cir.setReturnValue(BallAmmoHooks.INSTANCE.drawBallAmmo(weapon, ammo, shooter));
        }
    }

    @Inject(
        method = "createProjectile",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cobblemonBallLauncher$createPokeBallProjectile(
        Level level,
        LivingEntity shooter,
        ItemStack weapon,
        ItemStack ammo,
        boolean isCrit,
        CallbackInfoReturnable<Projectile> cir
    ) {
        if (!ammo.isEmpty() && ammo.getItem() instanceof PokeBallItem && BallAmmoHooks.INSTANCE.isLauncherWeapon(weapon)) {
            Projectile created = BallLauncherHooks.INSTANCE.createLaunchedBallProjectile(level, shooter, weapon, ammo);
            if (created != null) {
                cir.setReturnValue(created);
            }
        }
    }
}
