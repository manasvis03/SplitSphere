package com.example.splitsphere.domain.receipt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReceiptScannerServiceTest {

    @Test
    fun `test parseReceiptText delegates to ReceiptParser correctly`() {
        val service: ReceiptScannerService = ReceiptScannerServiceImpl()
        val ocrText = """
            COFFEE SHOP
            1 LATTE $4.50
            1 MUFFIN $3.50
            SUBTOTAL $8.00
            TAX $0.64
            TOTAL $8.64
        """.trimIndent()

        val parsed = service.parseReceiptText(ocrText)

        assertEquals("COFFEE SHOP", parsed.merchantName)
        assertEquals(8.64, parsed.totalAmount ?: 0.0, 0.01)
        assertEquals(0.64, parsed.taxAmount ?: 0.0, 0.01)
        assertEquals(2, parsed.lineItems.size)
        assertNotNull(parsed.lineItems.find { it.name == "LATTE" })
        assertNotNull(parsed.lineItems.find { it.name == "MUFFIN" })
    }
}
