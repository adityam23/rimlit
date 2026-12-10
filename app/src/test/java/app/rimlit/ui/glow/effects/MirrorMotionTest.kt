package app.rimlit.ui.glow.effects

import org.junit.Test
import kotlin.test.assertEquals

class MirrorMotionTest {

    private val length = OUTLINE_LENGTH
    private val tail = BLADE_TAIL * length

    private fun wrap(distance: Float) = clockwiseArc(0f, distance, length)

    private fun assertBothHeadsReach(meet: Float, progress: Float, start: Float, run: Float) {
        assertEquals(meet, wrap(start + mirrorHead(progress, run, tail)), 0.5f)
        assertEquals(meet, wrap(start + mirrorHead(progress, run - length, tail)), 0.5f)
    }

    @Test
    fun mirrorBladesRunSymmetricallyAboutTheStart() {
        for (start in listOf(1_200f, 5_800f)) {
            val run = clockwiseArc(start, start + length / 2, length)
            assertEquals(length / 2, run, 0.5f)
            for (step in 0..100) {
                val progress = step / 100f
                val clockwise = start + mirrorHead(progress, run, tail)
                val counterclockwise = start + mirrorHead(progress, run - length, tail)
                assertEquals(clockwise - start, start - counterclockwise, 0.5f, "start $start, progress $progress")
            }
        }
    }

    @Test
    fun mirrorBladesMeetAtTheTopThenDrainIntoIt() {
        val start = 5_800f
        val meet = wrap(start + length / 2)
        val run = clockwiseArc(start, meet, length)
        val meeting = run / (run + tail)
        assertBothHeadsReach(meet, meeting, start, run)
        assertEquals(start + run + tail, start + mirrorHead(1f, run, tail), 0.5f)
        assertEquals(start + run - length - tail, start + mirrorHead(1f, run - length, tail), 0.5f)
        assertEquals(start, start + mirrorHead(0f, run, tail))
    }

    @Test
    fun mirrorBladesOnAnUnevenRingMeetTogether() {
        val start = 2_200f
        val halfLap = length / 2f
        val meetingFraction = halfLap / (halfLap + tail)
        val run = 0.3f * length
        val meet = wrap(start + run)
        assertBothHeadsReach(meet, meetingFraction, start, run)
    }

    @Test
    fun mirrorTripsRepeatAtABladesSpeed() {
        val trip = 0.5f + BLADE_TAIL
        assertEquals(0f, mirrorProgress(0f))
        assertEquals(0.5f, mirrorProgress(trip / 2), 1e-5f)
        assertEquals(mirrorProgress(0.2f), mirrorProgress(0.2f + 3 * trip), 1e-4f)
    }

    @Test
    fun clockwiseArcWrapsPastThePathStart() {
        assertEquals(200f, clockwiseArc(5_800f, 100f, length), 0.5f)
        assertEquals(length - 200f, clockwiseArc(100f, 5_800f, length), 0.5f)
        assertEquals(0f, clockwiseArc(300f, 300f, length))
    }
}
