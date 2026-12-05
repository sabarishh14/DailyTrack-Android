package com.example.dailytrack_mobile.presentation.screens.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Money
import androidx.compose.material3.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dailytrack_mobile.presentation.components.rememberSheetHeight
import com.example.dailytrack_mobile.presentation.screens.money.AccountInfo
import com.example.dailytrack_mobile.presentation.screens.settings.SyncTaskState
import com.example.dailytrack_mobile.presentation.util.Currencies
import com.example.dailytrack_mobile.presentation.util.Dimens
import kotlin.math.abs

// ─────────────────────────────────────────────────────────────────────────────
// Reconcile Balances Sheet — compares each tracked account's ledger balance
// against the real balance (scanned from UPI screenshots in Drive, or typed in
// by tapping the account), and flags whether money needs to move in or out to
// bring them back in sync.
// ─────────────────────────────────────────────────────────────────────────────

private enum class ReconcileStatus { MATCHED, INCREASE, REDUCE, NOT_SCANNED }

private fun statusFor(tracked: Double, real: Double?): ReconcileStatus {
    if (real == null) return ReconcileStatus.NOT_SCANNED
    val diff = tracked - real
    return when {
        abs(diff) < 0.01 -> ReconcileStatus.MATCHED
        diff < 0 -> ReconcileStatus.REDUCE
        else -> ReconcileStatus.INCREASE
    }
}

private val reconcilePalette = listOf(
    Color(0xFF6C63FF), Color(0xFF00BFA6), Color(0xFFFF6B6B),
    Color(0xFFFFA94D), Color(0xFF4DABF7), Color(0xFFB197FC)
)

private fun accentFor(account: String): Color =
    reconcilePalette[abs(account.hashCode()) % reconcilePalette.size]

private fun iconFor(account: String): ImageVector = when {
    account.contains("Cash", ignoreCase = true) -> Icons.Default.Money
    account.contains("CC", ignoreCase = true) || account.contains("Credit", ignoreCase = true) -> Icons.Default.CreditCard
    else -> Icons.Default.AccountBalance
}

