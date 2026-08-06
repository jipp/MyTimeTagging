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
            val totalHundredths = (absMillis.toDouble() / 36000.0 + 0.5).toLong()
            val h = totalHundredths / 100
            val cent = totalHundredths % 100
            val formatted = "$h.${cent.toString().padStart(2, '0')}"
            if (millis < 0 && totalHundredths > 0) "-$formatted" else formatted
        }
    }
}
