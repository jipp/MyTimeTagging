package de.wobilix.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.wobilix.ui.LocalIcons

/**
 * A reusable "About / Info" dialog displaying app icon, name, version, and a feedback button.
 * Each app provides its own strings and icon painter.
 *
 * @param appIcon Painter for the app icon.
 * @param appName Display name of the app.
 * @param versionText Version string (e.g., "Version 1.0.0 (1)").
 * @param aboutText About/description text.
 * @param feedbackButtonText Label for the feedback button.
 * @param okButtonText Label for the OK/dismiss button.
 * @param dialogTitle Title shown in the dialog header.
 * @param onFeedback Callback when feedback button is pressed.
 * @param onDismiss Callback when dialog is dismissed.
 */
@Composable
fun InfoDialog(
    appIcon: Painter,
    appName: String,
    versionText: String,
    aboutText: String,
    feedbackButtonText: String,
    okButtonText: String,
    dialogTitle: String,
    onFeedback: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Image(
                painter = appIcon,
                contentDescription = null,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        },
        title = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(dialogTitle)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    appName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    versionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    aboutText,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = onFeedback,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(LocalIcons.Feedback, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(feedbackButtonText)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(okButtonText) }
        }
    )
}
