package com.example.splitsphere

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.splitsphere.di.AppContainer
import com.example.splitsphere.ui.activity.ActivityScreen
import com.example.splitsphere.ui.activity.ActivityViewModel
import com.example.splitsphere.ui.analytics.AnalyticsScreen
import com.example.splitsphere.ui.analytics.AnalyticsViewModel
import com.example.splitsphere.ui.chatbot.ChatbotScreen
import com.example.splitsphere.ui.chatbot.ChatbotViewModel
import com.example.splitsphere.ui.expense.AddExpenseScreen
import com.example.splitsphere.ui.expense.AddExpenseViewModel
import com.example.splitsphere.ui.expense.CameraScanScreen
import com.example.splitsphere.ui.expense.ItemSplitScreen
import com.example.splitsphere.ui.friends.FriendsScreen
import com.example.splitsphere.ui.friends.FriendsViewModel
import com.example.splitsphere.ui.group.GroupDetailScreen
import com.example.splitsphere.ui.group.GroupDetailViewModel
import com.example.splitsphere.ui.group.GroupListScreen
import com.example.splitsphere.ui.group.GroupListViewModel
import com.example.splitsphere.ui.group.InviteFriendsScreen
import com.example.splitsphere.ui.group.InviteFriendsViewModel
import com.example.splitsphere.ui.home.HomeScreen
import com.example.splitsphere.ui.home.HomeViewModel
import com.example.splitsphere.ui.login.LoginScreen
import com.example.splitsphere.ui.login.LoginViewModel
import com.example.splitsphere.ui.login.SignUpScreen
import com.example.splitsphere.ui.login.SignUpViewModel
import com.example.splitsphere.ui.navigation.*
import com.example.splitsphere.ui.profile.ProfileScreen
import com.example.splitsphere.ui.profile.ProfileViewModel
import com.example.splitsphere.ui.settlement.SettleDebtScreen
import com.example.splitsphere.ui.settlement.SettleDebtViewModel
import com.example.splitsphere.ui.theme.SplitsphereTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as SplitSphereApplication).container

        setContent {
            SplitsphereTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SplitSphereApp(container = appContainer)
                }
            }
        }
    }
}

