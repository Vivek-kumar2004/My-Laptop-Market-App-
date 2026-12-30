package com.mylaptopmarket.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Text
import com.mylaptopmarket.ui.adaptive.AdaptiveBottomNavigation
import com.mylaptopmarket.ui.adaptive.AdaptiveTab
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.mylaptopmarket.network.AdminPushEvents
import com.mylaptopmarket.network.AdminSessionManager
import com.mylaptopmarket.repository.ApiAdminRepository
import com.mylaptopmarket.ui.screens.AdminChatDetailScreen
import com.mylaptopmarket.ui.screens.AdminChatsScreen
import com.mylaptopmarket.ui.screens.AdminAppUpdateScreen
import com.mylaptopmarket.ui.screens.AdminHomeScreen
import com.mylaptopmarket.ui.screens.AdminOfficialThreadScreen
import com.mylaptopmarket.ui.screens.AdminInquiriesScreen
import com.mylaptopmarket.ui.screens.AdminInquiryDetailScreen
import com.mylaptopmarket.ui.screens.AdminInvoiceDetailScreen
import com.mylaptopmarket.ui.screens.AdminInvoicesScreen
import com.mylaptopmarket.ui.screens.AdminAnalyticsDashboardScreen
import com.mylaptopmarket.ui.screens.AdminDealerProfileScreen
import com.mylaptopmarket.ui.screens.AdminDealersInboxScreen
import com.mylaptopmarket.ui.screens.AdminLoginScreen
import com.mylaptopmarket.ui.screens.AdminManageHubScreen
import com.mylaptopmarket.ui.screens.AdminMoreHubScreen
import com.mylaptopmarket.ui.screens.AdminNotifySettingsScreen
import com.mylaptopmarket.ui.screens.AdminDailySummaryScreen
import com.mylaptopmarket.ui.screens.AdminCampaignHubScreen
import com.mylaptopmarket.ui.screens.AdminCampaignComposerScreen
import com.mylaptopmarket.ui.screens.AdminOfficialMessagesScreen
import com.mylaptopmarket.ui.screens.AdminShortsScreen
import com.mylaptopmarket.ui.screens.AdminSimpleListScreen
import com.mylaptopmarket.ui.screens.AdminProductsScreen
import com.mylaptopmarket.ui.screens.AdminRequirementDetailScreen
import com.mylaptopmarket.ui.screens.AdminRequirementsScreen
import com.mylaptopmarket.ui.screens.AdminVendorDetailScreen
import com.mylaptopmarket.ui.screens.AdminVendorFormScreen
import com.mylaptopmarket.ui.screens.AdminVendorsScreen
import com.mylaptopmarket.viewmodel.AdminAuthViewModel
import com.mylaptopmarket.viewmodel.AdminChatsViewModel
import com.mylaptopmarket.viewmodel.AdminDashboardViewModel
import com.mylaptopmarket.viewmodel.AdminInquiriesViewModel
import com.mylaptopmarket.viewmodel.AdminInvoicesViewModel
import com.mylaptopmarket.viewmodel.AdminProductsViewModel
import com.mylaptopmarket.viewmodel.AdminRequirementsViewModel
import com.mylaptopmarket.viewmodel.AdminVendorDetailViewModel
import com.mylaptopmarket.viewmodel.AdminVendorFilter
import com.mylaptopmarket.viewmodel.AdminVendorFormViewModel
import com.mylaptopmarket.viewmodel.AdminVendorsViewModel

