package dev.kbzhu.data.local

interface LocalStorage {
    suspend fun read(): String?
    /** Must replace the previous value atomically, or throw without replacing it. */
    suspend fun write(value: String)
}
