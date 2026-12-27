package com.karvo.onboarding

import org.junit.Assert.assertEquals
import org.junit.Test

class RateAskTest {
    @Test fun `asked from its lesson on`() {
        assertEquals(false, rateAskDue(lessons = 19, asked = false, askAt = 20))
        assertEquals(true, rateAskDue(lessons = 20, asked = false, askAt = 20))
        assertEquals(true, rateAskDue(lessons = 300, asked = false, askAt = 20)) // who already used Karvo
    }
    @Test fun `never again after yes or no`() = assertEquals(false, rateAskDue(lessons = 40, asked = true, askAt = 20))
}
