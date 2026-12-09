package dev.kbzhu

import android.content.Context
import dev.kbzhu.data.local.LocalStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class AndroidStorage(context: Context) : LocalStorage {
    private val file = File(context.filesDir, "diary.json")
    override suspend fun read(): String? = withContext(Dispatchers.IO) {
        if (file.exists()) file.readText(Charsets.UTF_8) else null
    }

    override suspend fun write(value: String) = withContext(Dispatchers.IO) {
        val temporary = File(file.parentFile, "diary.json.tmp")
        FileOutputStream(temporary).use {
            it.write(value.toByteArray(Charsets.UTF_8))
            it.fd.sync()
        }
        Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        Unit
    }
}
