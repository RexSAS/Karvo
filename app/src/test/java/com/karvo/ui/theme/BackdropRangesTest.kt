package com.karvo.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test

class BackdropRangesTest {
    @Test fun everyRangeReachesPastTheLastPage() {
        listOf(FarRidge to FarPan, MidRidge to MidPan, NearRidge to NearPan).forEach { (ridge, pan) ->
            // The last page shows x from 3 × pan to 3 × pan + 1, plus overscroll.
            assertTrue(ridge.last().first >= 1.3f + 3f * pan)
            assertTrue(ridge.zipWithNext().all { (a, b) -> b.first > a.first })
            assertTrue(ridge.all { it.second in 60f..270f }) // inside the band
        }
    }
}
