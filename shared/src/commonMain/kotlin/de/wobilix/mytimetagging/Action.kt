package de.wobilix.mytimetagging

object Action {
    const val CLOCK_IN = "clock-in"
    const val CLOCK_OUT = "clock-out"
    const val ONCL = "ONCL"
    const val ILL = "ILL"
    const val VAC = "VAC"
    const val FLX = "FLX"
    const val TRAV_IN = "TRAV-in"
    const val TRAV_OUT = "TRAV-out"
    const val CLOCK_TOGGLE = "clock-toggle"
    const val TRAV_TOGGLE = "trav-toggle"

    val all = setOf(CLOCK_IN, CLOCK_OUT, ONCL, ILL, VAC, FLX, TRAV_IN, TRAV_OUT, CLOCK_TOGGLE, TRAV_TOGGLE)

    val specialActions = setOf(ONCL, ILL, VAC, FLX)

    /**
     * Normalizes a raw string action (e.g. from CLI, Intent or JSON) into a standard action ID.
     * This is strictly non-localized and only accepts technical identifiers.
     */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim()
        val normalized = when (trimmed.lowercase()) {
            "clock-in", "clockin", "check-in", "checkin" -> CLOCK_IN
            "clock-out", "clockout", "check-out", "checkout" -> CLOCK_OUT
            "oncl", "on-call" -> ONCL
            "ill", "sick" -> ILL
            "vac", "vacation" -> VAC
            "flx", "flex" -> FLX
            "trav-in" -> TRAV_IN
            "trav-out" -> TRAV_OUT
            "clock", "toggle-clock", "check" -> CLOCK_TOGGLE
            "travel", "toggle-travel", "trav" -> TRAV_TOGGLE
            "export" -> "export"
            else -> null
        }
        if (normalized != null) {
            return normalized
        }

        // Fallback: check if trimmed matches any constant (ignoring case)
        return all.find { it.equals(trimmed, ignoreCase = true) } ?: if (trimmed.lowercase() == "export") "export" else null
    }
}
