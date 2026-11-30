package codes.honor.cobblemonballlauncher.mixin;

import codes.honor.cobblemonballlauncher.ammo.BallAmmoHooks;
import com.cobblemon.mod.common.item.PokeBallItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PokeBallItem.class)
public abstract class PokeBallItemMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void cobblemonBallLauncher$preventOffhandThrowWithRangedWeapon(
        Level world,
        Player player,
        InteractionHand usedHand,
        CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir
    ) {
        if (usedHand == InteractionHand.OFF_HAND && BallAmmoHooks.INSTANCE.shouldBlockOffhandBallThrow(player)) {
            cir.setReturnValue(InteractionResultHolder.fail(player.getItemInHand(usedHand)));
        }
    }
}
