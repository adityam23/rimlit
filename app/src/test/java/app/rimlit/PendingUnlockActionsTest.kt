package app.rimlit

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PendingUnlockActionsTest {

    private fun assertRuns(pending: PendingUnlockActions, vararg ids: String) {
        for (id in ids) assertEquals(Unit, pending.take(id)?.invoke(), id)
    }

    @Test
    fun twoLaunchesEachRunOnlyTheirOwnAction() {
        val pending = PendingUnlockActions()
        var ranA = false
        var ranB = false
        pending.add("a", { ranA = true })
        pending.add("b", { ranB = true })

        pending.take("b")?.invoke()
        pending.take("a")?.invoke()

        assertEquals(true, ranA)
        assertEquals(true, ranB)
    }

    @Test
    fun aConsumedIdIsGone() {
        val pending = PendingUnlockActions()
        pending.add("a", {})

        assertRuns(pending, "a")
        assertNull(pending.take("a"))
    }

    @Test
    fun aDroppedIdIsGone() {
        val pending = PendingUnlockActions()
        pending.add("a", {})

        pending.take("a")
        assertNull(pending.take("a"))
    }

    @Test
    fun anUnknownIdHasNoAction() {
        val pending = PendingUnlockActions()
        assertNull(pending.take("missing"))
    }

    @Test
    fun theBoundHoldsByDroppingTheOldestStillPendingId() {
        val pending = PendingUnlockActions(limit = 2)
        pending.add("a", {})
        pending.add("b", {})
        pending.add("c", {})

        assertNull(pending.take("a"))
        assertRuns(pending, "b", "c")
    }

    @Test
    fun takenIdsDoNotCountTowardsTheBound() {
        val pending = PendingUnlockActions(limit = 2)
        pending.add("a", {})
        pending.take("a")
        pending.add("b", {})
        pending.add("c", {})

        assertRuns(pending, "b", "c")
    }
}
