package dev.kbzhu.ui

import androidx.compose.material3.CalendarLocale

/** Keep the Russian-only app's calendar independent of the device language. */
internal expect fun russianCalendarLocale(): CalendarLocale
