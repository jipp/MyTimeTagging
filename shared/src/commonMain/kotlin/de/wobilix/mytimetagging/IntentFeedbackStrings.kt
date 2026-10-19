package de.wobilix.mytimetagging

import mytimetagging.shared.generated.resources.Res
import mytimetagging.shared.generated.resources.export_cancelled
import mytimetagging.shared.generated.resources.export_success
import mytimetagging.shared.generated.resources.toast_stamp_success
import org.jetbrains.compose.resources.getString

/**
 * Localized user-facing messages for intent/shortcut-driven actions handled outside of
 * the Compose UI (e.g. Android's [android.app.Activity] intent handlers). Resource access
 * lives in the shared module because the generated [Res] accessors are not exposed to
 * platform app modules.
 */
object IntentFeedbackStrings {

    suspend fun stampSuccess(action: String): String =
        getString(Res.string.toast_stamp_success, action)

    suspend fun exportSuccess(path: String): String =
        getString(Res.string.export_success, path)

    suspend fun exportFailed(): String =
        getString(Res.string.export_cancelled)
}
