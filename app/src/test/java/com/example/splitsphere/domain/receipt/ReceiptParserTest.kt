package com.example.splitsphere.domain.receipt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptParserTest {

    @Test
    fun `parse restaurant receipt with merchant, tax, tip, subtotal, and line items`() {
        val ocrText = """
            THE TACO SHACK
            123 MAIN ST, AUSTIN, TX
            TEL: 555-0199
            DATE: 05/20/2023
            
            1 x TACO COMBO    $12.50
            2 x SODA          $5.00
            CHIPS AND DIP     $4.50
            
            SUBTOTAL          $22.00
            TAX 8.25%         $1.82
            TIP               $4.00
            TOTAL             $27.82
        """.trimIndent()

        val parsed = ReceiptParser.parse(ocrText)

        assertEquals("THE TACO SHACK", parsed.merchantName)
        assertEquals("05/20/2023", parsed.date)
        assertEquals(22.00, parsed.subtotalAmount ?: 0.0, 0.01)
        assertEquals(1.82, parsed.taxAmount ?: 0.0, 0.01)
        assertEquals(4.00, parsed.tipAmount ?: 0.0, 0.01)
        assertEquals(27.82, parsed.totalAmount ?: 0.0, 0.01)

        assertEquals(3, parsed.lineItems.size)
        val taco = parsed.lineItems.find { it.name.contains("TACO COMBO", ignoreCase = true) }
        assertNotNull(taco)
        assertEquals(12.50, taco?.price ?: 0.0, 0.01)
        assertEquals(1, taco?.quantity)

        val soda = parsed.lineItems.find { it.name.contains("SODA", ignoreCase = true) }
        assertNotNull(soda)
        assertEquals(5.00, soda?.price ?: 0.0, 0.01)
        assertEquals(2, soda?.quantity)

        val chips = parsed.lineItems.find { it.name.contains("CHIPS AND DIP", ignoreCase = true) }
        assertNotNull(chips)
        assertEquals(4.50, chips?.price ?: 0.0, 0.01)
    }

    @Test
    fun `parse store receipt with dot leaders, tax, and grand total`() {
        val ocrText = """
            WELCOME TO GROCERY MART
            STORE #402
            2023-11-15
            
            MILK 3.99
            BREAD 2.50 T
            APPLES ......... 4.25
            
            SUB-TOTAL 10.74
            SALES TAX 0.86
            GRAND TOTAL 11.60
            VISA ENDING IN 9876
            CHANGE DUE 0.00
        """.trimIndent()

        val parsed = ReceiptParser.parse(ocrText)

        assertEquals("GROCERY MART", parsed.merchantName)
        assertEquals("2023-11-15", parsed.date)
        assertEquals(10.74, parsed.subtotalAmount ?: 0.0, 0.01)
        assertEquals(0.86, parsed.taxAmount ?: 0.0, 0.01)
        assertEquals(11.60, parsed.totalAmount ?: 0.0, 0.01)

        assertEquals(3, parsed.lineItems.size)
        assertEquals("MILK", parsed.lineItems[0].name)
        assertEquals(3.99, parsed.lineItems[0].price, 0.01)

        assertEquals("BREAD", parsed.lineItems[1].name)
        assertEquals(2.50, parsed.lineItems[1].price, 0.01)

        assertEquals("APPLES", parsed.lineItems[2].name)
        assertEquals(4.25, parsed.lineItems[2].price, 0.01)
    }

    @Test
    fun `parse receipt with missing total keyword falls back to calculated total`() {
        val ocrText = """
            BURGER BAR
            BURGER 15.00
            FRIES 5.00
            TAX 1.60
        """.trimIndent()

        val parsed = ReceiptParser.parse(ocrText)

        assertEquals("BURGER BAR", parsed.merchantName)
        assertEquals(20.00, parsed.subtotalAmount ?: 0.0, 0.01)
        assertEquals(1.60, parsed.taxAmount ?: 0.0, 0.01)
        assertEquals(21.60, parsed.totalAmount ?: 0.0, 0.01)
        assertEquals(2, parsed.lineItems.size)
    }

    @Test
    fun `parse empty or blank ocr text gracefully`() {
        val parsed = ReceiptParser.parse("   ")
        assertNull(parsed.merchantName)
        assertNull(parsed.totalAmount)
        assertNull(parsed.subtotalAmount)
        assertNull(parsed.taxAmount)
        assertNull(parsed.tipAmount)
        assertTrue(parsed.lineItems.isEmpty())
    }

    @Test
    fun `parse receipt with formatted European comma price`() {
        val ocrText = """
            CAFE PARIS
            CROISSANT 4,50
            ESPRESSO 3,20
            TOTAL 7,70
        """.trimIndent()

        val parsed = ReceiptParser.parse(ocrText)

        assertEquals("CAFE PARIS", parsed.merchantName)
        assertEquals(7.70, parsed.totalAmount ?: 0.0, 0.01)
        assertEquals(2, parsed.lineItems.size)
        assertEquals(4.50, parsed.lineItems[0].price, 0.01)
        assertEquals(3.20, parsed.lineItems[1].price, 0.01)
    }
}
