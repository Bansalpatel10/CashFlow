@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.cashflow.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cashflow.app.data.Account
import com.cashflow.app.data.Category
import com.cashflow.app.data.T
import com.cashflow.app.data.Txn
import com.cashflow.app.ui.theme.Money
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// ------------------------------------------------------------------ icon & colour catalogues

val ICONS: Map<String, ImageVector> = linkedMapOf(
    "restaurant" to Icons.Filled.Restaurant,
    "coffee" to Icons.Filled.Coffee,
    "groceries" to Icons.Filled.LocalGroceryStore,
    "car" to Icons.Filled.DirectionsCar,
    "fuel" to Icons.Filled.LocalGasStation,
    "shopping" to Icons.Filled.ShoppingCart,
    "clothes" to Icons.Filled.Checkroom,
    "bolt" to Icons.Filled.Bolt,
    "wifi" to Icons.Filled.Wifi,
    "phone" to Icons.Filled.PhoneAndroid,
    "apartment" to Icons.Filled.Apartment,
    "home" to Icons.Filled.Home,
    "health" to Icons.Filled.LocalHospital,
    "fitness" to Icons.Filled.FitnessCenter,
    "movie" to Icons.Filled.Movie,
    "games" to Icons.Filled.SportsEsports,
    "school" to Icons.Filled.School,
    "flight" to Icons.Filled.Flight,
    "repeat" to Icons.Filled.Repeat,
    "care" to Icons.Filled.Face,
    "kids" to Icons.Filled.ChildCare,
    "pets" to Icons.Filled.Pets,
    "gift" to Icons.Filled.CardGiftcard,
    "payments" to Icons.Filled.Payments,
    "work" to Icons.Filled.Work,
    "trending" to Icons.Filled.TrendingUp,
    "bank" to Icons.Filled.AccountBalance,
    "savings" to Icons.Filled.Savings,
    "receipt" to Icons.Filled.Receipt,
    "category" to Icons.Filled.Category
)

fun iconFor(key: String?): ImageVector = ICONS[key] ?: Icons.Filled.Category

val PALETTE: List<Long> = listOf(
    0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5E35B1, 0xFF3949AB, 0xFF1E88E5, 0xFF039BE5, 0xFF00ACC1,
    0xFF00897B, 0xFF43A047, 0xFF7CB342, 0xFFFDD835, 0xFFFB8C00, 0xFFF4511E, 0xFF6D4C41, 0xFF757575
)

val ACCOUNT_TYPES = listOf(
    "CASH" to "Cash",
    "BANK" to "Bank account",
    "CARD" to "Credit card",
    "WALLET" to "Wallet / UPI",
    "SAVINGS" to "Savings"
)

fun accountTypeLabel(type: String) = ACCOUNT_TYPES.firstOrNull { it.first == type }?.second ?: "Account"

fun accountIcon(type: String): ImageVector = when (type) {
    "CASH" -> Icons.Filled.Payments
    "BANK" -> Icons.Filled.AccountBalance
    "CARD" -> Icons.Filled.CreditCard
    "WALLET" -> Icons.Filled.PhoneAndroid
    else -> Icons.Filled.Savings
}

// ------------------------------------------------------------------ small building blocks

@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    CenterAlignedTopAppBar(
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            }
        },
        actions = actions
    )
}

@Composable
fun MonthSwitcher(ym: YearMonth, onChange: (YearMonth) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = { onChange(ym.minusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(
            ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = { onChange(ym.plusMonths(1)) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        action?.invoke()
    }
}

@Composable
fun IconBadge(icon: ImageVector, color: Color, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun usageColor(ratio: Double): Color = when {
    ratio >= 1.0 -> Money.expense
    ratio >= 0.8 -> Money.warning
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun UsageBar(ratio: Double, modifier: Modifier = Modifier, color: Color = usageColor(ratio)) {
    LinearProgressIndicator(
        progress = { ratio.coerceIn(0.0, 1.0).toFloat() },
        modifier = modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ------------------------------------------------------------------ inputs

@Composable
fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { o ->
            FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) })
        }
    }
}

@Composable
fun <T> PickerField(
    label: String,
    selected: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            Modifier.matchParentSize().clip(MaterialTheme.shapes.small).clickable { open = true }
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(
                    text = { Text(optionLabel(o)) },
                    onClick = { onSelect(o); open = false }
                )
            }
        }
    }
}

