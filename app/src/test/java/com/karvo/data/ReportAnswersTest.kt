package com.karvo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReportAnswersTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private fun reply(author: String, mine: Boolean = false) = ReportReply(author, "text", "2026-12-28", mine)

    @Test fun onlyAnAnswerFromKarvoNotShownYetIsNew() = runTest {
        var replies = listOf(reply("RexSAS", mine = true), reply("someone"))
        var reads = 0
        val fetch: suspend (Int) -> ReportStatus = { reads++; ReportStatus(true, replies) }
        val minutes = 60_000L; val start = 1_000_000 * minutes
        checkAnswers(context, start, fetch); assertEquals(0, reads) // nothing sent, nothing asked
        rememberReport(context, SentReport(17, "Hours"))
        checkAnswers(context, start, fetch); assertFalse(hasNewAnswer(context, 17))
        replies = replies + reply("RexSAS")
        checkAnswers(context, start + minutes, fetch); assertEquals(1, reads) // not again so soon
        checkAnswers(context, start + 16 * minutes, fetch); assertTrue(hasNewAnswer(context, 17))
        keepAnswers(context, 17, 1, seen = true); assertFalse(hasNewAnswer(context, 17))
        checkAnswers(context, start + 40 * minutes, fetch); assertFalse(hasNewAnswer(context, 17))
    }
}
