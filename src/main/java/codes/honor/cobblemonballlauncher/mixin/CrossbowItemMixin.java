package codes.honor.cobblemonballlauncher.mixin;

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks;
import codes.honor.cobblemonballlauncher.ballistics.BallLauncherHooks;
import com.cobblemon.mod.common.item.PokeBallItem;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CrossbowItem.class, priority = 1100)
public abstract class CrossbowItemMixin {

    @Inject(
        method = "getAllSupportedProjectiles()Ljava/util/function/Predicate;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void cobblemonBallLauncher$wrapLegacyCrossbowPredicate(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        ItemStack defaultStack = ((Item) (Object) this).getDefaultInstance();
        cir.setReturnValue(BallAmmoHooks.INSTANCE.wrapInventoryPredicate(defaultStack, cir.getReturnValue()));
    }

    @Inject(
        method = "getSupportedHeldProjectiles()Ljava/util/function/Predicate;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void cobblemonBallLauncher$wrapLegacyCrossbowHeldPredicate(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        ItemStack defaultStack = ((Item) (Object) this).getDefaultInstance();
        cir.setReturnValue(BallAmmoHooks.INSTANCE.wrapHeldPredicate(defaultStack, cir.getReturnValue()));
    }

    @Inject(
        method = "createProjectile",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cobblemonBallLauncher$createCrossbowPokeBall(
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

    @Inject(
        method = "use",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/CrossbowItem;performShooting(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;FFLnet/minecraft/world/entity/LivingEntity;)V",
            shift = At.Shift.AFTER
        )
    )
    private void cobblemonBallLauncher$postCrescendoReload(
        Level level,
        Player player,
        InteractionHand hand,
        CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
    ) {
        if (level instanceof ServerLevel serverLevel) {
            BallAmmoHooks.INSTANCE.postCrescendoShootReload(serverLevel, player, player.getItemInHand(hand));
        }
    }
}
