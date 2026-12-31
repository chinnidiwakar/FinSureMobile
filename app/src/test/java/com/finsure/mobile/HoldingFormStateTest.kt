package com.finsure.mobile

import com.finsure.mobile.data.model.HoldingDto
import com.finsure.mobile.feature.accounts.HoldingFormState
import com.finsure.mobile.feature.accounts.holdingFormOf
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldingFormStateTest {

    private fun number(metadata: JsonObject, key: String): Double =
        metadata[key]!!.jsonPrimitive.double

    private fun text(metadata: JsonObject, key: String): String =
        metadata[key]!!.jsonPrimitive.content

    @Test
    fun buildsCreditCardMetadata() {
        val form = HoldingFormState(
            holdingType = "credit_card",
            nickname = "Axis Select",
            institution = "Axis Bank",
            last4 = "4821",
            creditLimit = "725000",
            statementDay = "3",
            dueDays = "20",
            balanceInput = "2210",
        )

        val metadata = form.toMetadata(original = null)
        assertEquals("4821", text(metadata, "last4"))
        assertEquals(725000.0, number(metadata, "credit_limit"), 0.01)
        assertEquals(3, metadata["statement_day"]!!.jsonPrimitive.int)
        assertEquals(20, metadata["due_days_after_statement"]!!.jsonPrimitive.int)
        assertNull(metadata["account_number"])

        val request = form.toCreateRequest()
        assertFalse(request.isAsset)
        assertEquals("Axis Bank", request.institution)
        assertEquals(2210.0, form.balanceValue()!!, 0.01)
    }

    @Test
    fun buildsBankAndGoldMetadata() {
        val bank = HoldingFormState(
            holdingType = "savings_account",
            nickname = "HDFC Savings",
            accountNumber = "91801 0061390129",
            ifscCode = "hdfc0000131",
        ).toMetadata(original = null)
        assertEquals("918010061390129", text(bank, "account_number"))
        assertEquals("HDFC0000131", text(bank, "ifsc_code"))

        val gold = HoldingFormState(
            holdingType = "gold",
            nickname = "Gold coins",
            quantityGrams = "5",
            investedValue = "5000",
            purity = "22K",
            formType = "Coins",
        ).toMetadata(original = null)
        assertEquals(5.0, number(gold, "quantity_grams"), 0.01)
        assertEquals(5.0, number(gold, "quantity"), 0.01)
        assertEquals(1000.0, number(gold, "average_price"), 0.01)
        assertEquals("22K", text(gold, "purity"))
        assertEquals("Coins", text(gold, "form"))
    }

    @Test
    fun editPreservesUnknownKeysButRefreshesManagedOnes() {
        val originalMetadata = buildJsonObject {
            put("account_number", "111122223333")
            put("ifsc_code", "OLD0001")
            put("purchases", JsonArray(listOf(JsonPrimitive("lot-1"))))
            put("asset_class", "E")
            put("last4", "3333")
        }
        val original = HoldingDto(
            id = "h1",
            nickname = "HDFC Savings",
            holdingType = "savings_account",
            institution = "HDFC",
            isAsset = true,
            isActive = true,
            metadata = originalMetadata,
            currentBalance = 1000.0,
        )

        val form = holdingFormOf(original).copy(
            nickname = "HDFC Salary",
            institution = "HDFC Bank",
            accountNumber = "999988887777",
            ifscCode = "new0002",
        )
        val metadata = form.toMetadata(original.metadata)

        assertEquals("999988887777", text(metadata, "account_number"))
        assertEquals("NEW0002", text(metadata, "ifsc_code"))
        assertTrue(metadata.containsKey("purchases"))
        assertEquals("E", text(metadata, "asset_class"))
        // last4 is not managed for bank types, so an ingest hint survives edits.
        assertEquals("3333", text(metadata, "last4"))

        val request = form.toUpdateRequest(original)
        assertEquals("HDFC Salary", request.nickname)
        assertEquals("HDFC Bank", request.institution)
        assertTrue(request.metadata!!.containsKey("purchases"))
    }

    @Test
    fun clearsRemovedOptionalFieldsOnEdit() {
        val originalMetadata = buildJsonObject {
            put("last4", "4444")
            put("credit_limit", 100000)
            put("statement_day", 5)
            put("due_days_after_statement", 20)
        }
        val original = HoldingDto(
            id = "h2",
            nickname = "Old CC",
            holdingType = "credit_card",
            isAsset = false,
            metadata = originalMetadata,
        )
        val form = holdingFormOf(original).copy(
            last4 = "",
            creditLimit = "",
            statementDay = "",
            dueDays = "",
        )
        val metadata = form.toMetadata(original.metadata)
        assertNull(metadata["last4"])
        assertNull(metadata["credit_limit"])
        assertNull(metadata["statement_day"])
        assertNull(metadata["due_days_after_statement"])
    }

    @Test
    fun validatesNumbersAndDates() {
        assertNotNull(HoldingFormState(nickname = "").validate())
        assertNotNull(
            HoldingFormState(
                nickname = "FD",
                holdingType = "fd",
                principalAmount = "abc",
            ).validate(),
        )
        assertNotNull(
            HoldingFormState(
                nickname = "FD",
                holdingType = "fd",
                startDate = "12-12-2026",
            ).validate(),
        )
        assertNull(
            HoldingFormState(
                nickname = "FD",
                holdingType = "fd",
                principalAmount = "100000",
                startDate = "2026-01-01",
                maturityDate = "2027-01-01",
            ).validate(),
        )
        assertNotNull(
            HoldingFormState(
                nickname = "CC",
                holdingType = "credit_card",
                statementDay = "40",
            ).validate(),
        )
    }

    @Test
    fun goldUsesMetalAndInvestedDefaults() {
        val form = HoldingFormState(
            holdingType = "gold",
            nickname = "Silver",
            metal = "silver",
            quantityGrams = "100",
            investedValue = "9000",
        )
        val metadata = form.toMetadata(original = null)
        assertEquals("silver", text(metadata, "metal"))
        assertEquals(90.0, number(metadata, "average_price"), 0.01)

        val request = form.toCreateRequest()
        assertNull(request.institution)
        assertEquals("gold", request.holdingType)
    }

    @Test
    fun buildsManualCryptoAndLiabilityMetadata() {
        val crypto = HoldingFormState(
            holdingType = "crypto",
            nickname = "BTC",
            currency = "USD",
            tradingSymbol = "btc",
            quantity = "0.25",
            investedValue = "1000",
        )
        val metadata = crypto.toMetadata(original = null)
        assertEquals("BTC", text(metadata, "trading_symbol"))
        assertEquals(0.25, number(metadata, "quantity"), 0.0001)
        val request = crypto.toCreateRequest()
        assertEquals("USD", request.currency)
        assertTrue(request.isAsset)

        val debt = HoldingFormState(
            holdingType = "other_liability",
            nickname = "Family advance",
        ).toCreateRequest()
        assertFalse(debt.isAsset)
    }
}
