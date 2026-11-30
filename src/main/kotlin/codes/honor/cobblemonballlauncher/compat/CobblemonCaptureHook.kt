package codes.honor.cobblemonballlauncher.compat

import codes.honor.cobblemonballlauncher.Guard
import codes.honor.cobblemonballlauncher.advancement.LauncherCriteria
import codes.honor.cobblemonballlauncher.ballistics.BallisticsMath
import codes.honor.cobblemonballlauncher.ballistics.LaunchedBallTracker
import codes.honor.cobblemonballlauncher.ballistics.WeaponStatResolver
import com.cobblemon.mod.common.api.Priority
import com.cobblemon.mod.common.api.events.CobblemonEvents
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity
import net.minecraft.server.level.ServerPlayer
import java.util.Collections
import java.util.UUID

object CobblemonCaptureHook {
    private data class CaptureAttemptSnapshot(
        val shotDistance: Double,
        val totalMultiplier: Double,
        val ammoSavedByRoll: Boolean,
    )

    private val recentCapturedPokemon: MutableMap<UUID, CaptureAttemptSnapshot> =
        Collections.synchronizedMap(
            object : LinkedHashMap<UUID, CaptureAttemptSnapshot>(128, 0.75f, true) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<UUID, CaptureAttemptSnapshot>?,
                ): Boolean = size > 512
            },
        )

    fun register() {
        CobblemonEvents.THROWN_POKEBALL_HIT.subscribe(Priority.LOWEST) { event ->
            if (!event.isCanceled) {
                recordHitSnapshot(event.pokeBall, event.pokemon.pokemon.uuid, event.pokemon.position())
            }
        }

        CobblemonEvents.POKEMON_CATCH_RATE.subscribe(Priority.NORMAL) { event ->
            Guard.run("CobblemonCaptureHook.onCatchRate") {
                val record = LaunchedBallTracker.readRecord(event.pokeBallEntity) ?: return@run
                val currentRate = event.catchRate
                if (!currentRate.isFinite() || currentRate <= 0.0f) {
                    return@run
                }

                val params = WeaponStatResolver.catchRateParameters()
                val distance = record.launchOrigin.distanceTo(event.pokemonEntity.position())
                val longshotMult = BallisticsMath.computeLongshotMultiplier(distance, params)
                val finalMult = BallisticsMath.combineCatchMultipliers(record.baseCatchMultiplier, longshotMult, params)

                val scaledRate = (currentRate.toDouble() * finalMult).toFloat()
                if (scaledRate.isFinite() && scaledRate > 0.0f) {
                    event.catchRate = scaledRate
                }

                recentCapturedPokemon[event.pokemonEntity.pokemon.uuid] =
                    CaptureAttemptSnapshot(
                        shotDistance = distance,
                        totalMultiplier = finalMult,
                        ammoSavedByRoll = record.ammoSavedByRoll,
                    )
            }
        }

        CobblemonEvents.POKEMON_CAPTURED.subscribe(Priority.NORMAL) { event ->
            Guard.run("CobblemonCaptureHook.onCaptured") {
                val snapshot = recentCapturedPokemon.remove(event.pokemon.uuid) ?: return@run
                val player = event.player as? ServerPlayer ?: return@run
                LauncherCriteria.LAUNCHED_CAPTURE.get().trigger(
                    player,
                    snapshot.shotDistance,
                    snapshot.totalMultiplier,
                    snapshot.ammoSavedByRoll,
                )
            }
        }
    }

    private fun recordHitSnapshot(
        ballEntity: EmptyPokeBallEntity,
        pokemonUuid: UUID,
        hitPos: net.minecraft.world.phys.Vec3,
    ) {
        val record = LaunchedBallTracker.readRecord(ballEntity) ?: return
        val params = WeaponStatResolver.catchRateParameters()
        val distance = record.launchOrigin.distanceTo(hitPos)
        val longshotMult = BallisticsMath.computeLongshotMultiplier(distance, params)
        val finalMult = BallisticsMath.combineCatchMultipliers(record.baseCatchMultiplier, longshotMult, params)
        recentCapturedPokemon[pokemonUuid] =
            CaptureAttemptSnapshot(
                shotDistance = distance,
                totalMultiplier = finalMult,
                ammoSavedByRoll = record.ammoSavedByRoll,
            )
    }
}
