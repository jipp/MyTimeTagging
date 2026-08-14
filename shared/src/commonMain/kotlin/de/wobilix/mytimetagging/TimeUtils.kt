package de.wobilix.mytimetagging

enum class DurationFormat { HHMM, Decimal }

fun formatDuration(millis: Long, format: DurationFormat = DurationFormat.HHMM): String {
    val absMillis = if (millis < 0) -millis else millis

    return when (format) {
        DurationFormat.HHMM -> {
            val totalSeconds = absMillis / 1000
            val h = totalSeconds / 3600
            val m = (totalSeconds % 3600) / 60
            fun pad(n: Long) = n.toString().padStart(2, '0')
            val formatted = "${pad(h)}:${pad(m)}"
            if (millis < 0 && (h > 0 || m > 0)) "-$formatted" else formatted
        }
        DurationFormat.Decimal -> {
            // Round to nearest hundredth (1 hour = 3,600,000 ms, 0.01 hour = 36,000 ms)
            val totalHundredths = (absMillis + 18_000) / 36_000
            val h = totalHundredths / 100
            val cent = totalHundredths % 100
            val formatted = "$h.${cent.toString().padStart(2, '0')}"
            if (millis < 0 && totalHundredths > 0) "-$formatted" else formatted
        }
    }
}
