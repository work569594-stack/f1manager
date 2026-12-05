package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currency: String = "₹",
    val darkMode: Boolean = false,
    val familyCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerMember(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val active: Boolean = true,
    val avatarData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val date: String = "",
    val time: String = "",
    val member: String = "",
    val type: String = "Expense",
    val category: String = "Other",
    val mode: String = "Cash",
    val amount: Double = 0.0,
    val notes: String = "",
    val transferId: String? = null,
    val transferPeer: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyGroup(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val currency: String = "₹",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class Totals(
    val income: Double = 0.0,
    val expense: Double = 0.0
) {
    val balance: Double get() = income - expense
}

enum class DashboardPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom Range")
}

object GharConstants {
    val INCOME_CATEGORIES = listOf(
        "Salary", "Business", "Interest", "Investment Return",
        "Gift", "Refund", "Pocket Money", "Transfer", "Other"
    )

    val EXPENSE_CATEGORIES = listOf(
        "Food", "Grocery", "Fuel", "Transport", "Electricity",
        "Water Bill", "Gas", "Internet", "Mobile Recharge", "Rent",
        "Medical", "Shopping", "Education", "Entertainment",
        "Investment", "EMI", "Loan Payment", "Transfer", "Other"
    )

    val ALL_CATEGORIES: List<String> = (INCOME_CATEGORIES + EXPENSE_CATEGORIES).distinct()

    val CURRENCIES = listOf(
        "₹" to "₹ INR",
        "$" to "$ USD",
        "€" to "€ EUR",
        "£" to "£ GBP"
    )

    val CATEGORY_ICONS = mapOf(
        "Salary" to "💼",
        "Business" to "🏢",
        "Interest" to "🏦",
        "Investment Return" to "📈",
        "Gift" to "🎁",
        "Refund" to "🔁",
        "Pocket Money" to "💰",
        "Food" to "🍔",
        "Grocery" to "🛒",
        "Fuel" to "⛽",
        "Transport" to "🚌",
        "Electricity" to "💡",
        "Water Bill" to "🚰",
        "Gas" to "🔥",
        "Internet" to "🌐",
        "Mobile Recharge" to "📱",
        "Rent" to "🏠",
        "Medical" to "💊",
        "Shopping" to "🛍️",
        "Education" to "📚",
        "Entertainment" to "🎬",
        "Investment" to "📈",
        "EMI" to "🏦",
        "Loan Payment" to "💳",
        "Transfer" to "🔄",
        "Other" to "🔖"
    )

    val DEFAULT_MEMBER_NAMES = listOf("Father", "Mother", "Son", "Daughter", "Other")

    val AVATAR_PALETTE = listOf(
        Color(0xFF1B7A43),
        Color(0xFFD6552C),
        Color(0xFF2E6F9E),
        Color(0xFF8E5CBF),
        Color(0xFFC6871F),
        Color(0xFF3C9367),
        Color(0xFFB04A6B),
        Color(0xFF4C6EA8)
    )

    val PIE_PALETTE = listOf(
        Color(0xFF1B7A43),
        Color(0xFFD6552C),
        Color(0xFF2E6F9E),
        Color(0xFFC6871F),
        Color(0xFF8E5CBF),
        Color(0xFF3C9367),
        Color(0xFFB04A6B),
        Color(0xFF4C6EA8),
        Color(0xFF7A8B3E),
        Color(0xFFA65A2E)
    )

    val CATEGORY_TINTS = listOf(
        Color(0xFF0FA157),
        Color(0xFFF0A93A),
        Color(0xFF2E7FD6),
        Color(0xFF7C5CE0),
        Color(0xFFF2593B),
        Color(0xFF17A2A2),
        Color(0xFFC6871F),
        Color(0xFF8E5CBF),
        Color(0xFF3C9367),
        Color(0xFFD6552C)
    )

    fun categoryIcon(cat: String): String = CATEGORY_ICONS[cat] ?: "🔖"

    fun categoryTint(cat: String): Color {
        var hash = 0
        for (ch in cat) {
            hash = ch.code + ((hash shl 5) - hash)
        }
        return CATEGORY_TINTS[abs(hash) % CATEGORY_TINTS.size]
    }

    fun colorForName(name: String): Color {
        var hash = 0
        for (ch in name) {
            hash = ch.code + ((hash shl 5) - hash)
        }
        return AVATAR_PALETTE[abs(hash) % AVATAR_PALETTE.size]
    }

    fun initialsForName(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }
}

fun computeTotals(list: List<LedgerTransaction>): Totals {
    var income = 0.0
    var expense = 0.0
    for (t in list) {
        if (t.type == "Income") income += t.amount else expense += t.amount
    }
    return Totals(income, expense)
}

fun excludeTransfers(list: List<LedgerTransaction>): List<LedgerTransaction> =
    list.filter { it.transferId.isNullOrBlank() }

fun formatCurrency(amount: Double, currencySymbol: String): String {
    val nf = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "$currencySymbol${nf.format(amount)}"
}

fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun nowTimeStr(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

fun generateTxnId(dateStr: String, existingTxns: List<LedgerTransaction>): String {
    val compact = dateStr.replace("-", "")
    val existingIds = existingTxns.map { it.id }.toSet()
    var seq = existingTxns.count { it.date == dateStr } + 1
    var candidate: String
    do {
        candidate = "TXN-$compact-${seq.toString().padStart(4, '0')}"
        seq++
    } while (existingIds.contains(candidate))
    return candidate
}

fun generateTransferId(dateStr: String, existingTxns: List<LedgerTransaction>): String {
    val compact = dateStr.replace("-", "")
    val existingIds = existingTxns.mapNotNull { it.transferId }.toSet()
    var seq = 1
    var candidate: String
    do {
        candidate = "TRF-$compact-${seq.toString().padStart(4, '0')}"
        seq++
    } while (existingIds.contains(candidate))
    return candidate
}

fun generateFamilyCode(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return buildString(6) {
        repeat(6) { append(chars.random()) }
    }
}
