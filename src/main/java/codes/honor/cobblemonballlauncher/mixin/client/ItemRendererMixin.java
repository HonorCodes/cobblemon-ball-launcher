package codes.honor.cobblemonballlauncher.mixin.client;

import codes.honor.cobblemonballlauncher.client.WeaponBallDrawRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemRenderer.class, priority = 1100)
public abstract class ItemRendererMixin {
    @Inject(
            method = "getModel(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)Lnet/minecraft/client/resources/model/BakedModel;",
            at = @At("RETURN"),
            cancellable = true)
    private void cobblemonBallLauncher$resolveWeaponDrawModel(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            int seed,
            CallbackInfoReturnable<BakedModel> cir) {
        BakedModel original = cir.getReturnValue();
        if (original == null) {
            return;
        }
        BakedModel replacement =
                WeaponBallDrawRenderer.INSTANCE.resolveWeaponModelAndQueueBall(
                        (ItemRenderer) (Object) this, stack, level, entity, original);
        if (replacement != original) {
            cir.setReturnValue(replacement);
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At("TAIL"))
    private void cobblemonBallLauncher$renderQueuedBallOverlay(
            ItemStack stack,
            ItemDisplayContext displayContext,
            boolean leftHand,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int combinedLight,
            int combinedOverlay,
            BakedModel model,
            CallbackInfo ci) {
        WeaponBallDrawRenderer.INSTANCE.renderQueuedBallOverlay(
                (ItemRenderer) (Object) this,
                stack,
                displayContext,
                leftHand,
                poseStack,
                buffer,
                combinedLight,
                combinedOverlay,
                model);
    }
}