sealed class AdminScreen(val route: String) {
    data object Login : AdminScreen("admin_login")
    data object Dashboard : AdminScreen("admin_dashboard")
    data object Vendors : AdminScreen("admin_vendors")
    data object VendorDetail : AdminScreen("admin_vendor/{vendorId}") {
        fun createRoute(id: Int) = "admin_vendor/$id"
    }
    data object VendorForm : AdminScreen("admin_vendor_form?vendorId={vendorId}") {
        fun createRoute(vendorId: Int? = null) =
            if (vendorId != null) "admin_vendor_form?vendorId=$vendorId" else "admin_vendor_form"
    }
    data object Chats : AdminScreen("admin_chats")
    data object ChatDetail : AdminScreen("admin_chat/{leftId}/{rightId}") {
        fun createRoute(leftId: Int, rightId: Int) = "admin_chat/$leftId/$rightId"
    }
    data object Inquiries : AdminScreen("admin_inquiries")
    data object InquiryDetail : AdminScreen("admin_inquiry/{inquiryId}") {
        fun createRoute(id: Int) = "admin_inquiry/$id"
    }
    data object Invoices : AdminScreen("admin_invoices")
    data object InvoiceDetail : AdminScreen("admin_invoice/{invoiceId}") {
        fun createRoute(id: Int) = "admin_invoice/$id"
    }
    data object Products : AdminScreen("admin_products")
    data object OfficialMessages : AdminScreen("admin_official")
    data object OfficialThread : AdminScreen("admin_official/{dealerId}") {
        fun createRoute(id: Int) = "admin_official/$id"
    }
    data object Campaigns : AdminScreen("admin_campaigns")
    data object CampaignComposer : AdminScreen("admin_campaign_composer")
    data object AppUpdate : AdminScreen("admin_app_update")
    data object Manage : AdminScreen("admin_manage")
    data object More : AdminScreen("admin_more")
    data object NotifySettings : AdminScreen("admin_notify")
    data object DailySummary : AdminScreen("admin_daily_summary")
    data object Gst : AdminScreen("admin_gst")
    data object Audit : AdminScreen("admin_audit")
    data object Shorts : AdminScreen("admin_shorts")
    data object DealerCrm : AdminScreen("admin_dealer/{vendorId}?edit={edit}") {
        fun createRoute(id: Int, edit: Boolean = false) = "admin_dealer/$id?edit=$edit"
    }
    data object Requirements : AdminScreen("admin_requirements")
    data object RequirementDetail : AdminScreen("admin_requirement/{requirementId}") {
        fun createRoute(id: Int) = "admin_requirement/$id"
    }
}

private val adminTabs = listOf(
    AdminScreen.Dashboard.route to ("Home" to Icons.Default.Home),
    AdminScreen.Vendors.route to ("Dealers" to Icons.Default.Store),
    AdminScreen.Manage.route to ("Market" to Icons.Default.Inventory2),
    AdminScreen.OfficialMessages.route to ("Messages" to Icons.Default.Mail),
    AdminScreen.More.route to ("More" to Icons.Default.MoreHoriz),
)

