package com.junedmokhashi.kharcha.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.junedmokhashi.kharcha.data.local.KharchaDatabase
import com.junedmokhashi.kharcha.domain.parser.SmsParseResult
import com.junedmokhashi.kharcha.domain.parser.UpiSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles only newly delivered SMS broadcasts. Raw message bodies are parsed in memory
 * and are never persisted. Automatic importing is disabled until the user opts in.
 */
class IncomingSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val appContext = context.applicationContext
        val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        if (!preferences.getBoolean(KEY_AUTO_IMPORT, false)) return

        val messages = runCatching {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        }.getOrNull().orEmpty()
        if (messages.isEmpty()) return

        val sender = messages.firstOrNull()?.originatingAddress.orEmpty()
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val timestamp = messages.minOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
        if (body.isBlank() || sender.isBlank()) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val parsed = UpiSmsParser.parse(sender, body, timestamp)
                val candidate = (parsed as? SmsParseResult.Candidate)?.transaction
                // Merchant-less or otherwise uncertain candidates stay out of the ledger.
                if (candidate != null && !candidate.needsReview) {
                    val dao = KharchaDatabase.getInstance(appContext).transactionDao()
                    TransactionRepository(dao).importSmsTransactions(listOf(candidate))
                }
            } catch (_: Exception) {
                // A later foreground inbox scan remains available as a recovery path.
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val PREFERENCES_NAME = "kharcha_preferences"
        const val KEY_AUTO_IMPORT = "automatic_sms_import_enabled"
    }
}
