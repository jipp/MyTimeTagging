package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable
import de.wobilix.ui.components.FeedbackCategory
import de.wobilix.ui.components.FeedbackDialog as SharedFeedbackDialog
import de.wobilix.ui.components.FeedbackDialogStrings
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * App-specific FeedbackDialog that provides localized strings to the shared component.
 */
@Composable
fun FeedbackDialog(
    isLoading: Boolean = false,
    isSuccess: Boolean = false,
    errorMessage: String? = null,
    onSubmit: (category: FeedbackCategory, email: String, description: String, includeDeviceInfo: Boolean) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    SharedFeedbackDialog(
        strings = FeedbackDialogStrings(
            title = stringResource(Res.string.feedback_title),
            successMessage = stringResource(Res.string.feedback_success),
            categoryLabel = stringResource(Res.string.feedback_category),
            categoryBug = stringResource(Res.string.feedback_category_bug),
            categoryFeature = stringResource(Res.string.feedback_category_feature),
            categoryOther = stringResource(Res.string.feedback_category_other),
            emailLabel = stringResource(Res.string.feedback_email),
            emailInvalid = stringResource(Res.string.feedback_email_invalid),
            descriptionLabel = stringResource(Res.string.feedback_description),
            includeDeviceInfo = stringResource(Res.string.feedback_include_device_info),
            sendButton = stringResource(Res.string.feedback_send),
            cancelButton = stringResource(Res.string.button_cancel),
            okButton = stringResource(Res.string.button_ok)
        ),
        isLoading = isLoading,
        isSuccess = isSuccess,
        errorMessage = errorMessage,
        onSubmit = onSubmit,
        onDismiss = onDismiss
    )
}
