package de.wobilix.mytimetagging

object Action {
    const val CHECK_IN = "check-in"
    const val CHECK_OUT = "check-out"
    const val ONCL = "ONCL"
    const val ILL = "ILL"
    const val VAC = "VAC"

    val all = setOf(CHECK_IN, CHECK_OUT, ONCL, ILL, VAC)
}
