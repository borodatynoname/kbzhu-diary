package dev.kbzhu.ui

import androidx.compose.material3.CalendarLocale
import platform.Foundation.NSLocale

internal actual fun russianCalendarLocale(): CalendarLocale = NSLocale("ru_RU")
