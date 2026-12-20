package com.karvo.domain

import java.time.LocalDate

/** The Christmas holidays, from the Immaculate Conception to the Epiphany (8 December to 6 January): Kevin wears his Christmas hat. */
fun isChristmas(day: LocalDate): Boolean = (day.monthValue == 12 && day.dayOfMonth >= 8) || (day.monthValue == 1 && day.dayOfMonth <= 6)
