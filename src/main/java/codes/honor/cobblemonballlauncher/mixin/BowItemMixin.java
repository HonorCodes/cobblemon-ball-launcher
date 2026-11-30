package codes.honor.cobblemonballlauncher.mixin;

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks;
import java.util.function.Predicate;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BowItem.class)
public abstract class BowItemMixin {

    @Inject(
        method = "getAllSupportedProjectiles()Ljava/util/function/Predicate;",
        at = @At("RETURN"),
        cancellable = true
    )
    private void cobblemonBallLauncher$wrapLegacyBowPredicate(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        ItemStack defaultStack = ((Item) (Object) this).getDefaultInstance();
        cir.setReturnValue(BallAmmoHooks.INSTANCE.wrapInventoryPredicate(defaultStack, cir.getReturnValue()));
    }
}
