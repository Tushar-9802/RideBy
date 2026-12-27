package com.hnesslink

import com.hnesslink.ride.FixFilter
import com.hnesslink.ride.FixFilter.Verdict
import com.hnesslink.ride.GpsFix
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class FixFilterTest {
    private val filter = FixFilter()

    /** A fix [x] metres east and [y] metres north of an arbitrary origin near the equator. */
    private fun fix(x: Double, y: Double, second: Double, accuracy: Float? = 5f, speed: Float? = 8f) =
        GpsFix(y / 111_194.93, x / 111_194.93, (second * 1000).toLong(), accuracy, speed)

    @Test
    fun roundaboutKeepsItsShapeAndLength() {
        val radius = 15.0
        var total = 0.0
        for (s in 0..12) {
            val a = s * 8.0 / radius
            assertEquals(Verdict.MOVED, filter.check(fix(radius * cos(a), radius * sin(a), s.toDouble())))
            total += filter.stepMeters
        }
        assertEquals(96.0, total, 2.0)
        assertEquals(true, total < 2 * PI * radius * 1.05)
    }

    @Test
    fun roughFixesAreRejected() {
        assertEquals(Verdict.REJECTED, filter.check(fix(0.0, 0.0, 0.0, accuracy = 60f)))
        assertEquals(Verdict.REJECTED, filter.check(fix(0.0, 0.0, 1.0, accuracy = null)))
    }

    @Test
    fun outOfOrderFixIsRejected() {
        filter.check(fix(0.0, 0.0, 10.0))
        assertEquals(Verdict.REJECTED, filter.check(fix(5.0, 0.0, 9.5)))
    }

    @Test
    fun singleJumpIsRejectedAndTrackContinues() {
        filter.check(fix(0.0, 0.0, 0.0))
        assertEquals(Verdict.REJECTED, filter.check(fix(0.0, 300.0, 1.0)))
        assertEquals(Verdict.MOVED, filter.check(fix(16.0, 0.0, 2.0)))
        assertEquals(16.0, filter.stepMeters, 0.1)
    }

    @Test
    fun badFirstPointIsReplaced() {
        filter.check(fix(0.0, 900.0, 0.0))
        assertEquals(Verdict.REJECTED, filter.check(fix(0.0, 0.0, 1.0)))
        assertEquals(Verdict.REJECTED, filter.check(fix(8.0, 0.0, 2.0)))
        assertEquals(Verdict.MOVED, filter.check(fix(16.0, 0.0, 3.0)))
    }

    @Test
    fun parkedDriftAddsNothing() {
        filter.check(fix(0.0, 0.0, 0.0, speed = 0f))
        for (s in 1..30) {
            assertEquals(Verdict.STILL, filter.check(fix(if (s % 2 == 0) 4.0 else -4.0, 3.0, s.toDouble(), speed = 0.2f)))
        }
        assertEquals(Verdict.MOVED, filter.check(fix(10.0, 0.0, 31.0, speed = 3f)))
    }
}
