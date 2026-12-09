package dev.kbzhu.domain.repository

/** Stable failure categories. Technical messages/causes must not be shown as UI text. */
sealed class DiaryRepositoryException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class ReadFailure(cause: Throwable) : DiaryRepositoryException("Cannot read diary", cause)
    class CorruptStorage(cause: Throwable) : DiaryRepositoryException("Invalid diary document", cause)
    class UnsupportedVersion(val version: Int) : DiaryRepositoryException("Unsupported diary schema: $version")
    class WriteFailure(cause: Throwable) : DiaryRepositoryException("Cannot persist diary", cause)
    class InvalidInput(cause: IllegalArgumentException) : DiaryRepositoryException("Invalid diary change", cause)
    class NotFound : DiaryRepositoryException("Food or entry no longer exists")
}
