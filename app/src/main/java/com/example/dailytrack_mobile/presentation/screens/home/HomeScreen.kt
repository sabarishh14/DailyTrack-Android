package com.example.dailytrack_mobile.presentation.screens.home

import com.example.dailytrack_mobile.presentation.components.FitText
import com.example.dailytrack_mobile.presentation.components.OneLineText
import com.example.dailytrack_mobile.presentation.components.LocalFloatingBarClearance
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.dailytrack_mobile.presentation.screens.money.AccountInfo
import com.example.dailytrack_mobile.presentation.screens.money.MoneyState
import com.example.dailytrack_mobile.presentation.screens.money.MoneyVM
import com.example.dailytrack_mobile.presentation.screens.money.components.formatShortened
import com.example.dailytrack_mobile.presentation.util.Dimens
import com.example.dailytrack_mobile.presentation.util.indianNumber
import com.example.dailytrack_mobile.presentation.util.formatMoney
import com.example.dailytrack_mobile.presentation.util.rupeeEquivalent
import com.example.dailytrack_mobile.presentation.util.CurrencyTotal
import com.example.dailytrack_mobile.presentation.util.Currencies
import com.example.dailytrack_mobile.presentation.util.splitsByCurrency
import java.time.Month
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle
import com.example.dailytrack_mobile.presentation.components.DailyTrackPullToRefreshBox
import com.example.dailytrack_mobile.presentation.components.transaction.BalanceLevel
import com.example.dailytrack_mobile.presentation.components.transaction.balanceLevel
import com.example.dailytrack_mobile.presentation.components.transaction.balanceLevelColor
import com.example.dailytrack_mobile.presentation.components.transaction.cardLevel
import com.example.dailytrack_mobile.presentation.components.AmountLimitDialog
import com.example.dailytrack_mobile.presentation.components.CardBudgetDialog
import com.example.dailytrack_mobile.presentation.components.transaction.bankColor
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.dailytrack_mobile.presentation.components.MonthYearPickerDialog

// ─────────────────────────────────────────────────────────────────────────────
// Shared accent colours (theme-agnostic, same pattern as ActivitiesScreen)
// ─────────────────────────────────────────────────────────────────────────────
private val GainGreen   = Color(0xFF2ECC71)
private val LossRed     = Color(0xFFE74C3C)

// Removed mock investments data

private data class FlowBreakdown(
    val label: String,
    val icon: ImageVector,
    val amount: Double
)

