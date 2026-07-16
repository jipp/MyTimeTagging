package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable

@Composable
expect fun PlatformAppContainer(content: @Composable () -> Unit)
