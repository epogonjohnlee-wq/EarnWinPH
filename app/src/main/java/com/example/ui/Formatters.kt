package com.example.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val pesoNumberFormat: NumberFormat =
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    private val wholeNumberFormat: NumberFormat =
        NumberFormat.getIntegerInstance(Locale.US)

    private val dateFormatter = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())

    /** Formats user id like uid=0001 */
    fun formatUid(userId: Long): String {
        return String.format(Locale.US, "uid=%04d", userId)
    }

    /** Formats centavos like ₱150.00 */
    fun formatPesoExact(centavos: Long): String {
        val pesos = centavos / 100.0
        return "₱${pesoNumberFormat.format(pesos)}"
    }

    /** Formats whole peso amounts like 100₱, 150₱, 300₱ */
    fun formatPesoSuffix(centavos: Long): String {
        return if (centavos % 100L == 0L) {
            "${wholeNumberFormat.format(centavos / 100L)}₱"
        } else {
            "${pesoNumberFormat.format(centavos / 100.0)}₱"
        }
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatTimestamp(epochMillis: Long): String {
        return dateFormatter.format(Date(epochMillis))
    }
}
