package com.example.splitsphere.domain.model

data class SimplifiedDebt(
    val fromMemberId: String,
    val toMemberId: String,
    val amount: Double
)

data class MemberBalance(
    val memberId: String,
    val netBalance: Double
)
