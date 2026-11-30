package codes.honor.cobblemonballlauncher.advancement

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.advancements.critereon.ContextAwarePredicate
import net.minecraft.advancements.critereon.EntityPredicate
import net.minecraft.advancements.critereon.SimpleCriterionTrigger
import net.minecraft.server.level.ServerPlayer
import java.util.Optional

class LaunchedCaptureTrigger : SimpleCriterionTrigger<LaunchedCaptureTrigger.TriggerInstance>() {
    override fun codec(): Codec<TriggerInstance> = TriggerInstance.CODEC

    fun trigger(
        player: ServerPlayer,
        shotDistance: Double,
        totalMultiplier: Double,
        ammoSavedByRoll: Boolean,
    ) {
        trigger(player) { instance ->
            instance.matches(shotDistance, totalMultiplier, ammoSavedByRoll)
        }
    }

    data class TriggerInstance(
        private val playerPredicate: Optional<ContextAwarePredicate>,
        val minDistance: Optional<Double>,
        val minMultiplier: Optional<Double>,
        val requireAmmoSaved: Optional<Boolean>,
    ) : SimpleCriterionTrigger.SimpleInstance {
        override fun player(): Optional<ContextAwarePredicate> = playerPredicate

        fun matches(
            shotDistance: Double,
            totalMultiplier: Double,
            ammoSavedByRoll: Boolean,
        ): Boolean {
            if (minDistance.isPresent && shotDistance < minDistance.get()) {
                return false
            }
            if (minMultiplier.isPresent && totalMultiplier < minMultiplier.get()) {
                return false
            }
            if (requireAmmoSaved.isPresent && requireAmmoSaved.get() != ammoSavedByRoll) {
                return false
            }
            return true
        }

        companion object {
            val CODEC: Codec<TriggerInstance> by lazy {
                RecordCodecBuilder.create { instance ->
                    instance
                        .group(
                            EntityPredicate.ADVANCEMENT_CODEC
                                .optionalFieldOf("player")
                                .forGetter(TriggerInstance::player),
                            Codec.DOUBLE
                                .optionalFieldOf("min_distance")
                                .forGetter(TriggerInstance::minDistance),
                            Codec.DOUBLE
                                .optionalFieldOf("min_multiplier")
                                .forGetter(TriggerInstance::minMultiplier),
                            Codec.BOOL
                                .optionalFieldOf("require_ammo_saved")
                                .forGetter(TriggerInstance::requireAmmoSaved),
                        ).apply(instance, ::TriggerInstance)
                }
            }
        }
    }
}
