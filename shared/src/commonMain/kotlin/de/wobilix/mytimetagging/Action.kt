package de.wobilix.mytimetagging

object Action {
    const val CHECK_IN = "check-in"
    const val CHECK_OUT = "check-out"
    const val ONCL = "ONCL"
    const val ILL = "ILL"
    const val VAC = "VAC"
    const val TRAV_IN = "TRAV-in"
    const val TRAV_OUT = "TRAV-out"

    val all = setOf(CHECK_IN, CHECK_OUT, ONCL, ILL, VAC, TRAV_IN, TRAV_OUT)
}
