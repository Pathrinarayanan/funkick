package com.funkick.app

import com.funkick.app.core.data.SeedData
import com.funkick.app.core.domain.CtaState
import com.funkick.app.core.domain.PlanRules
import com.funkick.app.core.domain.RuleException
import com.funkick.app.core.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class PlanRulesTest {
    private val now = LocalDateTime.of(2026, 12, 16, 12, 0) // a Wednesday
    private val data = SeedData.data(now)
    private fun AppData.cta(id: String) = PlanRules.ctaState(this, plan(id)!!, now)

    @Test fun `seed gives each call to action`() {
        assertEquals(CtaState.JOIN, data.cta("s1"))
        assertEquals(CtaState.REQUEST, data.cta("s3"))
        assertEquals(CtaState.WAITLIST, data.cta("s6"))
        assertEquals(CtaState.NOT_ELIGIBLE, data.cta("s9"))
        assertEquals(CtaState.HOST, data.cta("s15"))
        assertEquals(CtaState.JOINED, data.cta("s16"))
        assertEquals(CtaState.CHECK_IN, data.cta("s17"))
        assertEquals(CtaState.COMPLETED, data.cta("x1"))
    }

    @Test fun `joining adds the member and tells the crew`() {
        val next = PlanRules.join(data, "s1", now)
        assertTrue(SeedData.ME in next.plan("s1")!!.memberIds)
        assertEquals(CtaState.JOINED, next.cta("s1"))
        assertEquals("Arjun joined the crew", next.messages.last().text)
    }

    @Test(expected = RuleException::class)
    fun `a full plan cannot be joined`() {
        PlanRules.join(data, "s6", now)
    }

    @Test fun `request then cancel returns to request`() {
        val pending = PlanRules.request(data, "s3", "hi", now)
        assertEquals(CtaState.PENDING, pending.cta("s3"))
        assertEquals(CtaState.REQUEST, PlanRules.cancelRequest(pending, "s3").cta("s3"))
    }

    @Test fun `leaving a full plan promotes the waitlist`() {
        val waiting = PlanRules.joinWaitlist(data, "s6", now)
        assertEquals(CtaState.ON_WAITLIST, waiting.cta("s6"))
        val next = PlanRules.removeMember(waiting, "s6", "u5", now)
        val plan = next.plan("s6")!!
        assertEquals(plan.capacity, plan.memberIds.size)
        assertTrue("u11" in plan.memberIds)
        assertEquals(listOf(SeedData.ME), plan.waitlistIds)
    }

    @Test(expected = RuleException::class)
    fun `host cannot leave their own plan`() {
        PlanRules.removeMember(data, "s15", SeedData.ME, now)
    }

    @Test fun `approval fills the crew and then refuses`() {
        var next = data
        listOf("q1", "q2", "q3").forEach { next = PlanRules.decide(next, it, true, now) }
        assertTrue(next.plan("s15")!!.isFull)
        val extra = next.copy(requests = next.requests + JoinRequest("q9", "s15", "u8", "", now))
        assertThrows(RuleException::class.java) { PlanRules.decide(extra, "q9", true, now) }
    }

    @Test fun `publishing validates and assigns host`() {
        val draft = data.plan("s1")!!.copy(id = "", title = "Night walk", memberIds = emptyList(), capacity = 5)
        val (next, id) = PlanRules.publish(data, draft, now)
        assertEquals(listOf(SeedData.ME), next.plan(id)!!.memberIds)
        assertThrows(RuleException::class.java) { PlanRules.publish(data, draft.copy(capacity = 2), now) }
        assertThrows(RuleException::class.java) { PlanRules.publish(data, draft.copy(womenOnly = true), now) }
    }

    @Test fun `cancelling drops pending requests`() {
        val next = PlanRules.cancelPlan(data, "s15", "Rain", now)
        assertEquals(CtaState.CANCELLED, next.cta("s15"))
        assertTrue(next.requests.none { it.planId == "s15" })
    }

    @Test fun `check in only inside the window`() {
        val next = PlanRules.checkIn(data, "s17", SeedData.ME, now)
        assertEquals(CtaState.CHECKED_IN, next.cta("s17"))
        assertThrows(RuleException::class.java) { PlanRules.checkIn(data, "s16", SeedData.ME, now) }
    }

    @Test fun `no-show lowers reliability and a second review is ignored`() {
        val review = Review("z", "x1", SeedData.ME, "u6", 1, emptyList(), "", false, now)
        val next = PlanRules.review(data, review)
        assertTrue(PlanRules.reliability(next.users.getValue("u6")) < PlanRules.reliability(data.users.getValue("u6")))
        assertEquals(next, PlanRules.review(next, review))
    }

    @Test fun `blocking hides their plans and removes them from mine`() {
        val next = PlanRules.block(data, "u5", now)
        assertFalse("u5" in next.plan("s15")!!.memberIds)
        assertTrue(PlanRules.visiblePlans(next).none { it.hostId == "u5" })
    }

    @Test fun `age gate`() {
        val today = now.toLocalDate()
        assertTrue(PlanRules.isAdult(today.minusYears(18), today))
        assertFalse(PlanRules.isAdult(today.minusYears(18).plusDays(1), today))
    }
}

class DiscoveryTest {
    private val now = java.time.LocalDateTime.of(2026, 12, 16, 12, 0)
    private val data = com.funkick.app.core.data.SeedData.data(now)
    private fun find(f: com.funkick.app.core.domain.Filters = com.funkick.app.core.domain.Filters(), q: String = "") =
        com.funkick.app.core.domain.Discovery.apply(data, f, now, q)

    @Test fun `past plans never show`() = assertTrue(find().none { it.id.startsWith("x") })

    @Test fun `filters combine`() {
        val result = find(com.funkick.app.core.domain.Filters(category = Category.CAFE, freeOnly = true))
        assertTrue(result.isNotEmpty())
        assertTrue(result.all { it.category == Category.CAFE && it.costPerHead == 0 })
    }

    @Test fun `search matches every word`() {
        assertEquals(listOf("s1"), find(q = "marina sunrise").map { it.id })
        assertTrue(find(q = "zzz").isEmpty())
    }
}
