package com.junedmokhashi.kharcha

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.junedmokhashi.kharcha.data.TransactionRepository
import com.junedmokhashi.kharcha.ui.SmsImportReviewDialog
import com.junedmokhashi.kharcha.data.local.KharchaDatabase
import com.junedmokhashi.kharcha.data.local.TransactionEntity
import com.junedmokhashi.kharcha.domain.model.formatRupees
import com.junedmokhashi.kharcha.domain.model.parseRupeesToPaise
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val smsScanHandler = Handler(Looper.getMainLooper())
    private val smsScanRunnable = Runnable {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            kharchaViewModel.scanSms(applicationContext)
        }
    }
    private val smsObserver = object : ContentObserver(smsScanHandler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            super.onChange(selfChange, uri)
            // Coalesce provider notifications so one incoming SMS causes one inbox scan.
            smsScanHandler.removeCallbacks(smsScanRunnable)
            smsScanHandler.postDelayed(smsScanRunnable, SMS_SCAN_DEBOUNCE_MS)
        }
    }

    private val kharchaViewModel: KharchaViewModel by lazy {
        val dao = KharchaDatabase.getInstance(applicationContext).transactionDao()
        val repository = TransactionRepository(dao)
        ViewModelProvider(this, KharchaViewModelFactory(repository))[KharchaViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    KharchaHome(kharchaViewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Observe only while the app is visible; no RECEIVE_SMS/background collection permission.
        contentResolver.registerContentObserver(Telephony.Sms.Inbox.CONTENT_URI, true, smsObserver)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            smsScanHandler.removeCallbacks(smsScanRunnable)
            smsScanHandler.post(smsScanRunnable)
        }
    }

    override fun onStop() {
        smsScanHandler.removeCallbacks(smsScanRunnable)
        contentResolver.unregisterContentObserver(smsObserver)
        super.onStop()
    }

    private companion object {
        const val SMS_SCAN_DEBOUNCE_MS = 400L
    }
}

