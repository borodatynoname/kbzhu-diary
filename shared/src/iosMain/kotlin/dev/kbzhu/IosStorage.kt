package dev.kbzhu

import dev.kbzhu.data.local.LocalStorage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.BetaInteropApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.*

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosStorage : LocalStorage {
    private val directory: String = NSSearchPathForDirectoriesInDomains(
        NSApplicationSupportDirectory, NSUserDomainMask, true,
    ).first() as String
    private val path = "$directory/diary.json"

    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        if (!NSFileManager.defaultManager.fileExistsAtPath(path)) null
        else NSString.stringWithContentsOfFile(path, NSUTF8StringEncoding, null)
            ?: error("Cannot read diary")
    }

    override suspend fun write(value: String) = withContext(Dispatchers.IO) {
        check(NSFileManager.defaultManager.createDirectoryAtPath(directory, true, null, null))
        check(NSString.create(string = value).writeToFile(path, true, NSUTF8StringEncoding, null)) {
            "Cannot write diary"
        }
    }
}
