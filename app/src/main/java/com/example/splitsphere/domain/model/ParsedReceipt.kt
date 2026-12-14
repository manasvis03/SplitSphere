package com.example.splitsphere.domain.model

import java.util.UUID

data class ParsedReceiptItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val price: Double,
    val quantity: Int = 1,
    val assignedMemberIds: List<String> = emptyList()
)

data class ParsedReceipt(
    val merchantName: String? = null,
    val totalAmount: Double? = null,
    val taxAmount: Double? = null,
    val tipAmount: Double? = null,
    val subtotalAmount: Double? = null,
    val date: String? = null,
    val lineItems: List<ParsedReceiptItem> = emptyList(),
    val rawText: String = ""
)
