package com.karvo.onboarding

const val SHARE_ASK_LESSONS = 10

/** The one time Karvo asks to be shared: with the 10th lesson, or for who already had more, with the next one saved. */
enum class ShareAsk { TenLessons, ManyLessons }

/** What to ask after [added] new lessons brought the total to [total]; null: nothing, now or ever again once [asked]. */
fun shareAsk(total: Int, added: Int, asked: Boolean): ShareAsk? = when {
    asked || added <= 0 || total < SHARE_ASK_LESSONS -> null
    total - added < SHARE_ASK_LESSONS -> ShareAsk.TenLessons
    else -> ShareAsk.ManyLessons
}
