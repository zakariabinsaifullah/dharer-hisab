package com.devzakaria.dharerhisab.data.backup

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads and writes files the user picked in the system file picker. The app gets access only to that
 * one file, so it needs no storage permission.
 */
interface DocumentStore {
    suspend fun write(uri: Uri, bytes: ByteArray)

    /** Reads at most [limit] + 1 bytes, so a huge file is detected without loading it all. */
    suspend fun read(uri: Uri, limit: Int): ByteArray
}

@Singleton
class DocumentIO @Inject constructor(@ApplicationContext private val context: Context) : DocumentStore {

    override suspend fun write(uri: Uri, bytes: ByteArray): Unit = withContext(Dispatchers.IO) {
        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")) { "Cannot open $uri" }.use { it.write(bytes) }
    }

    override suspend fun read(uri: Uri, limit: Int): ByteArray = withContext(Dispatchers.IO) {
        checkNotNull(context.contentResolver.openInputStream(uri)) { "Cannot open $uri" }.use { input ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            while (buffer.size() <= limit) {
                val read = input.read(chunk)
                if (read < 0) break
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        }
    }
}
