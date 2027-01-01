package com.finsure.mobile

import com.finsure.mobile.data.model.CsvProfileDto
import com.finsure.mobile.data.model.StatementDocumentDto
import com.finsure.mobile.feature.settings.vaultStatusLabel
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class StatementVaultModelTest {

    @Test
    fun vaultStatusLabels() {
        assertEquals("Parsed", vaultStatusLabel("parsed"))
        assertEquals("Needs account", vaultStatusLabel("needs_account"))
        assertEquals("Needs review", vaultStatusLabel("needs_review"))
        assertEquals("Failed", vaultStatusLabel("failed"))
    }

    @Test
    fun decodesVaultDocumentAndCsvProfile() {
        val doc = Json { ignoreUnknownKeys = true }.decodeFromString<StatementDocumentDto>(
            """{"id":"d1","filename":"jan.pdf","source":"email","file_size":1024,"sha256":"abc","status":"needs_account","inserted":0,"skipped":0,"created_at":"2027-01-01T10:00:00Z","updated_at":"2027-01-01T10:00:00Z"}"""
        )
        assertEquals("jan.pdf", doc.filename)
        assertEquals("needs_account", doc.status)
        assertEquals(null, doc.holdingId)

        val profile = Json { ignoreUnknownKeys = true }.decodeFromString<CsvProfileDto>(
            """{"id":"p1","name":"HDFC","mapping":{"date":"Date","description":"Narration","amount":"Amount"},"date_format":"DD/MM/YYYY","amount_mode":"signed","created_at":"","updated_at":""}"""
        )
        assertEquals("HDFC", profile.name)
        assertEquals("Date", profile.mapping["date"])
        assertEquals("DD/MM/YYYY", profile.dateFormat)
    }
}
