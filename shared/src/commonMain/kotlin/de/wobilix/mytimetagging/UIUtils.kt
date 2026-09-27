package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable
import de.wobilix.ui.LocalIcons
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun getActionLabel(actionId: String, detailed: Boolean = false): String {
    return when (actionId) {
        Action.CLOCK_IN -> stringResource(Res.string.action_clock_in)
        Action.CLOCK_OUT -> stringResource(Res.string.action_clock_out)
        Action.ONCL -> stringResource(Res.string.action_oncl)
        Action.ILL -> stringResource(Res.string.action_ill)
        Action.VAC -> stringResource(Res.string.action_vacation)
        Action.FLX -> stringResource(Res.string.action_flx)
        Action.TRAV_IN -> if (detailed) stringResource(Res.string.action_trav_in) else stringResource(Res.string.label_travel)
        Action.TRAV_OUT -> if (detailed) stringResource(Res.string.action_trav_out) else stringResource(Res.string.label_travel)
        else -> actionId
    }
}

@Composable
fun getActionIcon(actionId: String): androidx.compose.ui.graphics.vector.ImageVector? {
    return when (actionId) {
        Action.ONCL -> de.wobilix.ui.LocalIcons.Bolt
        Action.ILL -> de.wobilix.ui.LocalIcons.MedicalServices
        Action.VAC -> de.wobilix.ui.LocalIcons.BeachAccess
        Action.FLX -> LocalIcons.CalendarToday
        Action.TRAV_IN, Action.TRAV_OUT -> de.wobilix.ui.LocalIcons.DirectionsCar
        else -> null
    }
}

fun formatCount(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
