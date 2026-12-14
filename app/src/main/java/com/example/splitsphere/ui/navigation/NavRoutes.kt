package com.example.splitsphere.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object LoginRoute : NavKey
@Serializable data object SignUpRoute : NavKey

// 5 Main Tabs
@Serializable data object HomeRoute : NavKey
@Serializable data object GroupsRoute : NavKey
@Serializable data object FriendsRoute : NavKey
@Serializable data object ActivityRoute : NavKey
@Serializable data object ProfileRoute : NavKey

// Secondary Features & Detail Routes
@Serializable data object AnalyticsRoute : NavKey
@Serializable data object ChatbotRoute : NavKey
@Serializable data class GroupDetailRoute(val groupId: String) : NavKey
@Serializable data class AddExpenseRoute(
    val groupId: String,
    val expenseId: String? = null
) : NavKey
@Serializable data class CameraScanRoute(
    val groupId: String
) : NavKey
@Serializable data object InviteFriendsRoute : NavKey
@Serializable data class ItemSplitRoute(
    val groupId: String
) : NavKey
@Serializable data class SettleDebtRoute(
    val groupId: String,
    val payerId: String? = null,
    val payeeId: String? = null,
    val amount: Double = 0.0
) : NavKey
