package pl.xadix0wy.gfnqueue

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatEta(seconds: Long): String {
    val value = maxOf(0L, seconds)
    val hours = value / 3600L
    val minutes = (value % 3600L) / 60L
    val remainingSeconds = value % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes}m"
        minutes > 0L -> "${minutes}m ${remainingSeconds}s"
        else -> "${remainingSeconds}s"
    }
}

fun formatUpdated(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "—"
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochSeconds * 1000L))
}

fun formatDistance(km: Int?): String = when {
    km == null -> "—"
    km == 0 -> "0 km"
    else -> "~${km} km"
}

fun formatDistanceRange(range: Pair<Int, Int>?): String {
    if (range == null) return ""
    val (min, max) = range
    return if (min == max) "~${min} km" else "${min}–${max} km"
}
