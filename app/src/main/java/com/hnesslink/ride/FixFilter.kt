package com.hnesslink.ride

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** One satellite fix. [timeMs] is time since boot, so clock changes cannot reorder fixes. */
data class GpsFix(
    val latitude: Double,
    val longitude: Double,
    val timeMs: Long,
    val accuracyM: Float?,
    val speedMps: Float?,
)

fun metersBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * 6_371_000.0 * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

/** Decides which GPS fixes belong on a track. Feed it satellite fixes only, never Wi-Fi or cell ones. */
class FixFilter {
    enum class Verdict { MOVED, STILL, REJECTED }

    private var last: GpsFix? = null
    private var jumps = 0

    /** Metres added by the most recent MOVED fix. */
    var stepMeters = 0.0
        private set

    fun reset() {
        last = null
        jumps = 0
        stepMeters = 0.0
    }

    fun check(fix: GpsFix): Verdict {
        stepMeters = 0.0
        val accuracy = fix.accuracyM ?: return Verdict.REJECTED
        if (accuracy > MAX_ACCURACY_M) return Verdict.REJECTED
        val previous = last
        if (previous == null) {
            last = fix
            return Verdict.MOVED
        }
        val seconds = (fix.timeMs - previous.timeMs) / 1000.0
        if (seconds <= 0.0) return Verdict.REJECTED
        val step = metersBetween(previous.latitude, previous.longitude, fix.latitude, fix.longitude)
        // Several "jumps" in a row mean the old point was the wrong one.
        if (step > MAX_SPEED_MPS * seconds + accuracy && ++jumps < MAX_JUMPS) return Verdict.REJECTED
        jumps = 0
        val speed = fix.speedMps ?: (step / seconds).toFloat()
        // A parked bike's position drifts; hold the point until it clearly leaves.
        if (speed < STILL_MPS && step < maxOf(accuracy, STILL_RADIUS_M)) return Verdict.STILL
        last = fix
        stepMeters = step
        return Verdict.MOVED
    }

    companion object {
        const val MAX_ACCURACY_M = 25f
        const val MAX_SPEED_MPS = 60.0
        const val STILL_MPS = 0.8f
        const val STILL_RADIUS_M = 8f
        const val MAX_JUMPS = 3
    }
}
