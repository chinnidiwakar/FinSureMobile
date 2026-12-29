package com.finsure.mobile.core.util

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** Thrown when a backup payload exceeds the configured maximum size. */
class BackupTooLargeException(limitBytes: Long) :
    IllegalStateException("Backup file is larger than the ${limitBytes / (1024 * 1024)} MB limit.")

/**
 * Small, JVM-testable IO helpers for the ZIP backup flow so the UI layer never
 * reads or writes ContentResolver streams on the main thread.
 */
object BackupIo {
    const val MAX_BACKUP_BYTES: Long = 50L * 1024L * 1024L
    private const val BUFFER_SIZE = 8 * 1024

    /**
     * Reads [input] to EOF, failing with [BackupTooLargeException] before allocating
     * more than [maxBytes] (+ one buffer). Callers own closing the stream.
     */
    fun readBytesBounded(input: InputStream, maxBytes: Long = MAX_BACKUP_BYTES): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) throw BackupTooLargeException(maxBytes)
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    /** Writes all bytes to [out] and flushes; callers own closing the stream. */
    fun writeAll(out: OutputStream, bytes: ByteArray) {
        out.write(bytes)
        out.flush()
    }
}