@Composable
fun SplitSphereApp(container: AppContainer) {
    val isLoggedIn by container.userSessionManager.isLoggedInFlow.collectAsState(initial = false)
    val backStack = rememberNavBackStack(if (isLoggedIn) HomeRoute else LoginRoute)
    val context = LocalContext.current

    val addExpenseViewModel = remember {
        AddExpenseViewModel(container.repository, container.receiptScannerService)
    }

    val currentTop = backStack.lastOrNull()
    val showBottomBar = currentTop is HomeRoute || currentTop is GroupsRoute || currentTop is FriendsRoute || currentTop is ActivityRoute || currentTop is ProfileRoute

    val navDisplayContent: @Composable () -> Unit = {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryProvider = { key ->
                when (key) {
                    is LoginRoute -> NavEntry(key) {
                        val viewModel = remember { LoginViewModel(container.userSessionManager, container.repository) }
                        LoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = {
                                backStack.clear()
                                backStack.add(HomeRoute)
                            },
                            onNavigateToSignUp = {
                                backStack.add(SignUpRoute)
                            }
                        )
                    }
                    is SignUpRoute -> NavEntry(key) {
                        val viewModel = remember { SignUpViewModel(container.userSessionManager) }
                        SignUpScreen(
                            viewModel = viewModel,
                            onSignUpSuccess = {
                                backStack.clear()
                                backStack.add(HomeRoute)
                            },
                            onNavigateToLogin = {
                                backStack.removeLastOrNull()
                            }
                        )
                    }
                    is HomeRoute -> NavEntry(key) {
                        val viewModel = remember { HomeViewModel(container.repository, container.userSessionManager) }
                        HomeScreen(
                            viewModel = viewModel,
                            onGroupClick = { groupId -> backStack.add(GroupDetailRoute(groupId)) },
                            onNavigateToAnalytics = { backStack.add(AnalyticsRoute) },
                            onNavigateToChatbot = { backStack.add(ChatbotRoute) },
                            onNavigateToGroups = {
                                backStack.clear()
                                backStack.add(GroupsRoute)
                            },
                            onNavigateToActivity = {
                                backStack.clear()
                                backStack.add(ActivityRoute)
                            },
                            onNavigateToProfile = {
                                backStack.clear()
                                backStack.add(ProfileRoute)
                            }
                        )
                    }
                    is GroupsRoute -> NavEntry(key) {
                        val viewModel = remember { GroupListViewModel(container.repository, container.userSessionManager) }
                        GroupListScreen(
                            viewModel = viewModel,
                            onGroupClick = { groupId ->
                                backStack.add(GroupDetailRoute(groupId))
                            },
                            onNavigateToInvite = {
                                backStack.add(InviteFriendsRoute)
                            },
                            onLogout = {
                                viewModel.logout {
                                    backStack.clear()
                                    backStack.add(LoginRoute)
                                }
                            }
                        )
                    }
                    is FriendsRoute -> NavEntry(key) {
                        val viewModel = remember { FriendsViewModel(container.repository) }
                        FriendsScreen(viewModel = viewModel)
                    }
                    is ActivityRoute -> NavEntry(key) {
                        val viewModel = remember { ActivityViewModel(container.repository) }
                        ActivityScreen(viewModel = viewModel)
                    }
                    is ProfileRoute -> NavEntry(key) {
                        val viewModel = remember { ProfileViewModel(container.userSessionManager) }
                        ProfileScreen(
                            viewModel = viewModel,
                            onLogout = {
                                viewModel.logout {
                                    backStack.clear()
                                    backStack.add(LoginRoute)
                                }
                            }
                        )
                    }
                    is AnalyticsRoute -> NavEntry(key) {
                        val viewModel = remember { AnalyticsViewModel(container.repository) }
                        AnalyticsScreen(
                            viewModel = viewModel,
                            onBackClick = { backStack.removeLastOrNull() }
                        )
                    }
                    is ChatbotRoute -> NavEntry(key) {
                        val viewModel = remember { ChatbotViewModel(container.repository) }
                        ChatbotScreen(
                            viewModel = viewModel,
                            onBackClick = { backStack.removeLastOrNull() }
                        )
                    }
                    is GroupDetailRoute -> NavEntry(key) {
                        val viewModel = remember { GroupDetailViewModel(container.repository) }
                        GroupDetailScreen(
                            groupId = key.groupId,
                            viewModel = viewModel,
                            onBackClick = { backStack.removeLastOrNull() },
                            onAddExpenseClick = { groupId ->
                                addExpenseViewModel.loadGroup(groupId)
                                backStack.add(AddExpenseRoute(groupId))
                            },
                            onSettleDebtClick = { groupId, payerId, payeeId, amount ->
                                backStack.add(SettleDebtRoute(groupId, payerId, payeeId, amount))
                            },
                            onNavigateToInvite = {
                                backStack.add(InviteFriendsRoute)
                            }
                        )
                    }
                    is AddExpenseRoute -> NavEntry(key) {
                        AddExpenseScreen(
                            viewModel = addExpenseViewModel,
                            onBackClick = { backStack.removeLastOrNull() },
                            onNavigateToItemSplit = {
                                backStack.add(ItemSplitRoute(key.groupId))
                            },
                            onNavigateToCameraScan = {
                                backStack.add(CameraScanRoute(key.groupId))
                            },
                            onExpenseSaved = {
                                backStack.removeLastOrNull()
                            }
                        )
                    }
                    is CameraScanRoute -> NavEntry(key) {
                        CameraScanScreen(
                            onImageCaptured = { uri ->
                                addExpenseViewModel.scanReceiptUri(context, uri)
                                backStack.removeLastOrNull()
                            },
                            onDemoReceiptScan = {
                                addExpenseViewModel.scanDemoReceipt()
                                backStack.removeLastOrNull()
                            },
                            onBackClick = { backStack.removeLastOrNull() }
                        )
                    }
                    is InviteFriendsRoute -> NavEntry(key) {
                        val viewModel = remember { InviteFriendsViewModel() }
                        InviteFriendsScreen(
                            viewModel = viewModel,
                            onBackClick = { backStack.removeLastOrNull() }
                        )
                    }
                    is ItemSplitRoute -> NavEntry(key) {
                        ItemSplitScreen(
                            viewModel = addExpenseViewModel,
                            onBackClick = { backStack.removeLastOrNull() }
                        )
                    }
                    is SettleDebtRoute -> NavEntry(key) {
                        val viewModel = remember { SettleDebtViewModel(container.repository) }
                        LaunchedEffect(key) {
                            viewModel.loadGroupData(key.groupId, key.payerId, key.payeeId, key.amount)
                        }
                        SettleDebtScreen(
                            viewModel = viewModel,
                            onBackClick = { backStack.removeLastOrNull() },
                            onSettlementRecorded = {
                                backStack.removeLastOrNull()
                            }
                        )
                    }
                    else -> NavEntry(key) {
                        val viewModel = remember { LoginViewModel(container.userSessionManager, container.repository) }
                        LoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = { backStack.add(HomeRoute) },
                            onNavigateToSignUp = { backStack.add(SignUpRoute) }
                        )
                    }
                }
            }
        )
    }

    if (showBottomBar) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = currentTop is HomeRoute,
                        onClick = {
                            if (currentTop !is HomeRoute) {
                                backStack.clear()
                                backStack.add(HomeRoute)
                            }
                        },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentTop is GroupsRoute,
                        onClick = {
                            if (currentTop !is GroupsRoute) {
                                backStack.clear()
                                backStack.add(GroupsRoute)
                            }
                        },
                        icon = { Icon(Icons.Default.Groups, contentDescription = "Groups") },
                        label = { Text("Groups") }
                    )
                    NavigationBarItem(
                        selected = currentTop is FriendsRoute,
                        onClick = {
                            if (currentTop !is FriendsRoute) {
                                backStack.clear()
                                backStack.add(FriendsRoute)
                            }
                        },
                        icon = { Icon(Icons.Rounded.People, contentDescription = "Friends") },
                        label = { Text("Friends") }
                    )
                    NavigationBarItem(
                        selected = currentTop is ActivityRoute,
                        onClick = {
                            if (currentTop !is ActivityRoute) {
                                backStack.clear()
                                backStack.add(ActivityRoute)
                            }
                        },
                        icon = { Icon(Icons.Rounded.History, contentDescription = "Activity") },
                        label = { Text("Activity") }
                    )
                    NavigationBarItem(
                        selected = currentTop is ProfileRoute,
                        onClick = {
                            if (currentTop !is ProfileRoute) {
                                backStack.clear()
                                backStack.add(ProfileRoute)
                            }
                        },
                        icon = { Icon(Icons.Rounded.AccountCircle, contentDescription = "Profile") },
                        label = { Text("Profile") }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                navDisplayContent()
            }
        }
    } else {
        navDisplayContent()
    }
}
