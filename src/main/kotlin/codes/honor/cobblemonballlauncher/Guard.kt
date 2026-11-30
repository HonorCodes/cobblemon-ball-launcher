package codes.honor.cobblemonballlauncher

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

object Guard {
    private val failureCounts = ConcurrentHashMap<String, AtomicLong>()

    inline fun run(
        context: String,
        block: () -> Unit,
    ) {
        try {
            block()
        } catch (t: Throwable) {
            recordFailure(context, t)
        }
    }

    inline fun <T> runOrDefault(
        context: String,
        defaultValue: T,
        block: () -> T,
    ): T =
        try {
            block()
        } catch (t: Throwable) {
            recordFailure(context, t)
            defaultValue
        }

    @PublishedApi
    internal fun recordFailure(
        context: String,
        throwable: Throwable,
    ) {
        val count = failureCounts.computeIfAbsent(context) { AtomicLong(0L) }.incrementAndGet()
        if (count == 1L || count % 1000L == 0L) {
            CobblemonBallLauncher.LOGGER.warn(
                "Guarded failure in {} (occurrence #{}): {}",
                context,
                count,
                throwable.toString(),
            )
        }
    }
}
