package com.example.ui.components

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    formatter.minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    return formatter.format(amount)
}

fun formatMatchDateTime(millis: Long): String {
    if (millis <= 0L) return "TBA"
    val fmt = SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault())
    return fmt.format(Date(millis))
}

fun formatCountdown(targetMillis: Long, nowMillis: Long): String {
    val diff = targetMillis - nowMillis
    if (diff <= 0L) return "STARTING"
    val totalSec = diff / 1000L
    val days = totalSec / 86400L
    val hours = (totalSec % 86400L) / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        days > 0L -> "${days}d ${hours}h ${mins}m"
        hours > 0L -> "%02dh %02dm %02ds".format(hours, mins, secs)
        else -> "%02dm %02ds".format(mins, secs)
    }
}

fun formatTimestamp(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "Just now"
    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return fmt.format(Date(seconds * 1000L))
}

fun safeAvatarIndex(avatarId: Int): Int = abs(avatarId) % 6
