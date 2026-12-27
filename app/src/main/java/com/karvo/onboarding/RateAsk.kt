package com.karvo.onboarding

/** Karvo asks for a rating with this many lessons, and again after as many more each time the answer is "Later". */
const val RATE_ASK_LESSONS = 20

/** Whether to ask for a rating on Google Play: from [askAt] lessons on, until the answer is yes or no ([asked]). */
fun rateAskDue(lessons: Int, asked: Boolean, askAt: Int): Boolean = !asked && lessons >= askAt
