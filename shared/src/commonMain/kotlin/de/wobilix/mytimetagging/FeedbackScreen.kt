package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

enum class FeedbackCategory {
    Bug, Feature, Other
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackDialog(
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
        title = { Text(stringResource(Res.string.feedback_title)) },
        text = {
            if (isSuccess) {
                Text(stringResource(Res.string.feedback_success))
            } else {
                Column {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = when (category) {
                                FeedbackCategory.Bug -> stringResource(Res.string.feedback_category_bug)
                                FeedbackCategory.Feature -> stringResource(Res.string.feedback_category_feature)
                                FeedbackCategory.Other -> stringResource(Res.string.feedback_category_other)
                            },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(Res.string.feedback_category)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            FeedbackCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (cat) {
                                                FeedbackCategory.Bug -> stringResource(Res.string.feedback_category_bug)
                                                FeedbackCategory.Feature -> stringResource(Res.string.feedback_category_feature)
                                                FeedbackCategory.Other -> stringResource(Res.string.feedback_category_other)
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
                        label = { Text(stringResource(Res.string.feedback_email)) },
                        isError = !emailValid,
                        supportingText = if (!emailValid) {
                            { Text(stringResource(Res.string.feedback_email_invalid)) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(stringResource(Res.string.feedback_description)) },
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
                            stringResource(Res.string.feedback_include_device_info),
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
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.button_ok)) }
            } else if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                TextButton(
                    onClick = { onSubmit(category, email, description, includeDeviceInfo) },
                    enabled = emailValid && description.isNotBlank()
                ) {
                    Text(stringResource(Res.string.feedback_send))
                }
            }
        },
        dismissButton = {
            if (!isSuccess) {
                TextButton(onClick = onDismiss) { Text(stringResource(Res.string.button_cancel)) }
            }
        }
    )
}
