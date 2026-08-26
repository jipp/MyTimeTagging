package de.wobilix.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Feedback category used by [FeedbackDialog].
 */
enum class FeedbackCategory {
    Bug, Feature, Other
}

/**
 * Strings required by [FeedbackDialog].
 * Each app provides its own localized strings via this data class.
 */
data class FeedbackDialogStrings(
    val title: String,
    val successMessage: String,
    val categoryLabel: String,
    val categoryBug: String,
    val categoryFeature: String,
    val categoryOther: String,
    val emailLabel: String,
    val emailInvalid: String,
    val descriptionLabel: String,
    val includeDeviceInfo: String,
    val sendButton: String,
    val cancelButton: String,
    val okButton: String
)

/**
 * A reusable feedback dialog with category selection, email, description, and device info opt-in.
 *
 * @param strings Localized string labels for the dialog.
 * @param isLoading Whether a submit is in progress.
 * @param isSuccess Whether submission succeeded.
 * @param errorMessage Error message to display, if any.
 * @param onSubmit Callback with form data when submitted.
 * @param onDismiss Callback when dialog is dismissed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackDialog(
    strings: FeedbackDialogStrings,
    isLoading: Boolean = false,
    isSuccess: Boolean = false,
    errorMessage: String? = null,
    onSubmit: (category: FeedbackCategory, email: String, description: String, includeDeviceInfo: Boolean) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(FeedbackCategory.Bug) }
    var email by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }
    val emailValid = email.isBlank() || email.matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.title) },
        text = {
            if (isSuccess) {
                Text(strings.successMessage)
            } else {
                Column {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = when (category) {
                                FeedbackCategory.Bug -> strings.categoryBug
                                FeedbackCategory.Feature -> strings.categoryFeature
                                FeedbackCategory.Other -> strings.categoryOther
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.categoryLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            FeedbackCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (cat) {
                                                FeedbackCategory.Bug -> strings.categoryBug
                                                FeedbackCategory.Feature -> strings.categoryFeature
                                                FeedbackCategory.Other -> strings.categoryOther
                                            }
                                        )
                                    },
                                    onClick = { category = cat; expanded = false }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(strings.emailLabel) },
                        isError = !emailValid,
                        supportingText = if (!emailValid) {
                            { Text(strings.emailInvalid) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.descriptionLabel) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Checkbox(checked = includeDeviceInfo, onCheckedChange = { includeDeviceInfo = it })
                        Spacer(Modifier.width(4.dp))
                        Text(
                            strings.includeDeviceInfo,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (errorMessage != null) {
                        Text(
                            errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isSuccess) {
                TextButton(onClick = onDismiss) { Text(strings.okButton) }
            } else if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                TextButton(
                    onClick = { onSubmit(category, email, description, includeDeviceInfo) },
                    enabled = emailValid && description.isNotBlank()
                ) {
                    Text(strings.sendButton)
                }
            }
        },
        dismissButton = {
            if (!isSuccess) {
                TextButton(onClick = onDismiss) { Text(strings.cancelButton) }
            }
        }
    )
}