@Composable
private fun KharchaHome(viewModel: KharchaViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val loadError by viewModel.loadError.collectAsState()
    val smsCandidates by viewModel.smsCandidates.collectAsState()
    val smsAmbiguousCount by viewModel.smsAmbiguousCount.collectAsState()
    val smsBusy by viewModel.smsBusy.collectAsState()
    val smsMessage by viewModel.smsMessage.collectAsState()
    val context = LocalContext.current
    var autoSmsImportEnabled by remember {
        mutableStateOf(
            context.getSharedPreferences("kharcha_preferences", Context.MODE_PRIVATE)
                .getBoolean("automatic_sms_import_enabled", false)
        )
    }
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readGranted = permissions[Manifest.permission.READ_SMS] == true
        val receiveGranted = permissions[Manifest.permission.RECEIVE_SMS] == true
        autoSmsImportEnabled = readGranted && receiveGranted
        context.getSharedPreferences("kharcha_preferences", Context.MODE_PRIVATE)
            .edit().putBoolean("automatic_sms_import_enabled", autoSmsImportEnabled).apply()
        if (readGranted) viewModel.scanSms(context)
        else viewModel.dismissSmsReview()
    }
    val expenses = transactions.asSequence().filter { it.direction == "EXPENSE" }
        .fold(BigInteger.ZERO) { total, item -> total + BigInteger.valueOf(item.amountPaise) }
    val income = transactions.asSequence().filter { it.direction == "INCOME" }
        .fold(BigInteger.ZERO) { total, item -> total + BigInteger.valueOf(item.amountPaise) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showAllTransactions by remember { mutableStateOf(false) }

    BackHandler(enabled = showAllTransactions) {
        showAllTransactions = false
    }

    if (showAllTransactions) {
        AllTransactionsScreen(
            transactions = transactions,
            onBack = { showAllTransactions = false }
        )
    } else {
        DashboardScreen(
            transactions = transactions,
            expenses = expenses,
            income = income,
            loadError = loadError,
            onShowAll = { showAllTransactions = true },
            onAdd = { showAddDialog = true },
            onRefreshSms = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
                    viewModel.scanSms(context)
                } else {
                    smsPermissionLauncher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
                }
            },
            smsBusy = smsBusy,
            smsMessage = smsMessage,
            autoSmsImportEnabled = autoSmsImportEnabled,
            onAutoSmsImportChange = { enabled ->
                if (enabled) {
                    smsPermissionLauncher.launch(arrayOf(
                        Manifest.permission.READ_SMS,
                        Manifest.permission.RECEIVE_SMS
                    ))
                } else {
                    autoSmsImportEnabled = false
                    context.getSharedPreferences("kharcha_preferences", Context.MODE_PRIVATE)
                        .edit().putBoolean("automatic_sms_import_enabled", false).apply()
                }
            }
        )
    }

    if (smsCandidates.isNotEmpty() || smsAmbiguousCount > 0) {
        SmsImportReviewDialog(
            candidates = smsCandidates,
            ambiguousCount = smsAmbiguousCount,
            onDismiss = viewModel::dismissSmsReview,
            onImport = { selected -> viewModel.importSmsCandidates(selected) { } }
        )
    }

    if (showAddDialog) {
        AddTransactionDialog(
            onDismiss = { showAddDialog = false },
            saveError = viewModel.saveError.collectAsState().value,
            onClearError = viewModel::clearSaveError,
            onSave = { amount, direction, title, category ->
                viewModel.addTransaction(amount, direction, title, category) { saved ->
                    if (saved) showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun DashboardScreen(
    transactions: List<TransactionEntity>,
    expenses: BigInteger,
    income: BigInteger,
    loadError: String?,
    onShowAll: () -> Unit,
    onAdd: () -> Unit,
    onRefreshSms: () -> Unit,
    smsBusy: Boolean,
    smsMessage: String?,
    autoSmsImportEnabled: Boolean,
    onAutoSmsImportChange: (Boolean) -> Unit
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val visibleTransactions = remember(transactions, searchQuery) {
        if (searchQuery.isBlank()) transactions else transactions.filter { it.matchesSearch(searchQuery) }
    }

    Scaffold(
        floatingActionButton = {
            Button(onClick = onAdd) { Text("＋ Add transaction") }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = "KHARCHA",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Your money. Your phone. Your data.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Automatic SMS importing", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Save clearly identified UPI payments in the background",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoSmsImportEnabled,
                    onCheckedChange = onAutoSmsImportChange
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Total expenses", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = formatRupees(expenses),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryValue("Income", income)
                        SummaryValue("Transactions", BigInteger.valueOf(transactions.size.toLong()), isCount = true)
                    }
                }
            }

            if (smsMessage != null) {
                Text(smsMessage, color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall)
            }

            if (loadError != null) {
                Text(loadError, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Recent transactions",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (smsBusy) {
                        CircularProgressIndicator(modifier = Modifier.padding(12.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = onRefreshSms) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh UPI SMS")
                        }
                    }
                    IconButton(onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Default.Clear else Icons.Default.Search,
                            contentDescription = if (searchExpanded) "Close search" else "Search transactions"
                        )
                    }
                    TextButton(onClick = onShowAll) { Text("All") }
                }
            }

            if (searchExpanded) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    singleLine = true,
                    placeholder = { Text("Search transactions") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    }
                )
            }

            if (visibleTransactions.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (searchQuery.isBlank()) "No transactions yet" else "No matching transactions",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (searchQuery.isBlank()) "Add your first expense or income to get started."
                        else "Try another name, category, note, or amount.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 112.dp)
                ) {
                    items(visibleTransactions, key = { it.id }) { transaction ->
                        TransactionRow(transaction)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllTransactionsScreen(
    transactions: List<TransactionEntity>,
    onBack: () -> Unit
) {
    var startDate by remember { mutableStateOf<LocalDate?>(null) }
    var endDate by remember { mutableStateOf<LocalDate?>(null) }
    var searchText by remember { mutableStateOf("") }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val filterResult = remember(transactions, startDate, endDate, searchText) {
        filterTransactions(transactions, startDate, endDate, searchText)
    }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MM yyyy", Locale.getDefault()) }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back to dashboard")
                }
                Text(
                    "All transactions",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                singleLine = true,
                placeholder = { Text("Search transactions") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { searchText = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                }
            )
            Text(
                "Date range (DD MM YYYY)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startDate?.format(dateFormatter).orEmpty(),
                    onValueChange = {},
                    modifier = Modifier.weight(1f),
                    readOnly = true,
                    singleLine = true,
                    label = { Text("From") },
                    placeholder = { Text("DD MM YYYY") },
                    trailingIcon = {
                        IconButton(onClick = { showStartDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Choose start date")
                        }
                    }
                )
                OutlinedTextField(
                    value = endDate?.format(dateFormatter).orEmpty(),
                    onValueChange = {},
                    modifier = Modifier.weight(1f),
                    readOnly = true,
                    singleLine = true,
                    label = { Text("To") },
                    placeholder = { Text("DD MM YYYY") },
                    trailingIcon = {
                        IconButton(onClick = { showEndDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Choose end date")
                        }
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    startDate = null
                    endDate = null
                    searchText = ""
                }) { Text("Clear filters") }
                Text(
                    "${filterResult.transactions.size} records",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (filterResult.error != null) {
                Text(
                    filterResult.error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            if (filterResult.transactions.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("No transactions found", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Try changing the date range or search terms.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filterResult.transactions, key = { it.id }) { transaction ->
                        TransactionRow(transaction)
                    }
                }
            }
        }
    }

    if (showStartDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startDate = datePickerState.selectedDateMillis?.let {
                        java.time.Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showStartDatePicker = false
                }) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showEndDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate?.atStartOfDay(ZoneOffset.UTC)
                ?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endDate = datePickerState.selectedDateMillis?.let {
                        java.time.Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showEndDatePicker = false
                }) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private data class TransactionFilterResult(
    val transactions: List<TransactionEntity>,
    val error: String?
)

private fun filterTransactions(
    transactions: List<TransactionEntity>,
    startDate: LocalDate?,
    endDate: LocalDate?,
    searchText: String
): TransactionFilterResult {
    if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
        return TransactionFilterResult(emptyList(), "The start date must not be after the end date.")
    }

    val zone = ZoneId.systemDefault()
    val startMillis = startDate?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()
    val endExclusiveMillis = endDate?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()
    val filtered = transactions.filter { transaction ->
        (startMillis == null || transaction.occurredAt >= startMillis) &&
            (endExclusiveMillis == null || transaction.occurredAt < endExclusiveMillis) &&
            (searchText.isBlank() || transaction.matchesSearch(searchText))
    }
    return TransactionFilterResult(filtered, null)
}

private fun TransactionEntity.matchesSearch(query: String): Boolean {
    val needle = query.trim().lowercase(Locale.ROOT)
    if (needle.isEmpty()) return true
    return title.lowercase(Locale.ROOT).contains(needle) ||
        category.lowercase(Locale.ROOT).contains(needle) ||
        (note?.lowercase(Locale.ROOT)?.contains(needle) == true) ||
        amountPaise.toString().contains(needle) ||
        formatRupees(amountPaise).lowercase(Locale.ROOT).contains(needle) ||
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            .format(Date(occurredAt)).lowercase(Locale.ROOT).contains(needle)
}

@Composable
private fun SummaryValue(label: String, value: BigInteger, isCount: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(
            if (isCount) value.toString() else formatRupees(value),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TransactionRow(transaction: TransactionEntity) {
    val isExpense = transaction.direction == "EXPENSE"
    val date = remember(transaction.occurredAt) {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(transaction.occurredAt))
    }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(transaction.title, fontWeight = FontWeight.SemiBold)
                Text(
                    "${transaction.category} • $date",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                (if (isExpense) "−" else "+") + formatRupees(transaction.amountPaise),
                color = if (isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AddTransactionDialog(
    onDismiss: () -> Unit,
    saveError: String?,
    onClearError: () -> Unit,
    onSave: (Long, String, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food") }
    var customCategory by remember { mutableStateOf("") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var direction by remember { mutableStateOf("EXPENSE") }
    val categoryOptions = if (direction == "EXPENSE") {
        listOf("Food", "Groceries", "Transport", "Shopping", "Bills", "Health", "Education", "Entertainment", "Rent", "Travel", "Other")
    } else {
        listOf("Salary", "Business", "Freelance", "Gift", "Refund", "Interest", "Other")
    }
    if (category !in categoryOptions) category = "Other"
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (direction == "EXPENSE") {
                        Button(onClick = { direction = "EXPENSE" }) { Text("Expense") }
                    } else {
                        TextButton(onClick = { direction = "EXPENSE" }) { Text("Expense") }
                    }
                    if (direction == "INCOME") {
                        Button(onClick = { direction = "INCOME" }) { Text("Income") }
                    } else {
                        TextButton(onClick = { direction = "INCOME" }) { Text("Income") }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null; onClearError() },
                    label = { Text("Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null; onClearError() },
                    label = { Text("Description") },
                    singleLine = true
                )
                androidx.compose.foundation.layout.Box {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { categoryExpanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose category")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categoryOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    category = option
                                    categoryExpanded = false
                                    onClearError()
                                }
                            )
                        }
                    }
                }
                if (category == "Other") {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it; onClearError() },
                        label = { Text("Custom category") },
                        singleLine = true
                    )
                }
                val visibleError = error ?: saveError
                if (visibleError != null) {
                    Text(visibleError, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amount = parseRupeesToPaise(amountText)
                when {
                    amount == null -> error = "Enter a valid amount (up to 2 decimal places)."
                    title.isBlank() -> error = "Enter a description."
                    category == "Other" && customCategory.isBlank() -> error = "Enter a custom category."
                    else -> onSave(amount, direction, title, if (category == "Other") customCategory else category)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
