package dev.kbzhu.domain.time

import kotlinx.datetime.LocalDate

fun interface DateSource {
    fun today(): LocalDate
}