@Composable
fun AmountField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    prefix: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { s ->
            if (s.isEmpty() || Regex("^\\d{0,9}(\\.\\d{0,2})?$").matches(s)) onChange(s)
        },
        label = { Text(label) },
        prefix = { Text(prefix) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun DatePickerField(
    label: String,
    date: LocalDate,
    onChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedTextField(
            value = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            Modifier.matchParentSize().clip(MaterialTheme.shapes.small).clickable { open = true }
        )
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
fun ColorRow(selected: Long, onSelect: (Long) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PALETTE.forEach { c ->
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .then(
                        if (c == selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        else Modifier
                    )
                    .clickable { onSelect(c) }
            )
        }
    }
}

// ------------------------------------------------------------------ transaction row

@Composable
fun TxnRow(
    t: Txn,
    category: Category?,
    account: Account?,
    toAccount: Account?,
    symbol: String,
    onClick: () -> Unit
) {
    val isTransfer = t.type == T.TRANSFER
    val title = if (isTransfer) "Transfer" else category?.name ?: "Uncategorised"
    val icon = if (isTransfer) Icons.Filled.SwapHoriz else iconFor(category?.icon)
    val badgeColor = when {
        isTransfer -> Money.transfer
        category != null -> Color(category.color)
        else -> MaterialTheme.colorScheme.outline
    }
    val subtitle = if (isTransfer) {
        "${account?.name ?: "?"} → ${toAccount?.name ?: "?"}" + if (t.note.isNotBlank()) " · ${t.note}" else ""
    } else {
        (account?.name ?: "") + if (t.note.isNotBlank()) " · ${t.note}" else ""
    }
    val amountColor = when (t.type) {
        T.INCOME -> Money.income
        T.EXPENSE -> Money.expense
        else -> Money.transfer
    }
    val sign = when (t.type) {
        T.INCOME -> "+"
        T.EXPENSE -> "-"
        else -> ""
    }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon, badgeColor)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            sign + com.cashflow.app.data.money(t.amount, symbol),
            color = amountColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ------------------------------------------------------------------ charts

@Composable
fun DonutChart(
    slices: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 26.dp,
    center: @Composable () -> Unit
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            val sw = strokeWidth.toPx()
            val total = slices.sumOf { it.second.toDouble() }.toFloat()
            if (total <= 0f) {
                drawArc(track, 0f, 360f, false, style = Stroke(sw))
            } else {
                var start = -90f
                slices.forEach { (c, v) ->
                    val sweep = v / total * 360f
                    drawArc(c, start, (sweep - 1.5f).coerceAtLeast(0.5f), false, style = Stroke(sw))
                    start += sweep
                }
            }
        }
        center()
    }
}

@Composable
fun BarChart(
    labels: List<String>,
    income: List<Double>,
    expense: List<Double>,
    modifier: Modifier = Modifier
) {
    val incomeColor = Money.income
    val expenseColor = Money.expense
    val axis = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val max = maxOf(income.maxOrNull() ?: 0.0, expense.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
            val groupW = size.width / labels.size
            val barW = groupW * 0.28f
            val corner = CornerRadius(4.dp.toPx())
            drawLine(axis, Offset(0f, size.height), Offset(size.width, size.height), 2f)
            for (i in labels.indices) {
                val cx = groupW * i + groupW / 2
                val ih = (income[i] / max * (size.height - 4f)).toFloat()
                val eh = (expense[i] / max * (size.height - 4f)).toFloat()
                drawRoundRect(incomeColor, Offset(cx - barW - 2f, size.height - ih), Size(barW, ih), corner)
                drawRoundRect(expenseColor, Offset(cx + 2f, size.height - eh), Size(barW, eh), corner)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
