package com.junedmokhashi.kharcha.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.junedmokhashi.kharcha.domain.parser.SmsParseResult
import com.junedmokhashi.kharcha.domain.parser.SmsTransactionCandidate
import com.junedmokhashi.kharcha.domain.parser.UpiSmsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SmsScanResult(
    val candidates: List<SmsTransactionCandidate>,
    val ambiguousCount: Int
)

object SmsInboxScanner {
    suspend fun scan(
        context: Context,
        alreadyImportedKeys: Set<String>,
        newerThanTimestamp: Long?
    ): SmsScanResult = withContext(Dispatchers.IO) {
        check(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            "SMS permission has not been granted."
        }
        val candidates = linkedMapOf<String, SmsTransactionCandidate>()
        var ambiguous = 0
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            newerThanTimestamp?.let { "${Telephony.Sms.DATE} >= ?" },
            newerThanTimestamp?.let { arrayOf(it.toString()) },
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            val addressIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
            var scanned = 0
            while (cursor.moveToNext() && scanned < MAX_MESSAGES) {
                scanned++
                val sender = cursor.getString(addressIndex).orEmpty()
                val body = cursor.getString(bodyIndex).orEmpty()
                val timestamp = cursor.getLong(dateIndex)
                when (val parsed = UpiSmsParser.parse(sender, body, timestamp)) {
                    is SmsParseResult.Candidate -> {
                        val candidate = parsed.transaction
                        if (candidate.deduplicationKey !in alreadyImportedKeys) {
                            candidates.putIfAbsent(candidate.deduplicationKey, candidate)
                        }
                    }
                    is SmsParseResult.NeedsReview -> ambiguous++
                    SmsParseResult.Ignored -> Unit
                }
            }
        } ?: error("Could not read the SMS inbox. Please try again.")
        SmsScanResult(candidates.values.toList(), ambiguous)
    }

    private const val MAX_MESSAGES = 1000
}
