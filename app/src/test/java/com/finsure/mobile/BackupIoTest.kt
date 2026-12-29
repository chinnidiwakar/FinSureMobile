package com.finsure.mobile.core.util

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class BackupIoTest {

    @Test
    fun readsAllBytesUnderTheLimit() {
        val payload = ByteArray(20_000) { (it % 251).toByte() }
        val read = BackupIo.readBytesBounded(ByteArrayInputStream(payload), maxBytes = 20_000)
        assertArrayEquals(payload, read)
    }

    @Test
    fun throwsWhenPayloadExceedsLimit() {
        val payload = ByteArray(100) { 1 }
        val error = assertThrows(BackupTooLargeException::class.java) {
            BackupIo.readBytesBounded(ByteArrayInputStream(payload), maxBytes = 99)
        }
        assertEquals(BackupTooLargeException(99).message, error.message)
    }

    @Test
    fun writeAllFlushesEveryByte() {
        val out = ByteArrayOutputStream()
        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        BackupIo.writeAll(out, bytes)
        assertArrayEquals(bytes, out.toByteArray())
    }
}