private fun getIconForAccount(accountName: String): ImageVector {
    return when {
        accountName.contains("Cash", ignoreCase = true) -> Icons.Default.Money
        accountName.contains("CC", ignoreCase = true) || accountName.contains("Credit", ignoreCase = true) -> Icons.Default.CreditCard
        else -> Icons.Default.AccountBalance
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────
private fun formatCurrency(amount: Double): String {
    val abs = Math.abs(amount)
    return when {
        abs >= 1_00_000 -> "₹%.2fL".format(abs / 1_00_000)
        abs >= 1_000    -> "₹%.2fK".format(abs / 1_000)
        else            -> "₹%.0f".format(abs)
    }
}

/** "₹12,34,567.89", Indian grouping. */
private fun formatCurrencyFull(amount: Double): String {
    val prefix = if (amount < 0) "-" else ""
    return "$prefix₹${indianNumber(Math.abs(amount), 2)}"
}

// ─────────────────────────────────────────────────────────────────────────────
// Main composable
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun HomeScreen(
    viewModel: HomeVM = hiltViewModel(),
    moneyViewModel: MoneyVM = hiltViewModel(),
    onNavigateToBudgets: () -> Unit = {},
    onNavigateToRoutines: () -> Unit = {},
    onNavigateToInvestments: () -> Unit = {},
    onNavigateToSabdekho: () -> Unit = {}
) {
    val homeState by viewModel.state.collectAsState()
    // Budgets live on the Money view model; grabbing the same shared instance
    // here (Hilt scopes it to the hosting Activity, same as AnalyticsScreen
    // does) avoids re-fetching anything just to show the summary card below.
    val moneyState by moneyViewModel.state.collectAsState()
    val dims = Dimens.current
    // Each section shows only if the user can see its data (ACCESS_CONTROL.md).
    val access = com.example.dailytrack_mobile.presentation.access.LocalAccess.current
    val canMoney = access.canView(com.example.dailytrack_mobile.data.local.auth.AccessModule.MONEY)
    val canInvest = access.canView(com.example.dailytrack_mobile.data.local.auth.AccessModule.INVEST)
    val canRoutines = access.canView(com.example.dailytrack_mobile.data.local.auth.AccessModule.GYM)
    val showBalances = access.balancesVisible
    val selectedMonth = homeState.selectedMonth
    val selectedYear = homeState.selectedYear

    val incomeFlows = remember(homeState.incomeByCategory) {
        homeState.incomeByCategory.map { (category, amount) ->
            FlowBreakdown(
                label = category,
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                amount = amount
            )
        }.sortedByDescending { it.amount }
    }
    val expenseFlows = remember(homeState.expenseByCategory) {
        homeState.expenseByCategory.map { (category, amount) ->
            FlowBreakdown(
                label = category,
                icon = Icons.AutoMirrored.Filled.TrendingDown,
                amount = amount
            )
        }.sortedByDescending { it.amount }
    }

    // Compute bank balance from API accounts (only balance_tracked accounts on main page)
    val apiBankBalance = homeState.totalBankBalance
    val apiAccounts = remember(homeState.accounts) {
        homeState.accounts.filter { it.balanceTracked }
    }
    val totalNetWorth = apiBankBalance + homeState.investmentTotalCurrent
    // No accounts yet: one card to add the first, instead of a page of empty money sections.
    val firstRun = canMoney && access.fullMoneyAccess && homeState.noAccounts

    val context = LocalContext.current
    // Coming back to the app on a new month moves "this month" along with it.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            viewModel.onAction(HomeAction.Resumed)
        }
    }
    LaunchedEffect(homeState.notice) {
        homeState.notice?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.onAction(HomeAction.ClearNotice)
        }
    }
    // A minimum is only useful if its alert can show, so ask when one is first set.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val askForAlerts = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val setMinBalance: (String, Double?) -> Unit = { account, min ->
        viewModel.onAction(HomeAction.SetMinBalance(account, min))
        if (min != null) askForAlerts()
    }
    val setCardBudget: (String, Double?) -> Unit = { account, budget ->
        viewModel.onAction(HomeAction.SetCardBudget(account, budget))
        if (budget != null) askForAlerts()
    }

    DailyTrackPullToRefreshBox(
        isRefreshing = homeState.isRefreshing,
        onRefresh = { viewModel.onAction(HomeAction.Refresh(forceRefresh = true)) },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                start  = dims.screenHorizontalPadding,
                end    = dims.screenHorizontalPadding,
                top    = dims.screenTopPadding,
                bottom = dims.screenBottomPadding + LocalFloatingBarClearance.current
            ),
            // Home is a stack of mostly-collapsed cards; tighter gaps keep all of them on one screen.
            verticalArrangement = Arrangement.spacedBy(dims.itemSpacingMedium)
        ) {
            // Without money, Home's own sections have little to say. So every page
            // there is becomes a big door instead, and the doors share the screen
            // evenly: one, two or three, it always looks full and the same.
            val sparse = !canMoney
            if (sparse) {
                val canSabdekho = access.canView(com.example.dailytrack_mobile.data.local.auth.AccessModule.SABDEKHO)
                val doors = listOfNotNull(
                    if (canInvest) HomeDoor.INVESTMENTS else null,
                    if (canRoutines) HomeDoor.ROUTINES else null,
                    if (canSabdekho) HomeDoor.SABDEKHO else null
                )
                if (doors.isEmpty()) item { NothingSharedCard() }
                val share = if (doors.size == 1) 0.6f else 0.86f / doors.size
                doors.forEach { door ->
                    item(key = door.name) {
                        val modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp).fillParentMaxHeight(share)
                        when (door) {
                            HomeDoor.INVESTMENTS -> PageDoor(
                                emoji = "📈",
                                title = "Investments",
                                subtitle = investmentsLine(
                                    isLoading = homeState.isLoading,
                                    empty = homeState.noInvestments,
                                    invested = homeState.investmentTotalInvested,
                                    current = homeState.investmentTotalCurrent
                                ),
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = onNavigateToInvestments,
                                modifier = modifier
                            )
                            HomeDoor.ROUTINES -> RoutinesDoor(onClick = onNavigateToRoutines, modifier = modifier)
                            HomeDoor.SABDEKHO -> PageDoor(
                                emoji = "🎬",
                                title = "SabDekho",
                                subtitle = "Films, shows & the diary",
                                accent = MaterialTheme.colorScheme.tertiary,
                                onClick = onNavigateToSabdekho,
                                modifier = modifier
                            )
                        }
                    }
                }
            }
            if (firstRun) item {
                com.example.dailytrack_mobile.presentation.screens.settings.components.FirstAccountCard(
                    onAdded = { viewModel.onAction(HomeAction.Refresh(forceRefresh = true)) }
                )
            }
            if (showBalances && !firstRun && !sparse) item {
                NetWorthSection(
                    totalBankBalance = apiBankBalance,
                    balancesByCurrency = homeState.bankBalancesByCurrency,
                    totalNetWorth = totalNetWorth,
                    accountCount = apiAccounts.size,
                    isLoading = homeState.isLoading,
                    isInvestFiltered = homeState.isInvestFiltered,
                    visibleInvestCount = homeState.visibleInvestCategoriesCount,
                    totalInvestCount = homeState.totalInvestCategoriesCount
                )
            }
            if (showBalances && !firstRun && !sparse) item {
                BankAccountsSection(
                    accounts = apiAccounts,
                    totalBankBalance = apiBankBalance,
                    balancesByCurrency = homeState.bankBalancesByCurrency,
                    isLoading = homeState.isLoading,
                    onSetMinBalance = if (access.fullMoneyAccess) setMinBalance else null,
                    onSetCardBudget = if (access.fullMoneyAccess) setCardBudget else null
                )
            }
            if (canRoutines && !sparse) item {
                com.example.dailytrack_mobile.presentation.screens.routines.RoutinesHomeCard(onClick = onNavigateToRoutines)
            }
            if (canMoney && !firstRun) item {
                BudgetsSummaryCard(
                    moneyState = moneyState,
                    onClick = onNavigateToBudgets
                )
            }
            if (canInvest && !homeState.noInvestments && !sparse) item {
                InvestmentPortfolioSection(
                    totalInvested = homeState.investmentTotalInvested,
                    totalCurrent  = homeState.investmentTotalCurrent,
                    isLoading     = homeState.isLoading,
                    isFiltered    = homeState.isInvestFiltered,
                    visibleCount  = homeState.visibleInvestCategoriesCount,
                    totalCount    = homeState.totalInvestCategoriesCount
                ) 
            }
            if (canMoney && !firstRun) item {
                FlowSection(
                    title         = "INCOME BY ACCOUNT",
                    flows         = incomeFlows,
                    isIncome      = true,
                    selectedMonth = selectedMonth,
                    selectedYear  = selectedYear,
                    onDateChange  = { m, y ->
                        viewModel.onAction(HomeAction.DateSelected(m, y))
                    }
                )
            }
            if (canMoney && !firstRun) item {
                FlowSection(
                    title         = "EXPENSES BY ACCOUNT",
                    flows         = expenseFlows,
                    isIncome      = false,
                    selectedMonth = selectedMonth,
                    selectedYear  = selectedYear,
                    onDateChange  = { m, y ->
                        viewModel.onAction(HomeAction.DateSelected(m, y))
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section 1 – Swipeable Balance & Net Worth Header Card (No Pagination)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NetWorthSection(
    totalBankBalance: Double,
    totalNetWorth: Double,
    /** Accounts in more than one currency: a figure for each, side by side. */
    balancesByCurrency: List<CurrencyTotal> = emptyList(),
    accountCount: Int,
    isLoading: Boolean,
    isInvestFiltered: Boolean = false,
    visibleInvestCount: Int = 0,
    totalInvestCount: Int = 0
) {
    val dims = Dimens.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    var isBalanceVisible by rememberSaveable { mutableStateOf(false) }

    SectionCard(
        onClick = { isBalanceVisible = !isBalanceVisible }
    ) {
        HorizontalPager(
            state    = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(vertical = dims.itemSpacingSmall),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (page == 0) {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.size(20.dp))
                        SectionLabel(text = "TOTAL BANK BALANCE")
                        Icon(
                            imageVector        = if (isBalanceVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (isBalanceVisible) "Hide balance" else "Show balance",
                            tint               = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier           = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(dims.itemSpacingMedium))
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            strokeCap = StrokeCap.Round,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        AnimatedContent(
                            targetState = isBalanceVisible,
                            label       = "BankBalanceVisibility"
                        ) { visible ->
                            if (!splitsByCurrency(balancesByCurrency)) {
                                FitText(
                                    text  = if (visible) formatCurrencyFull(totalBankBalance) else "₹XXXX",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize   = dims.fontSizeDisplayLarge,
                                        letterSpacing = if (visible) 0.sp else 2.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                // Like clocks for two cities: each currency's accounts in their own money.
                                val several = balancesByCurrency.size > 1
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    balancesByCurrency.forEach { total ->
                                        FitText(
                                            text  = if (visible) formatMoney(total.amount, total.currency)
                                                    else "${Currencies.symbol(total.currency)}XXXX",
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize   = if (several) dims.fontSizeDisplayLarge * 0.78f else dims.fontSizeDisplayLarge,
                                                letterSpacing = if (visible) 0.sp else 2.sp
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (visible) {
                                        Text(
                                            text  = "≈ ${formatCurrencyFull(totalBankBalance)} altogether",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text  = "$accountCount Linked Bank Accounts",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text  = if (isBalanceVisible) "· Tap to hide" else "· Tap to show",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    }
                } else {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.size(20.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SectionLabel(text = "NET WORTH")
                            if (isInvestFiltered) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "$visibleInvestCount/$totalInvestCount",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector        = if (isBalanceVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (isBalanceVisible) "Hide balance" else "Show balance",
                            tint               = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier           = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(dims.itemSpacingMedium))
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            strokeCap = StrokeCap.Round,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        AnimatedContent(
                            targetState = isBalanceVisible,
                            label       = "NetWorthVisibility"
                        ) { visible ->
                            FitText(
                                text  = if (visible) formatCurrencyFull(totalNetWorth) else "₹XXXX",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize   = dims.fontSizeDisplayLarge,
                                    letterSpacing = if (visible) 0.sp else 2.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text  = if (isInvestFiltered) "Banks · Cash · Investments ($visibleInvestCount/$totalInvestCount)" else "Banks · Cash · Investments",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text  = if (isBalanceVisible) "· Tap to hide" else "· Tap to show",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section 2 – Bank Accounts (Collapsible, List vs Cards Toggle)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BankAccountsSection(
    accounts: List<AccountInfo>,
    totalBankBalance: Double,
    /** Accounts in more than one currency: a total for each, side by side. */
    balancesByCurrency: List<CurrencyTotal> = emptyList(),
    isLoading: Boolean,
    /** Null for users who can't change account settings: cards then aren't tappable. */
    onSetMinBalance: ((String, Double?) -> Unit)? = null,
    onSetCardBudget: ((String, Double?) -> Unit)? = null
) {
    val dims = Dimens.current
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(true) }
    var editingMinFor by remember { mutableStateOf<AccountInfo?>(null) }
    var editingBudgetFor by remember { mutableStateOf<AccountInfo?>(null) }
    // In rupees: cards in another currency at today's rate.
    val cardsUsed = accounts.filter { it.isCreditCard }.sumOf {
        com.example.dailytrack_mobile.presentation.util.toRupees(it.usedThisMonth ?: 0.0, it.inrRate)
    }

    editingMinFor?.let { account ->
        MinBalanceDialog(
            account = account,
            onSave = { min ->
                onSetMinBalance?.invoke(account.account, min)
                editingMinFor = null
            },
            onDismiss = { editingMinFor = null }
        )
    }
    editingBudgetFor?.let { card ->
        CardBudgetDialog(
            card = card.account,
            usedThisMonth = card.budgetUsed,
            budget = card.monthlyBudget,
            currency = card.currency,
            onSave = { budget ->
                onSetCardBudget?.invoke(card.account, budget)
                editingBudgetFor = null
            },
            onDismiss = { editingBudgetFor = null }
        )
    }
    // A card has no balance to keep a floor under; it gets a monthly budget instead.
    val onAccountClick: ((AccountInfo) -> Unit)? = if (onSetMinBalance == null && onSetCardBudget == null) null else {
        { account: AccountInfo ->
            if (account.isCreditCard) {
                if (onSetCardBudget != null) editingBudgetFor = account
            } else if (onSetMinBalance != null) {
                editingMinFor = account
            }
        }
    }

    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(dims.itemSpacingLarge)) {
            // Header Row
            Row(
                modifier              = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                // The title gives way (wrapping) so what's on the right keeps its one line.
                SectionLabel(
                    text       = "BANK BALANCES",
                    isExpanded = isExpanded,
                    onClick    = { isExpanded = !isExpanded },
                    modifier   = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                )

                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text  = "${accounts.size} Accounts",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )

                    // Small toggle: Cards vs List
                    Surface(
                        shape  = RoundedCornerShape(8.dp),
                        color  = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier          = Modifier.padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Grid / Cards toggle
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isGridView) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication        = null
                                    ) { isGridView = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector        = Icons.Default.GridView,
                                    contentDescription = "Cards View",
                                    tint               = if (isGridView) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier           = Modifier.size(13.dp)
                                )
                            }
                            // List toggle
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (!isGridView) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication        = null
                                    ) { isGridView = false }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector        = Icons.AutoMirrored.Filled.List,
                                    contentDescription = "List View",
                                    tint               = if (!isGridView) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier           = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter   = fadeIn(animationSpec = tween(220, easing = LinearOutSlowInEasing)) +
                          expandVertically(
                              expandFrom = Alignment.Top,
                              animationSpec = tween(280, easing = FastOutSlowInEasing)
                          ),
                exit    = fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                          shrinkVertically(
                              shrinkTowards = Alignment.Top,
                              animationSpec = tween(240, easing = FastOutSlowInEasing)
                          )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(dims.itemSpacingLarge)) {
                    if (isLoading && accounts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = dims.itemSpacingLarge),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                strokeCap = StrokeCap.Round,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        AnimatedContent(
                            targetState = isGridView,
                            label       = "BankAccountsViewToggle"
                        ) { targetIsGrid ->
                            if (targetIsGrid) {
                                // 2-column grid of bank cards
                                val rows = accounts.chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(dims.itemSpacingMedium)) {
                                    rows.forEach { rowAccounts ->
                                        // Both cards in a row as tall as the taller, for when a name wraps.
                                        Row(
                                            modifier              = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                            horizontalArrangement = Arrangement.spacedBy(dims.itemSpacingMedium)
                                        ) {
                                            rowAccounts.forEach { account ->
                                                BankAccountCard(
                                                    account  = account,
                                                    onClick  = onAccountClick?.let { click -> { click(account) } },
                                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                                )
                                            }
                                            if (rowAccounts.size < 2) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Sleek list view of bank accounts
                                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                    accounts.forEachIndexed { idx, account ->
                                        BankAccountRow(account = account, onClick = onAccountClick?.let { click -> { click(account) } })
                                        if (idx < accounts.lastIndex) {
                                            HorizontalDivider(
                                                modifier  = Modifier.padding(vertical = dims.itemSpacingMedium),
                                                thickness = 0.5.dp,
                                                color     = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color     = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )

                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Text(
                            text  = "Total Balance",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!splitsByCurrency(balancesByCurrency)) {
                            Text(
                                text  = formatCurrencyFull(totalBankBalance),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            // Each currency's accounts in their own money, then all of it in rupees.
                            Column(horizontalAlignment = Alignment.End) {
                                balancesByCurrency.forEach { total ->
                                    Text(
                                        text  = formatMoney(total.amount, total.currency),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    text  = "≈ ${formatCurrencyFull(totalBankBalance)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    // Card spending stays out of the total: it's this month's, not money held.
                    if (cardsUsed > 0) {
                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(
                                text  = "Cards used this month",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text  = formatCurrencyFull(-cardsUsed),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BankAccountRow(account: AccountInfo, onClick: (() -> Unit)? = null) {
    val dims = Dimens.current
    val isCreditCard = account.isCreditCard
    val level = accountLevel(account)
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Row(
            modifier              = Modifier.weight(1f),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dims.itemSpacingLarge)
        ) {
            Box(
                modifier         = Modifier
                    .size(dims.avatarSizeMedium)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = if (isCreditCard) Icons.Default.CreditCard else Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint               = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier           = Modifier.size(dims.iconSizeSmall + 2.dp)
                )
            }
            Column {
                // Two lines before "…": a long bank name still reads in full at a big Display size.
                Text(
                    text     = account.account,
                    style    = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color    = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                AccountCaption(account, level)
            }
        }
        Spacer(modifier = Modifier.width(dims.itemSpacingMedium))
        // In another currency: its own amount, and the rupees under it.
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text     = formatMoney(shownAmount(account), account.currency),
                style    = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color    = if (level == null || level == BalanceLevel.OK) MaterialTheme.colorScheme.onSurface else balanceLevelColor(level),
                maxLines = 1,
                softWrap = false
            )
            rupeeEquivalent(shownAmount(account), account.currency, account.inrRate)?.let {
                Text(
                    text     = it,
                    style    = MaterialTheme.typography.labelSmall,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun BankAccountCard(
    account: AccountInfo,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dims = Dimens.current
    val isCreditCard = account.isCreditCard
    val level = accountLevel(account)
    Card(
        onClick   = onClick ?: {},
        enabled   = onClick != null,
        modifier  = modifier,
        shape     = RoundedCornerShape(12.dp),
        // Same look whether or not it's tappable (a disabled Card would fade).
        colors    = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface
        ),
        border    = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, disabledElevation = 0.dp)
    ) {
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(dims.itemSpacingLarge),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier         = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = if (isCreditCard) Icons.Default.CreditCard else Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint               = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier           = Modifier.size(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Two lines before "…": a long bank name still reads in full at a big Display size.
                Text(
                    text     = account.account,
                    style    = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color    = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                // The balance is never cut off: it shrinks a little to fit the card instead.
                OneLineText(
                    text     = formatMoney(shownAmount(account), account.currency),
                    style    = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color    = if (level == null || level == BalanceLevel.OK) MaterialTheme.colorScheme.primary else balanceLevelColor(level),
                    minFontSize = 10.sp
                )
                // In another currency: the rupees under its own amount.
                rupeeEquivalent(shownAmount(account), account.currency, account.inrRate)?.let {
                    OneLineText(
                        text     = it,
                        style    = MaterialTheme.typography.labelSmall,
                        color    = MaterialTheme.colorScheme.onSurfaceVariant,
                        minFontSize = 9.sp
                    )
                }
                AccountCaption(account, level)
            }
        }
    }
}

/** What an account shows: a card's spending this month as a negative, otherwise its balance. */
private fun shownAmount(account: AccountInfo): Double =
    if (account.isCreditCard) -(account.usedThisMonth ?: 0.0) else account.balance

/** How near an account is to its minimum, or a card to its budget; null when neither is set. */
private fun accountLevel(account: AccountInfo): BalanceLevel? =
    if (account.isCreditCard) account.monthlyBudget?.let { cardLevel(account.budgetUsed, it) }
    else account.minBalance?.let { balanceLevel(account.balance, it) }

@Composable
private fun AccountCaption(account: AccountInfo, level: BalanceLevel?) =
    if (account.isCreditCard) CardBudgetCaption(account, level) else MinBalanceCaption(account, level)

/** "Used this month", or against a budget: "of ₹20,000 budget" with a bar, "⚠ ₹1,200 over ₹20,000 budget". */
@Composable
private fun CardBudgetCaption(card: AccountInfo, level: BalanceLevel?) {
    val used = card.budgetUsed
    val budget = card.monthlyBudget
    val color = if (level == null || level == BalanceLevel.OK) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    else balanceLevelColor(level)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = when {
                budget == null -> "Used this month"
                level == BalanceLevel.DANGER -> "⚠ ${formatMoney(used - budget, card.currency)} over ${formatMoney(budget, card.currency)} budget"
                else -> "of ${formatMoney(budget, card.currency)} budget"
            },
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (budget != null) {
            LinearProgressIndicator(
                progress = { (used / budget).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = if (level == null || level == BalanceLevel.OK) MaterialTheme.colorScheme.primary else balanceLevelColor(level),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
        }
    }
}

/** "Min ₹2,000", or "⚠ ₹150 under ₹2,000 min" once the balance is below it. */
@Composable
private fun MinBalanceCaption(account: AccountInfo, level: BalanceLevel?) {
    val min = account.minBalance ?: return
    Text(
        text = if (level == BalanceLevel.DANGER) "⚠ ${formatMoney(min - account.balance, account.currency)} under ${formatMoney(min, account.currency)} min"
        else "Min ${formatMoney(min, account.currency)}",
        style = MaterialTheme.typography.labelSmall,
        color = if (level == null || level == BalanceLevel.OK) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
        else balanceLevelColor(level),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/** Set, change or remove the balance an account shouldn't drop below. */
@Composable
private fun MinBalanceDialog(
    account: AccountInfo,
    onSave: (Double?) -> Unit,
    onDismiss: () -> Unit
) = AmountLimitDialog(
    account = account.account,
    icon = Icons.Default.AccountBalance,
    title = "Minimum for ${account.account}",
    explanation = "Get an alert when a transaction takes this account below it. " +
        "Balance now: ${formatMoney(account.balance, account.currency)}.",
    current = account.minBalance,
    placeholder = "2000",
    currency = account.currency,
    onSave = onSave,
    onDismiss = onDismiss
)

// ─────────────────────────────────────────────────────────────────────────────
// Budgets — a small teaser card under Bank Accounts that redirects to the
// dedicated Budgets screen rather than trying to fit the full breakdown here.
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun BudgetsSummaryCard(
    moneyState: MoneyState,
    onClick: () -> Unit
) {
    val dims = Dimens.current
    val hasBudgets = moneyState.hasBudgets
    val overCount = moneyState.budgetsOverLimitCount
    // Budgets come in with the rest of the first Money load; until that
    // finishes, an empty map here means "not fetched yet", not "none set" —
    // show a spinner instead of flashing the empty-state copy first.
    val isLoading = moneyState.isLoading && moneyState.budgets.isEmpty()

    val subtitle = when {
        !hasBudgets -> "Set monthly limits per category"
        overCount > 0 -> "$overCount ${if (overCount == 1) "category" else "categories"} over limit this month"
        else -> "${formatShortened(moneyState.totalBudgetSpent)} of ${formatShortened(moneyState.totalBudgetLimit)} spent this month"
    }
    val subtitleColor = if (overCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(dims.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dims.cardInnerPadding, vertical = dims.cardInnerPadding * 0.6f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(dims.avatarSizeMedium)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(dims.iconSizeSmall + 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(dims.itemSpacingLarge))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Budgets",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 1.5.dp,
                            strokeCap = StrokeCap.Round,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Loading...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Open Budgets",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(dims.iconSizeSmall)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section 3 – Investment Portfolio (Collapsible on tapping name)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun InvestmentPortfolioSection(
    totalInvested: Double,
    totalCurrent: Double,
    isLoading: Boolean = false,
    isFiltered: Boolean = false,
    visibleCount: Int = 0,
    totalCount: Int = 0
) {
    val dims = Dimens.current
    val totalReturns = totalCurrent - totalInvested
    val isOverallGain   = totalReturns >= 0
    val overallColor    = if (isOverallGain) GainGreen else LossRed
    val totalReturnsPct = if (totalInvested == 0.0) 0.0 else (totalReturns / totalInvested) * 100.0
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(dims.itemSpacingLarge)) {
            Row(
                modifier              = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SectionLabel(
                        text       = "INVESTMENT PORTFOLIO",
                        isExpanded = isExpanded,
                        onClick    = { isExpanded = !isExpanded },
                        modifier   = Modifier.weight(1f, fill = false)
                    )
                    if (isFiltered) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "$visibleCount/$totalCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter   = fadeIn(animationSpec = tween(220, easing = LinearOutSlowInEasing)) +
                          expandVertically(
                              expandFrom = Alignment.Top,
                              animationSpec = tween(280, easing = FastOutSlowInEasing)
                          ),
                exit    = fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                          shrinkVertically(
                              shrinkTowards = Alignment.Top,
                              animationSpec = tween(240, easing = FastOutSlowInEasing)
                          )
            ) {
                if (isLoading && totalInvested == 0.0 && totalCurrent == 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = dims.itemSpacingLarge),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            strokeCap = StrokeCap.Round,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    // 2x2 Grid of metric cards
                    Column(verticalArrangement = Arrangement.spacedBy(dims.itemSpacingMedium)) {
                    // Row 1: Invested & Current
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(dims.itemSpacingMedium)
                    ) {
                        PortfolioMetricCard(
                            label    = "Invested",
                            value    = formatCurrencyFull(totalInvested),
                            modifier = Modifier.weight(1f)
                        )
                        PortfolioMetricCard(
                            label    = "Current",
                            value    = formatCurrencyFull(totalCurrent),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Row 2: Returns & Total Return %
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(dims.itemSpacingMedium)
                    ) {
                        PortfolioMetricCard(
                            label      = "Returns",
                            value      = "${if (isOverallGain) "+" else ""}${formatCurrencyFull(totalReturns)}",
                            valueColor = overallColor,
                            modifier   = Modifier.weight(1f)
                        )
                        PortfolioMetricCard(
                            label      = "Total Return %",
                            value      = "%s%.2f%%".format(if (isOverallGain) "+" else "", totalReturnsPct),
                            valueColor = overallColor,
                            icon       = if (isOverallGain) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            modifier   = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun PortfolioMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    icon: ImageVector? = null
) {
    val dims = Dimens.current
    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
        ),
        border    = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .padding(dims.itemSpacingLarge),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text  = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector        = icon,
                        contentDescription = null,
                        tint               = valueColor,
                        modifier           = Modifier.size(16.dp)
                    )
                }
                Text(
                    text     = value,
                    style    = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color    = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Sections 4 & 5 – Income / Expense breakdown (Collapsible, Month/Year Filter)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FlowSection(
    title: String,
    flows: List<FlowBreakdown>,
    isIncome: Boolean,
    selectedMonth: Month,
    selectedYear: Int,
    onDateChange: (Month, Int) -> Unit
) {
    val dims = Dimens.current
    val accentColor = if (isIncome) GainGreen else LossRed
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    SectionCard {
        Column(verticalArrangement = Arrangement.spacedBy(dims.itemSpacingLarge)) {
            // Header row with Section Label and Month/Year filter pill
            Row(
                modifier              = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                // The title gives way (wrapping) so the month pill keeps its one line;
                // otherwise a big Display size left it a letter per line.
                SectionLabel(
                    text       = title,
                    isExpanded = isExpanded,
                    onClick    = { isExpanded = !isExpanded },
                    modifier   = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                )

                Surface(
                    onClick = { showDatePicker = true },
                    shape   = RoundedCornerShape(8.dp),
                    color   = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f),
                    border  = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier              = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector        = Icons.Default.CalendarMonth,
                            contentDescription = "Select Month & Year",
                            tint               = MaterialTheme.colorScheme.primary,
                            modifier           = Modifier.size(13.dp)
                        )
                        Text(
                            text  = "${selectedMonth.getDisplayName(TextStyle.SHORT, Locale.getDefault())} $selectedYear",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector        = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint               = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier           = Modifier.size(14.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter   = fadeIn(animationSpec = tween(220, easing = LinearOutSlowInEasing)) +
                          expandVertically(
                              expandFrom = Alignment.Top,
                              animationSpec = tween(280, easing = FastOutSlowInEasing)
                          ),
                exit    = fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                          shrinkVertically(
                              shrinkTowards = Alignment.Top,
                              animationSpec = tween(240, easing = FastOutSlowInEasing)
                          )
            ) {
                FlowBlock(label = if (isIncome) "Inflow" else "Outflow", flows = flows, accentColor = accentColor)
            }
        }
    }

    if (showDatePicker) {
        MonthYearPickerDialog(
            selectedMonth = selectedMonth,
            selectedYear  = selectedYear,
            onDismiss     = { showDatePicker = false },
            onSelected    = { m, y ->
                showDatePicker = false
                onDateChange(m ?: selectedMonth, y)
            }
        )
    }
}

/** "Total Inflow ₹X" and the accounts it came through. */
@Composable
private fun FlowBlock(label: String, flows: List<FlowBreakdown>, accentColor: Color) {
    val dims = Dimens.current
    Column(verticalArrangement = Arrangement.spacedBy(dims.itemSpacingMedium)) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Text(
                text  = "Total $label",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text  = formatCurrencyFull(flows.sumOf { it.amount }),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }
        flows.forEachIndexed { idx, flow ->
            if (idx > 0) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color     = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
            }
            FlowRow(flow = flow, accentColor = accentColor)
        }
    }
}

@Composable
private fun FlowRow(flow: FlowBreakdown, accentColor: Color) {
    val dims = Dimens.current
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        // The name takes what the amount leaves (wrapping if it must); the amount stays on one line.
        Row(
            modifier              = Modifier.weight(1f),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dims.itemSpacingLarge)
        ) {
            Box(
                modifier         = Modifier
                    .size(dims.avatarSizeSmall)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = flow.icon,
                    contentDescription = null,
                    tint               = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier           = Modifier.size(dims.iconSizeSmall)
                )
            }
            Text(
                text  = flow.label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.width(dims.itemSpacingMedium))
        Text(
            text  = if (flow.amount == 0.0) "—" else formatCurrencyFull(flow.amount),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (flow.amount == 0.0) MaterialTheme.colorScheme.onSurfaceVariant
                    else accentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// Reusable building blocks
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val dims = Dimens.current
    if (onClick != null) {
        Card(
            onClick   = onClick,
            modifier  = Modifier.fillMaxWidth().then(modifier),
            shape     = RoundedCornerShape(dims.cardCornerRadius),
            colors    = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dims.cardInnerPadding, vertical = dims.cardInnerPadding * 0.7f),
                content  = content
            )
        }
    } else {
        Card(
            modifier  = Modifier.fillMaxWidth().then(modifier),
            shape     = RoundedCornerShape(dims.cardCornerRadius),
            colors    = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dims.cardInnerPadding, vertical = dims.cardInnerPadding * 0.7f),
                content  = content
            )
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    isExpanded: Boolean? = null,
    onClick: (() -> Unit)? = null
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded == true) 0f else -90f,
        animationSpec = tween(250, easing = FastOutSlowInEasing),
        label = "sectionChevronRotation"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = if (onClick != null) {
            modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null
                ) { onClick() }
        } else modifier
    ) {
        // Weighted so a long title wraps instead of pushing the chevron out.
        Text(
            text     = text,
            style    = MaterialTheme.typography.labelLarge.copy(
                fontWeight    = FontWeight.Bold,
                letterSpacing = 1.5.sp
            ),
            color    = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (isExpanded != null) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation)
            )
        }
    }
}

private enum class HomeDoor { INVESTMENTS, ROUTINES, SABDEKHO }

/** "₹12.34L · +8.2%": what it's worth now, and how it's done overall. */
private fun investmentsLine(isLoading: Boolean, empty: Boolean, invested: Double, current: Double): String = when {
    isLoading && current == 0.0 -> "Loading…"
    empty || current == 0.0 -> "Nothing invested yet"
    invested <= 0.0 -> formatCurrency(current)
    else -> {
        val pct = (current - invested) / invested * 100
        "${formatCurrency(current)} · ${if (pct >= 0) "+" else "−"}${"%.1f".format(Math.abs(pct))}%"
    }
}

/**
 * A page's door on a sparse Home: its colour washing up from the bottom, a big
 * emoji, the name in the heading font, a line about it. Fills whatever height
 * Home gives it.
 */
@Composable
private fun PageDoor(
    emoji: String,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dims = Dimens.current
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(dims.cardCornerRadius + 4.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to accent.copy(alpha = 0.22f)
                    )
                )
                .padding(dims.cardInnerPadding)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, style = MaterialTheme.typography.headlineSmall)
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Open $title",
                        tint = colors.surface
                    )
                }
            }
        }
    }
}

/** Routines' door, with today's progress on it. */
@Composable
private fun RoutinesDoor(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: com.example.dailytrack_mobile.presentation.screens.routines.RoutinesVM = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val stats = state.todayStats
    val streak = state.perfectDays?.current ?: 0
    val streakPart = if (streak >= 2) " · 🔥 $streak" else ""
    PageDoor(
        emoji = "🌱",
        title = "Routines",
        subtitle = when {
            state.isLoading -> "Loading…"
            state.routines.isEmpty() -> "Habits & challenges"
            stats == null || stats.total == 0 -> "Nothing due today$streakPart"
            stats.done == stats.total -> "All done today 🎉$streakPart"
            else -> "${stats.done} of ${stats.total} done today$streakPart"
        },
        accent = MaterialTheme.colorScheme.primary,
        onClick = onClick,
        modifier = modifier
    )
}

/** Home for someone with nothing shared with them at all. */
@Composable
private fun NothingSharedCard(hasOtherPages: Boolean = false) {
    val dims = Dimens.current
    Card(
        shape = RoundedCornerShape(dims.cardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dims.cardInnerPadding, vertical = dims.cardInnerPadding * 2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = if (hasOtherPages) "👋" else "🔒", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = if (hasOtherPages) "Your pages are in the bar below" else "Nothing shared with you yet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasOtherPages) "The owner has shared some sections of DailyTrack with you."
                else "Your account is active, but the owner hasn't given you access to any pages yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