@Composable
fun AdminNavGraph(
    navController: NavHostController,
    standalone: Boolean,
    onExit: (() -> Unit)? = null
) {
    val repository = remember { ApiAdminRepository() }
    val authViewModel = remember { AdminAuthViewModel(repository) }
    val dashboardViewModel = remember { AdminDashboardViewModel(repository) }
    val vendorsViewModel = remember { AdminVendorsViewModel(repository) }
    val inquiriesViewModel = remember { AdminInquiriesViewModel(repository) }
    val chatsViewModel = remember { AdminChatsViewModel(repository) }
    val invoicesViewModel = remember { AdminInvoicesViewModel(repository) }
    val productsViewModel = remember { AdminProductsViewModel(repository) }
    val requirementsViewModel = remember { AdminRequirementsViewModel(repository) }

    val session by AdminSessionManager.currentSession.collectAsState()
    val pushToken by AdminPushEvents.token.collectAsState()
    val openTarget by AdminPushEvents.openTarget.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    var dealerTab by remember { mutableStateOf("all") }

    LaunchedEffect(session?.token, pushToken) {
        val token = pushToken ?: return@LaunchedEffect
        if (session == null) return@LaunchedEffect
        repository.registerPushToken(token.token, token.environment)
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(AdminScreen.Dashboard.route) {
                saveState = true
                inclusive = false
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun isTabSelected(route: String, current: String?): Boolean {
        return when (route) {
            AdminScreen.Dashboard.route -> current == route
            AdminScreen.Vendors.route ->
                current == route ||
                    current?.startsWith("admin_vendor/") == true ||
                    current?.startsWith("admin_dealer/") == true ||
                    current?.startsWith("admin_vendor_form") == true
            AdminScreen.Manage.route ->
                current == route ||
                    current == AdminScreen.Products.route ||
                    current == AdminScreen.Requirements.route ||
                    current == AdminScreen.Shorts.route ||
                    current?.startsWith("admin_requirement/") == true
            AdminScreen.OfficialMessages.route ->
                current == route || current?.startsWith("admin_official/") == true
            AdminScreen.More.route ->
                current == route ||
                    current == AdminScreen.Inquiries.route ||
                    current == AdminScreen.Invoices.route ||
                    current == AdminScreen.AppUpdate.route ||
                    current == AdminScreen.NotifySettings.route ||
                    current == AdminScreen.Gst.route ||
                    current == AdminScreen.Audit.route ||
                    current == AdminScreen.Campaigns.route ||
                    current == AdminScreen.CampaignComposer.route ||
                    current?.startsWith("admin_inquiry/") == true ||
                    current?.startsWith("admin_invoice/") == true
            else -> current == route
        }
    }

    @Composable
    fun BottomBar() {
        val backStack by navController.currentBackStackEntryAsState()
        val current = backStack?.destination?.route
        AdaptiveBottomNavigation(
            tabs = adminTabs.map { (route, labelIcon) ->
                AdaptiveTab(
                    key = route,
                    label = labelIcon.first,
                    icon = labelIcon.second,
                    selected = isTabSelected(route, current),
                )
            },
            onSelect = { route ->
                if (route == AdminScreen.Vendors.route) {
                    dealerTab = "all"
                    vendorsViewModel.setFilter(AdminVendorFilter.ALL)
                }
                navigateToTab(route)
            },
        )
    }

    fun goLoggedIn() {
        navController.navigate(AdminScreen.Dashboard.route) {
            popUpTo(AdminScreen.Login.route) { inclusive = true }
        }
    }

    fun goLogin() {
        authViewModel.logout()
        navController.navigate(AdminScreen.Login.route) {
            popUpTo(AdminScreen.Dashboard.route) { inclusive = true }
            launchSingleTop = true
        }
    }

    LaunchedEffect(session?.token, backStack?.destination?.route) {
        if (session != null && backStack?.destination?.route == AdminScreen.Login.route) {
            goLoggedIn()
        }
    }

    LaunchedEffect(openTarget, session, backStack?.destination?.route) {
        val open = openTarget ?: return@LaunchedEffect
        if (session == null) return@LaunchedEffect
        val current = backStack?.destination?.route
        if (current.isNullOrBlank() || current == AdminScreen.Login.route) return@LaunchedEffect
        val dealerId = open.targetId.toIntOrNull()
        when (open.type) {
            "vendor_register", "pending_reminder", "gst_review" -> {
                if (dealerId != null && dealerId > 0) {
                    navController.navigate(AdminScreen.DealerCrm.createRoute(dealerId))
                } else {
                    vendorsViewModel.setFilter(AdminVendorFilter.INACTIVE)
                    vendorsViewModel.refresh()
                    navigateToTab(AdminScreen.Vendors.route)
                }
            }
            "support_message" -> {
                if (dealerId != null && dealerId > 0) {
                    navController.navigate(AdminScreen.OfficialThread.createRoute(dealerId))
                } else {
                    navigateToTab(AdminScreen.OfficialMessages.route)
                }
            }
            "inquiry" -> {
                inquiriesViewModel.refresh()
                navigateToTab(AdminScreen.Inquiries.route)
            }
            "new_stock", "listing_report", "correction" -> navigateToTab(AdminScreen.Products.route)
            "new_requirement" -> navigateToTab(AdminScreen.Requirements.route)
            "new_short" -> navController.navigate(AdminScreen.Shorts.route)
            "daily_summary" -> navigateToTab(AdminScreen.Dashboard.route)
        }
        AdminPushEvents.consumeOpen()
    }

    NavHost(
        navController = navController,
        startDestination = if (session != null) AdminScreen.Dashboard.route else AdminScreen.Login.route
    ) {
        composable(AdminScreen.Login.route) {
            AdminLoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = { goLoggedIn() },
                onBackClick = if (standalone) {
                    null
                } else {
                    {
                        onExit?.invoke() ?: navController.popBackStack()
                        Unit
                    }
                }
            )
        }

        composable(AdminScreen.Dashboard.route) {
            AdminHomeScreen(
                repository = repository,
                onPendingClick = {
                    dealerTab = "pending"
                    navigateToTab(AdminScreen.Vendors.route)
                },
                onDealersClick = { navigateToTab(AdminScreen.Vendors.route) },
                onStockClick = { navigateToTab(AdminScreen.Manage.route) },
                onSupportClick = { navigateToTab(AdminScreen.OfficialMessages.route) },
                onCreateCampaign = { navController.navigate(AdminScreen.CampaignComposer.route) },
                onAppUpdateClick = { navController.navigate(AdminScreen.AppUpdate.route) },
                onDealerClick = { id -> navController.navigate(AdminScreen.DealerCrm.createRoute(id)) },
                onLogout = {
                    if (standalone) goLogin() else onExit?.invoke()
                },
                bottomBar = { BottomBar() },
            )
        }

        composable(AdminScreen.Vendors.route) {
            AdminDealersInboxScreen(
                repository = repository,
                onDealerClick = { id -> navController.navigate(AdminScreen.DealerCrm.createRoute(id)) },
                onBackToDealerMode = { onExit?.invoke() },
                bottomBar = { BottomBar() },
                initialTab = dealerTab,
                onMessage = { id -> navController.navigate(AdminScreen.OfficialThread.createRoute(id)) },
                onEdit = { id -> navController.navigate(AdminScreen.DealerCrm.createRoute(id, edit = true)) },
            )
        }

        composable(
            route = AdminScreen.DealerCrm.route,
            arguments = listOf(
                navArgument("vendorId") { type = NavType.IntType },
                navArgument("edit") { type = NavType.BoolType; defaultValue = false },
            ),
        ) { backStackEntry ->
            val vendorId = backStackEntry.arguments?.getInt("vendorId") ?: return@composable
            AdminDealerProfileScreen(
                dealerId = vendorId,
                repository = repository,
                onBack = { navController.popBackStack() },
                onMessage = { id -> navController.navigate(AdminScreen.OfficialThread.createRoute(id)) },
                bottomBar = { BottomBar() },
                startEditing = backStackEntry.arguments?.getBoolean("edit") == true,
            )
        }

        composable(AdminScreen.Manage.route) {
            AdminManageHubScreen(
                onStock = { navController.navigate(AdminScreen.Products.route) },
                onRequirements = { navController.navigate(AdminScreen.Requirements.route) },
                onShorts = { navController.navigate(AdminScreen.Shorts.route) },
                onWarnings = { navController.navigate(AdminScreen.Audit.route) },
                bottomBar = { BottomBar() },
            )
        }

        composable(AdminScreen.More.route) {
            AdminMoreHubScreen(
                onInvoices = { navController.navigate(AdminScreen.Invoices.route) },
                onInquiries = { navController.navigate(AdminScreen.Inquiries.route) },
                onGst = { navController.navigate(AdminScreen.Gst.route) },
                onAudit = { navController.navigate(AdminScreen.Audit.route) },
                onNotify = { navController.navigate(AdminScreen.NotifySettings.route) },
                onDailySummary = { navController.navigate(AdminScreen.DailySummary.route) },
                onBroadcast = { navController.navigate(AdminScreen.OfficialMessages.route) },
                onCampaigns = { navController.navigate(AdminScreen.Campaigns.route) },
                onAppUpdate = { navController.navigate(AdminScreen.AppUpdate.route) },
                onDealerMode = {
                    if (standalone) goLogin() else onExit?.invoke()
                },
                bottomBar = { BottomBar() },
            )
        }

        composable(AdminScreen.NotifySettings.route) {
            AdminNotifySettingsScreen(repository, onBack = { navController.popBackStack() }, bottomBar = { BottomBar() })
        }

        composable(AdminScreen.DailySummary.route) {
            AdminDailySummaryScreen(repository, onBack = { navController.popBackStack() }, bottomBar = { BottomBar() })
        }

        composable(AdminScreen.Shorts.route) {
            AdminShortsScreen(repository, onBack = { navController.popBackStack() }, bottomBar = { BottomBar() })
        }

        composable(AdminScreen.Gst.route) {
            var lines by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(listOf("Loading GST queue")) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                repository.gstQueue().onSuccess { queue ->
                    val unresolved = queue.unresolved.ifEmpty { queue.pending }
                    lines = (
                        unresolved.map {
                            val state = it.gstVerificationState.ifBlank { "pending" }.replace("_", " ")
                            "$state · ${it.shopName} · ${it.gstin}"
                        } +
                            queue.invalid.map { "Invalid · ${it.shopName} · ${it.gstin}" } +
                            queue.verified.map { "Verified · ${it.shopName}" }
                        ).ifEmpty { listOf("No GST records") }
                }
            }
            AdminSimpleListScreen("GST verification", lines, onBack = { navController.popBackStack() }, bottomBar = { BottomBar() })
        }

        composable(AdminScreen.Audit.route) {
            var lines by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(listOf("Loading audit log")) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                repository.auditLog().onSuccess { events ->
                    lines = events.map { "${it.createdAt} · ${it.admin} · ${it.action} ${it.target} ${it.targetId}" }.ifEmpty { listOf("No audit events") }
                }
            }
            AdminSimpleListScreen("Audit logs", lines, onBack = { navController.popBackStack() }, bottomBar = { BottomBar() })
        }

        composable(
            route = AdminScreen.VendorDetail.route,
            arguments = listOf(navArgument("vendorId") { type = NavType.IntType })
        ) { backStackEntry ->
            val vendorId = backStackEntry.arguments?.getInt("vendorId") ?: return@composable
            val detailViewModel = remember(vendorId) { AdminVendorDetailViewModel(repository) }
            AdminVendorDetailScreen(
                vendorId = vendorId,
                viewModel = detailViewModel,
                onBackClick = { navController.popBackStack() },
                onEditClick = { navController.navigate(AdminScreen.VendorForm.createRoute(vendorId)) },
                bottomBar = { BottomBar() }
            )
        }

        composable(
            route = AdminScreen.VendorForm.route,
            arguments = listOf(
                navArgument("vendorId") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStackEntry ->
            val vendorId = backStackEntry.arguments?.getString("vendorId")?.toIntOrNull()
            val formViewModel = remember(vendorId) { AdminVendorFormViewModel(repository) }
            AdminVendorFormScreen(
                vendorId = vendorId,
                viewModel = formViewModel,
                onBackClick = { navController.popBackStack() },
                onSaved = {
                    vendorsViewModel.refresh()
                    navController.popBackStack()
                }
            )
        }

        composable(AdminScreen.Chats.route) {
            AdminChatsScreen(
                viewModel = chatsViewModel,
                onChatClick = { left, right ->
                    navController.navigate(AdminScreen.ChatDetail.createRoute(left, right))
                },
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() }
            )
        }

        composable(
            route = AdminScreen.ChatDetail.route,
            arguments = listOf(
                navArgument("leftId") { type = NavType.IntType },
                navArgument("rightId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val leftId = backStackEntry.arguments?.getInt("leftId") ?: return@composable
            val rightId = backStackEntry.arguments?.getInt("rightId") ?: return@composable
            AdminChatDetailScreen(
                leftId = leftId,
                rightId = rightId,
                viewModel = chatsViewModel,
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() }
            )
        }

        composable(AdminScreen.Inquiries.route) {
            AdminInquiriesScreen(
                viewModel = inquiriesViewModel,
                onInquiryClick = { id -> navController.navigate(AdminScreen.InquiryDetail.createRoute(id)) },
                bottomBar = { BottomBar() }
            )
        }

        composable(
            route = AdminScreen.InquiryDetail.route,
            arguments = listOf(navArgument("inquiryId") { type = NavType.IntType })
        ) { backStackEntry ->
            val inquiryId = backStackEntry.arguments?.getInt("inquiryId") ?: return@composable
            AdminInquiryDetailScreen(
                inquiryId = inquiryId,
                viewModel = inquiriesViewModel,
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() }
            )
        }

        composable(AdminScreen.Invoices.route) {
            AdminInvoicesScreen(
                viewModel = invoicesViewModel,
                onInvoiceClick = { id -> navController.navigate(AdminScreen.InvoiceDetail.createRoute(id)) },
                bottomBar = { BottomBar() }
            )
        }

        composable(
            route = AdminScreen.InvoiceDetail.route,
            arguments = listOf(navArgument("invoiceId") { type = NavType.IntType })
        ) { backStackEntry ->
            val invoiceId = backStackEntry.arguments?.getInt("invoiceId") ?: return@composable
            AdminInvoiceDetailScreen(
                invoiceId = invoiceId,
                viewModel = invoicesViewModel,
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() }
            )
        }

        composable(AdminScreen.AppUpdate.route) {
            AdminAppUpdateScreen(
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() },
            )
        }

        composable(AdminScreen.Campaigns.route) {
            AdminCampaignHubScreen(
                repository = repository,
                onCreate = { navController.navigate(AdminScreen.CampaignComposer.route) },
                onBack = { navController.popBackStack() },
                bottomBar = { BottomBar() },
            )
        }

        composable(AdminScreen.CampaignComposer.route) {
            AdminCampaignComposerScreen(
                repository = repository,
                onBack = { navController.popBackStack() },
                bottomBar = { BottomBar() },
            )
        }

        composable(AdminScreen.OfficialMessages.route) {
            AdminOfficialMessagesScreen(
                repository = repository,
                onBackClick = { navController.popBackStack() },
                onOpenThread = { id -> navController.navigate(AdminScreen.OfficialThread.createRoute(id)) },
                bottomBar = { BottomBar() }
            )
        }

        composable(
            route = AdminScreen.OfficialThread.route,
            arguments = listOf(navArgument("dealerId") { type = NavType.IntType }),
        ) { backStackEntry ->
            val dealerId = backStackEntry.arguments?.getInt("dealerId") ?: return@composable
            AdminOfficialThreadScreen(
                dealerId = dealerId,
                repository = repository,
                onBack = { navController.popBackStack() },
                bottomBar = { BottomBar() },
            )
        }

        composable(AdminScreen.Products.route) {
            AdminProductsScreen(
                viewModel = productsViewModel,
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() }
            )
        }

        composable(AdminScreen.Requirements.route) {
            AdminRequirementsScreen(
                viewModel = requirementsViewModel,
                onRequirementClick = { id -> navController.navigate(AdminScreen.RequirementDetail.createRoute(id)) },
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() }
            )
        }

        composable(
            route = AdminScreen.RequirementDetail.route,
            arguments = listOf(navArgument("requirementId") { type = NavType.IntType })
        ) { backStackEntry ->
            val requirementId = backStackEntry.arguments?.getInt("requirementId") ?: return@composable
            AdminRequirementDetailScreen(
                requirementId = requirementId,
                viewModel = requirementsViewModel,
                onBackClick = { navController.popBackStack() },
                bottomBar = { BottomBar() }
            )
        }
    }
}
