package com.junedmokhashi.kharcha.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.junedmokhashi.kharcha.domain.model.formatRupees
import com.junedmokhashi.kharcha.domain.parser.SmsTransactionCandidate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmsImportReviewDialog(
    candidates: List<SmsTransactionCandidate>,
    ambiguousCount: Int,
    onDismiss: () -> Unit,
    onImport: (List<SmsTransactionCandidate>) -> Unit
) {
    val selected = remember(candidates) {
        mutableStateMapOf<String, Boolean>().apply {
            candidates.forEach { put(it.deduplicationKey, true) }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review SMS transactions") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select the successful payments you want to add. Nothing is saved until you confirm.")
                if (ambiguousCount > 0) {
                    Text(
                        "$ambiguousCount message(s) were skipped because their amount or payment direction was unclear.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (candidates.isEmpty()) {
                    Text("No new recognizable transactions were found.")
                } else {
                    LazyColumn {
                        items(candidates, key = { it.deduplicationKey }) { candidate ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selected[candidate.deduplicationKey] == true,
                                    onCheckedChange = { selected[candidate.deduplicationKey] = it }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(candidate.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "${if (candidate.direction == "EXPENSE") "Expense" else "Income"} • " +
                                            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                                                .format(Date(candidate.occurredAt)),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (candidate.needsReview) {
                                        Text("Check description", color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(formatRupees(candidate.amountPaise), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(candidates.filter { selected[it.deduplicationKey] == true }) },
                enabled = candidates.any { selected[it.deduplicationKey] == true }
            ) { Text("Import selected") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
