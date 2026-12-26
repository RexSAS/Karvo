package com.karvo.onboarding

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareAskTest {
    @Test fun `nothing before the 10th lesson`() = assertEquals(null, shareAsk(total = 9, added = 1, asked = false))
    @Test fun `the 10th lesson asks, also when a day saved together passes it`() {
        assertEquals(ShareAsk.TenLessons, shareAsk(total = 10, added = 1, asked = false))
        assertEquals(ShareAsk.TenLessons, shareAsk(total = 12, added = 3, asked = false))
    }
    @Test fun `who already had 10 is asked with other words`() = assertEquals(ShareAsk.ManyLessons, shareAsk(total = 11, added = 1, asked = false))
    @Test fun `never twice`() = assertEquals(null, shareAsk(total = 10, added = 1, asked = true))
    @Test fun `nothing new saved, nothing asked`() = assertEquals(null, shareAsk(total = 10, added = 0, asked = false))
}
