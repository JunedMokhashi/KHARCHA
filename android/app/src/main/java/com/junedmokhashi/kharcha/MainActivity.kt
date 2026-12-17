package com.junedmokhashi.kharcha

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.lifecycle.ViewModelProvider
import com.junedmokhashi.kharcha.data.TransactionRepository
import com.junedmokhashi.kharcha.data.local.KharchaDatabase
import com.junedmokhashi.kharcha.data.local.TransactionEntity
import com.junedmokhashi.kharcha.domain.model.formatRupees
import com.junedmokhashi.kharcha.domain.model.parseRupeesToPaise
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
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
}

@Composable
private fun KharchaHome(viewModel: KharchaViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val loadError by viewModel.loadError.collectAsState()
    val expenses = transactions.asSequence().filter { it.direction == "EXPENSE" }.fold(BigInteger.ZERO) { total, item -> total + BigInteger.valueOf(item.amountPaise) }
    val income = transactions.asSequence().filter { it.direction == "INCOME" }.fold(BigInteger.ZERO) { total, item -> total + BigInteger.valueOf(item.amountPaise) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            Button(onClick = { showAddDialog = true }) {
                Text("＋ Add transaction")
            }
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

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Total expenses",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = formatRupees(expenses),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryValue("Income", income)
                        SummaryValue("Transactions", BigInteger.valueOf(transactions.size.toLong()), isCount = true)
                    }
                }
            }

            if (loadError != null) {
                Text(loadError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Text(
                text = "Recent transactions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 28.dp, bottom = 12.dp)
            )

            if (transactions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("No transactions yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Add your first expense or income to get started.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { it.id }) { transaction ->
                        TransactionRow(transaction)
                    }
                }
            }
        }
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
    var category by remember { mutableStateOf("Other") }
    var direction by remember { mutableStateOf("EXPENSE") }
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
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it; onClearError() },
                    label = { Text("Category") },
                    singleLine = true
                )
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
                    category.isBlank() -> error = "Enter a category."
                    else -> onSave(amount, direction, title, category)
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
