package com.airplanemodegames.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {

    @Test
    fun `interstitial policy triggers every N matches`() {
        val policy = InterstitialPolicy(everyNMatches = 2)
        assertFalse(policy.recordMatchAndShouldShow())
        assertTrue(policy.recordMatchAndShouldShow())
        assertFalse(policy.recordMatchAndShouldShow())
        assertTrue(policy.recordMatchAndShouldShow())

        policy.reset()
        assertFalse(policy.recordMatchAndShouldShow())
        assertTrue(policy.recordMatchAndShouldShow())
    }

    @Test
    fun `flight pass active check respects expiration timestamp`() {
        val now = 1_000_000L
        RewardStore.setFlightPassForTest(now + 120_000L)
        assertTrue(RewardStore.isFlightPassActive(now))
        assertEquals(2L, RewardStore.remainingFlightPassMinutes(now))

        RewardStore.setFlightPassForTest(now - 1L)
        assertFalse(RewardStore.isFlightPassActive(now))
        assertEquals(0L, RewardStore.remainingFlightPassMinutes(now))
    }
}
