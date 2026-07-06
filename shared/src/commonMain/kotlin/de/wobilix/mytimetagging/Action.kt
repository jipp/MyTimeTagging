package de.wobilix.mytimetagging

object Action {
    const val CLOCK_IN = "clock-in"
    const val CLOCK_OUT = "clock-out"
    const val ONCL = "ONCL"
    const val ILL = "ILL"
    const val VAC = "VAC"
    const val TRAV_IN = "TRAV-in"
    const val TRAV_OUT = "TRAV-out"

    val all = setOf(CLOCK_IN, CLOCK_OUT, ONCL, ILL, VAC, TRAV_IN, TRAV_OUT)
}
