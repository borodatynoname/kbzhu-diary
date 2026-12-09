package dev.kbzhu.presentation.error

import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.StringResource

internal fun DiaryRepositoryException.messageResource(): StringResource = when (this) {
    is DiaryRepositoryException.ReadFailure -> Res.string.load_error_hint
    is DiaryRepositoryException.CorruptStorage -> Res.string.storage_corrupt_error
    is DiaryRepositoryException.UnsupportedVersion -> Res.string.storage_version_error
    is DiaryRepositoryException.WriteFailure -> Res.string.save_error
    is DiaryRepositoryException.InvalidInput -> Res.string.repository_input_error
    is DiaryRepositoryException.NotFound -> Res.string.repository_missing_error
}
