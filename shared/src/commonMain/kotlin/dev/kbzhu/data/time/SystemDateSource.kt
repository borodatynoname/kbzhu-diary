package dev.kbzhu.data.time

import dev.kbzhu.domain.time.DateSource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class SystemDateSource(
    private val clock: Clock = Clock.System,
    private val timeZone: () -> TimeZone = TimeZone::currentSystemDefault,
) : DateSource {
    override fun today(): LocalDate = clock.now().toLocalDateTime(timeZone()).date
}
