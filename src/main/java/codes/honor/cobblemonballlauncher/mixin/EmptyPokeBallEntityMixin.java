package codes.honor.cobblemonballlauncher.mixin;

import codes.honor.cobblemonballlauncher.ballistics.LaunchedBallTracker;
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EmptyPokeBallEntity.class)
public abstract class EmptyPokeBallEntityMixin extends ThrowableItemProjectile {

    protected EmptyPokeBallEntityMixin(EntityType<? extends ThrowableItemProjectile> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    @Nullable
    public ItemEntity spawnAtLocation(ItemStack stack, float offsetY) {
        EmptyPokeBallEntity self = (EmptyPokeBallEntity) (Object) this;
        if (LaunchedBallTracker.INSTANCE.isNonRecoverable(self)) {
            return null;
        }
        return super.spawnAtLocation(stack, offsetY);
    }
}
