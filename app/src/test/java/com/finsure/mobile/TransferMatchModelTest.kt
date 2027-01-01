package com.finsure.mobile

import com.finsure.mobile.data.model.TransferLegDto
import com.finsure.mobile.data.model.TransferMatchDto
import org.junit.Assert.assertEquals
import org.junit.Test

class TransferMatchModelTest {

    @Test
    fun matchKeyAndLegDisplayNames() {
        val debit = TransferLegDto(id = "d1", descriptionRaw = "  ", merchantClean = null)
        assertEquals("Transaction", debit.displayName)
        val named = TransferLegDto(id = "d2", descriptionRaw = "RAW TEXT", merchantClean = "Corner Shop")
        assertEquals("Corner Shop", named.displayName)
        val match = TransferMatchDto(debit = debit, credit = TransferLegDto(id = "c1"))
        assertEquals("d1:c1", match.key)
        assertEquals("funds_movement", match.suggestedKind)
    }
}
