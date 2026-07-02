package de.wobilix.mytimetagging

object Action {
    const val CHECK_IN = "check-in"
    const val CHECK_OUT = "check-out"
    const val ONCL = "oncl"
    const val ILL = "ill"

    val all = setOf(CHECK_IN, CHECK_OUT, ONCL, ILL)
}
