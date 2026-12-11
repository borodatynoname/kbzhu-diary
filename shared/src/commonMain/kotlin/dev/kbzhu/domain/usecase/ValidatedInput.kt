package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.repository.DiaryRepositoryException

/** Map command validation failures to the same contract as repository mutations. */
internal inline fun <T> validatedInput(block: () -> T): T = try {
    block()
} catch (e: IllegalArgumentException) {
    throw DiaryRepositoryException.InvalidInput(e)
}