/** In the account's currency. */
private fun formatAmount(amount: Double, currency: String): String =
    com.example.dailytrack_mobile.presentation.util.formatMoney(amount, currency)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReconcileBalancesSheet(
    accounts: List<AccountInfo>,
    isLoadingAccounts: Boolean,
    scanTask: SyncTaskState,
    onScanClicked: () -> Unit,
    onDismiss: () -> Unit,
    /** What happened to the last real balance typed in. */
    note: String? = null,
    /** Saves what the bank shows for an account; null clears it. */
    onSetRealBalance: ((account: String, real: Double?) -> Unit)? = null
) {
    val dims = Dimens.current
    val haptic = LocalHapticFeedback.current
    var typing by remember { mutableStateOf<AccountInfo?>(null) }
    val trackedAccounts = remember(accounts) { accounts.filter { it.balanceTracked } }
    val matchedCount = remember(trackedAccounts) {
        trackedAccounts.count { statusFor(it.balance, it.realBalance) == ReconcileStatus.MATCHED }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        contentWindowInsets = com.example.dailytrack_mobile.presentation.components.SheetContentInsets,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    ) {
        // Sized to its content, capped so a long account list scrolls instead of
        // covering the screen — a few accounts shouldn't leave the sheet half empty.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = rememberSheetHeight(0.85f))
                .padding(
                    start = dims.screenHorizontalPadding,
                    end = dims.screenHorizontalPadding,
                    bottom = dims.itemSpacingLarge
                )
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Reconcile Balances",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (trackedAccounts.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "$matchedCount/${trackedAccounts.size} matched",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (onSetRealBalance != null)
                            "Tracked ledger vs. what the bank shows: read from your UPI screenshots, or tap an account to type it."
                        else "Tracked ledger vs. the balance last read from your UPI screenshots.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (note != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(dims.itemSpacingMedium))

            // Scan action
            val scanSubtitleColor = when {
                scanTask.isRunning -> MaterialTheme.colorScheme.primary
                scanTask.isSuccess == true -> Color(0xFF2ECC71)
                scanTask.isSuccess == false -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                onClick = {
                    if (!scanTask.isRunning) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onScanClicked()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (scanTask.isRunning) {
                                LoadingIndicator(modifier = Modifier.size(18.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Scan Screenshots",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = scanTask.message ?: "Read balances from UPI screenshots in Drive",
                                style = MaterialTheme.typography.labelSmall,
                                color = scanSubtitleColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(dims.itemSpacingMedium))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            Spacer(modifier = Modifier.height(dims.itemSpacingMedium))

            // fill = false: takes only the rows' height, and shrinks to scroll once the cap is hit.
            Box(modifier = Modifier.weight(1f, fill = false)) {
                when {
                    isLoadingAccounts && trackedAccounts.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                    trackedAccounts.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No tracked accounts yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(trackedAccounts, key = { it.account }) { account ->
                                ReconcileAccountRow(
                                    account = account,
                                    onClick = onSetRealBalance?.let { { typing = account } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    typing?.let { account ->
        RealBalanceDialog(
            account = account,
            onSave = { real ->
                onSetRealBalance?.invoke(account.account, real)
                typing = null
            },
            onDismiss = { typing = null }
        )
    }
}

/** What the bank shows for [account]: type it, change it, or clear it. */
@Composable
private fun RealBalanceDialog(account: AccountInfo, onSave: (Double?) -> Unit, onDismiss: () -> Unit) {
    fun plain(v: Double?) = v?.let { if (it % 1.0 == 0.0) "%.0f".format(it) else "%.2f".format(it) } ?: ""
    var text by remember { mutableStateOf(plain(account.realBalance)) }
    val value = text.trim().toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(account.account) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "What the bank app shows for it. Reconcile compares it with the tracked " +
                        "${formatAmount(account.balance, account.currency)}; the tracked balance stays as it is.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { new ->
                        val c = new.filter { it.isDigit() || it == '.' }
                        if (c.count { it == '.' } <= 1) text = c.take(15)
                    },
                    label = { Text("Real balance") },
                    prefix = { Text(Currencies.symbol(account.currency)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }, enabled = value != null) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (account.realBalance != null) {
                    TextButton(onClick = { onSave(null) }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun ReconcileAccountRow(account: AccountInfo, onClick: (() -> Unit)? = null) {
    val status = statusFor(account.balance, account.realBalance)
    val accent = accentFor(account.account)
    val shape = RoundedCornerShape(14.dp)
    val color = MaterialTheme.colorScheme.surfaceContainerHigh
    val border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = color, border = border, modifier = Modifier.fillMaxWidth()) {
            ReconcileRowContent(account, status, accent)
        }
    } else {
        Surface(shape = shape, color = color, border = border, modifier = Modifier.fillMaxWidth()) {
            ReconcileRowContent(account, status, accent)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReconcileRowContent(account: AccountInfo, status: ReconcileStatus, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconFor(account.account),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = account.account,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                // Wraps the bank's figure under the tracked one when large text leaves no room.
                FlowRow(
                    itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatAmount(account.balance, account.currency),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (account.realBalance != null) {
                        Text(
                            text = "→ " + formatAmount(account.realBalance, account.currency),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        ReconcileStatusChip(status = status, diff = abs(account.balance - (account.realBalance ?: account.balance)), currency = account.currency)
    }
}

@Composable
private fun ReconcileStatusChip(status: ReconcileStatus, diff: Double, currency: String) {
    val (label, color, icon) = when (status) {
        ReconcileStatus.MATCHED -> Triple("Matched", Color(0xFF2ECC71), Icons.Default.CheckCircle)
        ReconcileStatus.INCREASE -> Triple("Add ${formatAmount(diff, currency)}", Color(0xFF4DABF7), Icons.AutoMirrored.Filled.TrendingUp)
        ReconcileStatus.REDUCE -> Triple("Remove ${formatAmount(diff, currency)}", MaterialTheme.colorScheme.error, Icons.AutoMirrored.Filled.TrendingDown)
        ReconcileStatus.NOT_SCANNED -> Triple("Not set", MaterialTheme.colorScheme.onSurfaceVariant, Icons.Default.HourglassEmpty)
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = color
            )
        }
    }
}
