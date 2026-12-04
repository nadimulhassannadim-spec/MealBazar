package com.mealbazar.app

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)
private val monthFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

private fun money(value: Double): String = String.format(Locale.US, "%.2f", value)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val state = MessState(Store(applicationContext))
        setContent {
            MealBazarTheme {
                MealBazarApp(state)
            }
        }
    }
}

@Composable
private fun MealBazarTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

private enum class AppTab(val label: String, val icon: ImageVector) {
    Members("Members", Icons.Filled.Person),
    Meals("Meals", Icons.AutoMirrored.Filled.List),
    Bazar("Bazar", Icons.Filled.ShoppingCart),
    Summary("Summary", Icons.Filled.Info)
}

@Composable
private fun MealBazarApp(state: MessState) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tabs = AppTab.entries

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = tabIndex == index,
                        onClick = { tabIndex = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (tabs[tabIndex]) {
                AppTab.Members -> MembersScreen(state)
                AppTab.Meals -> MealsScreen(state)
                AppTab.Bazar -> BazarScreen(state)
                AppTab.Summary -> SummaryScreen(state)
            }
        }
    }
}

@Composable
private fun ScreenTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun PeriodSwitcher(title: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        FilledTonalIconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        FilledTonalIconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
        }
    }
}

// ---------------------------------------------------------------- Members

@Composable
private fun MembersScreen(state: MessState) {
    var name by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var toRemove by remember { mutableStateOf<Member?>(null) }

    fun submit() {
        if (state.addMember(name)) {
            name = ""
            error = null
        } else {
            error = "Enter a name that is not already in the list"
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { ScreenTitle("Members") }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Member name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { submit() }) { Text("Add") }
                }
            }
            if (error != null) {
                item {
                    Text(
                        text = error ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (state.members.isEmpty()) {
                item { Text("No members yet. Add the first one above.") }
            }
            items(state.members, key = { it.id }) { member ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { toRemove = member }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove ${member.name}")
                        }
                    }
                }
            }
        }

        toRemove?.let { member ->
            AlertDialog(
                onDismissRequest = { toRemove = null },
                title = { Text("Remove ${member.name}?") },
                text = { Text("This also deletes their meals and bazar expenses.") },
                confirmButton = {
                    TextButton(onClick = {
                        state.removeMember(member.id)
                        toRemove = null
                    }) { Text("Remove") }
                },
                dismissButton = {
                    TextButton(onClick = { toRemove = null }) { Text("Cancel") }
                }
            )
        }
    }
}

// ---------------------------------------------------------------- Meals

@Composable
private fun MealsScreen(state: MessState) {
    var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val current = LocalDate.parse(date)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { ScreenTitle("Meals") }
        item {
            PeriodSwitcher(
                title = current.format(dayFormat),
                onPrev = { date = current.minusDays(1).toString() },
                onNext = { date = current.plusDays(1).toString() }
            )
        }
        if (state.members.isEmpty()) {
            item { Text("Add members first, then record their meals here.") }
        } else {
            items(state.members, key = { it.id }) { member ->
                val count = state.mealCount(date, member.id)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = { state.setMeal(date, member.id, count - 1) },
                            enabled = count > 0
                        ) { Text("\u2212", style = MaterialTheme.typography.titleLarge) }
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 48.dp)
                        )
                        FilledTonalIconButton(
                            onClick = { state.setMeal(date, member.id, count + 1) }
                        ) { Text("+", style = MaterialTheme.typography.titleLarge) }
                    }
                }
            }
            item {
                val total = state.members.sumOf { state.mealCount(date, it.id) }
                Text(
                    text = "Total meals this day: $total",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Bazar

@Composable
private fun BazarScreen(state: MessState) {
    var item by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var buyerId by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }

    val today = LocalDate.now()
    val buyer = state.members.firstOrNull { it.id == buyerId } ?: state.members.firstOrNull()
    val sorted = state.expenses.reversed().sortedByDescending { it.date }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { ScreenTitle("Bazar") }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Add expense", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Date: ${today.format(dayFormat)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = item,
                        onValueChange = { item = it },
                        label = { Text("Item") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box {
                        OutlinedButton(
                            onClick = { menuOpen = true },
                            enabled = state.members.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bought by: ${buyer?.name ?: "no members yet"}")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            state.members.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m.name) },
                                    onClick = {
                                        buyerId = m.id
                                        menuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    if (error != null) {
                        Text(
                            text = error ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            val value = amount.trim().replace(',', '.').toDoubleOrNull() ?: -1.0
                            if (buyer == null) {
                                error = "Add a member first"
                            } else if (item.isBlank()) {
                                error = "Enter an item name"
                            } else if (!value.isFinite() || value <= 0.0) {
                                error = "Enter an amount greater than 0"
                            } else {
                                state.addExpense(item.trim(), value, buyer.id, today.toString())
                                item = ""
                                amount = ""
                                error = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add expense") }
                }
            }
        }
        if (sorted.isEmpty()) {
            item { Text("No expenses yet.") }
        }
        items(sorted, key = { it.id }) { expense ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(expense.item, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${state.memberName(expense.memberId)} \u2022 ${expense.date}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Tk ${money(expense.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { state.removeExpense(expense.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete ${expense.item}")
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Summary

private data class MemberSummary(
    val member: Member,
    val meals: Int,
    val spent: Double,
    val cost: Double
) {
    val balance: Double get() = spent - cost
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SummaryScreen(state: MessState) {
    var month by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val ym = YearMonth.parse(month)

    val monthExpenses = state.expenses.filter { it.date.startsWith(month) }
    val monthMeals = state.meals.filter { it.date.startsWith(month) }
    val totalBazar = monthExpenses.sumOf { it.amount }
    val totalMeals = monthMeals.sumOf { it.count }
    val rate = if (totalMeals > 0) totalBazar / totalMeals else 0.0

    val rows = state.members.map { m ->
        val meals = monthMeals.filter { it.memberId == m.id }.sumOf { it.count }
        val spent = monthExpenses.filter { it.memberId == m.id }.sumOf { it.amount }
        MemberSummary(m, meals, spent, meals * rate)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { ScreenTitle("Summary") }
        item {
            PeriodSwitcher(
                title = ym.format(monthFormat),
                onPrev = { month = ym.minusMonths(1).toString() },
                onNext = { month = ym.plusMonths(1).toString() }
            )
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatRow("Total bazar", "Tk ${money(totalBazar)}")
                    StatRow("Total meals", totalMeals.toString())
                    StatRow("Meal rate", "Tk ${money(rate)}")
                }
            }
        }
        if (rows.isEmpty()) {
            item { Text("Add members to see the monthly summary.") }
        }
        items(rows, key = { it.member.id }) { row ->
            val (balanceText, balanceColor) = when {
                row.balance > 0.005 ->
                    "Gets back Tk ${money(row.balance)}" to MaterialTheme.colorScheme.primary
                row.balance < -0.005 ->
                    "Owes Tk ${money(-row.balance)}" to MaterialTheme.colorScheme.error
                else ->
                    "Settled" to MaterialTheme.colorScheme.onSurfaceVariant
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(row.member.name, style = MaterialTheme.typography.titleMedium)
                    StatRow("Meals", row.meals.toString())
                    StatRow("Spent", "Tk ${money(row.spent)}")
                    StatRow("Meal cost", "Tk ${money(row.cost)}")
                    Text(
                        text = balanceText,
                        color = balanceColor,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
