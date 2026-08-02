package de.wobilix.mytimetagging

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.window.core.layout.WindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import mytimetagging.shared.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

enum class Screen { DataInput, ShowData, EditData, Statistics }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(deps: AppDependencies) {
    val viewModel = viewModel { TimeTaggingViewModel(deps.databaseHelper, deps.settings) }
    val settingsViewModel = viewModel { SettingsViewModel(deps.settings) }
    val appViewModel = viewModel { AppViewModel() }
    val feedbackViewModel = viewModel {
        FeedbackViewModel(FeedbackRepository(FeedbackViewModel.createHttpClient()))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshEntries()
    }

    val themeMode by settingsViewModel.themeMode.collectAsState()

    val currentScreen by appViewModel.currentScreen.collectAsState()
    val showSettingsDialog by appViewModel.showSettingsDialog.collectAsState()
    val showInfoDialog by appViewModel.showInfoDialog.collectAsState()
    val showBulkDeleteDialog by appViewModel.showBulkDeleteDialog.collectAsState()
    val snackbarMessage by appViewModel.snackbarMessage.collectAsState()
    val shouldShowSupportingPane by appViewModel.shouldShowSupportingPane.collectAsState()

    val entries by viewModel.entries.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val deductLunch by settingsViewModel.deductLunchBreak.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            appViewModel.setSnackbarMessage(null)
        }
    }

    val darkTheme = when (themeMode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> isSystemInDarkTheme()
    }

    val platform = remember { getPlatformType() }
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val isExpanded = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

    LaunchedEffect(isExpanded) {
        appViewModel.setExpanded(isExpanded)
    }

    val appBarContainerColor = if (platform == PlatformType.IOS) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.primary
    }

    val appBarContentColor = if (platform == PlatformType.IOS) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    MyTimeTaggingTheme(darkTheme = darkTheme) {
        PlatformAppContainer {
            NavigationSuiteScaffold(
            navigationSuiteItems = {
                item(
                    icon = { Icon(Icons.AutoMirrored.Filled.Input, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_data_input),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        ) 
                    },
                    selected = currentScreen == Screen.DataInput,
                    onClick = { appViewModel.navigateTo(Screen.DataInput) },
                )
                item(
                    icon = { Icon(Icons.Default.Visibility, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_show_data),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        ) 
                    },
                    selected = currentScreen == Screen.ShowData,
                    onClick = { appViewModel.navigateTo(Screen.ShowData) },
                )
                item(
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_edit_data),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        ) 
                    },
                    selected = currentScreen == Screen.EditData,
                    onClick = { appViewModel.navigateTo(Screen.EditData) },
                )
                item(
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_statistics),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                            ) 
                    },
                    selected = currentScreen == Screen.Statistics,
                    onClick = { appViewModel.navigateTo(Screen.Statistics) },
                )
                item(
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_settings),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        ) 
                    },
                    selected = false,
                    onClick = { appViewModel.setShowSettingsDialog(show = true) },
                )
            }
        ) {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                stringResource(Res.string.app_name),
                                maxLines = 1,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { appViewModel.setShowInfoDialog(show = true) }) {
                                Icon(Icons.Default.Info, contentDescription = stringResource(Res.string.info_title))
                            }
                        },
                        actions = {
                            if (currentScreen == Screen.EditData) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.requestAddDialog() }) {
                                        Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.button_add))
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            val fileData = pickFileAndReadContent()
                                            if (fileData != null) {
                                                val count = viewModel.importEntries(fileData.content, fileData.name)
                                                appViewModel.setSnackbarMessage(getString(Res.string.import_success, count))
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Default.Upload, contentDescription = stringResource(Res.string.nav_import))
                                    }
                                    IconButton(onClick = { appViewModel.setShowBulkDeleteDialog(show = true) }) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(Res.string.bulk_delete_title))
                                    }
                                }
                            }
                            if (currentScreen == Screen.ShowData) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val entries = viewModel.getEntriesForExport()
                                        val format = settingsViewModel.exportFormat.value
                                        val content = buildExport(entries, format)
                                        val start = entries.minOfOrNull { it.timestamp } ?: startOfMonthMillis()
                                        val end = entries.maxOfOrNull { it.timestamp } ?: endOfMonthMillis()
                                        val startDate = formatDateYYYYMMDD(start)
                                        val endDate = formatDateYYYYMMDD(end)
                                        val fileName = "mytimetagging_${startDate}_$endDate.${exportFileExtension(format)}"
                                        val path = saveFileToExportFolder(fileName, content, settingsViewModel.exportFolder.value)
                                        if (path != null) {
                                            appViewModel.setSnackbarMessage(getString(Res.string.export_success, path))
                                        } else {
                                            appViewModel.setSnackbarMessage(getString(Res.string.export_cancelled))
                                        }
                                    }
                                }) {
                                    Icon(Icons.Default.Download, contentDescription = stringResource(Res.string.nav_export))
                                }
                            }
                            if ((currentScreen == Screen.ShowData || currentScreen == Screen.EditData || currentScreen == Screen.Statistics)) {
                                YearSelector(viewModel)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = appBarContainerColor,
                            titleContentColor = appBarContentColor,
                            navigationIconContentColor = appBarContentColor,
                            actionIconContentColor = appBarContentColor
                        )
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Row(modifier = Modifier.padding(padding).fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        key(currentScreen) {
                            when (currentScreen) {
                                Screen.DataInput -> DataInputScreen(viewModel, darkTheme)
                                Screen.ShowData -> DataShowScreen(viewModel, settingsViewModel, darkTheme)
                                Screen.EditData -> EditDataScreen(viewModel)
                                Screen.Statistics -> StatisticsScreen(viewModel, settingsViewModel, darkTheme)
                            }
                        }
                    }
                    
                    if (shouldShowSupportingPane) {
                        VerticalDivider()
                        Box(modifier = Modifier.width(350.dp).fillMaxHeight().padding(16.dp)) {
                            // Secondary Pane content: Quick Stats Overview
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    stringResource(Res.string.stats_overview),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                GlassSurface(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    darkTheme = darkTheme
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        val totalMillis = sessions.sumOf { it.effectiveDurationMillis(deductLunch) }
                                        val oncl = entries.count { it.button_id == Action.ONCL }
                                        val ill = entries.count { it.button_id == Action.ILL }
                                        val vac = entries.count { it.button_id == Action.VAC }
                                        
                                        StatRow(stringResource(Res.string.stats_total_hours), formatDuration(totalMillis, durationFormat))
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                        StatRow(getActionLabel(Action.ONCL), oncl.toString())
                                        StatRow(getActionLabel(Action.ILL), ill.toString())
                                        StatRow(getActionLabel(Action.VAC), vac.toString())
                                    }
                                }
                                
                                Text(
                                    stringResource(Res.string.nav_statistics),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                GlassSurface(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    shape = MaterialTheme.shapes.medium,
                                    darkTheme = darkTheme
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                        Text(
                                            stringResource(Res.string.stats_no_data).takeIf { entries.isEmpty() } ?: "Detailed view available in Statistics tab",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showSettingsDialog) {
                    SettingsDialog(settingsViewModel = settingsViewModel) {
                        appViewModel.setShowSettingsDialog(show = false)
                    }
                }

                if (showInfoDialog) {
                    InfoDialog(
                        onDismiss = { appViewModel.setShowInfoDialog(show = false) },
                        onFeedback = {
                            appViewModel.setShowInfoDialog(show = false)
                            feedbackViewModel.open()
                        }
                    )
                }

                if (feedbackViewModel.showDialog) {
                    FeedbackDialog(
                        isLoading = feedbackViewModel.isLoading,
                        isSuccess = feedbackViewModel.isSuccess,
                        errorMessage = feedbackViewModel.error,
                        onSubmit = { category, email, description, includeDeviceInfo ->
                            feedbackViewModel.submit(category, email, description, includeDeviceInfo)
                        },
                        onDismiss = { feedbackViewModel.dismiss() }
                    )
                }

                if (showBulkDeleteDialog) {
                    BulkDeleteDialog(
                        viewModel = viewModel,
                        onDismiss = { appViewModel.setShowBulkDeleteDialog(false) }
                    )
                }
            }
        }
    }
}
}

@Composable
fun InfoDialog(onDismiss: () -> Unit, onFeedback: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.info_title)) },
        text = {
            Column {
                Text(BuildKonfig.APP_NAME, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${stringResource(Res.string.label_version)} ${BuildKonfig.VERSION_NAME} (${BuildKonfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(Res.string.about_app),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                
                Button(
                    onClick = onFeedback,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(Icons.Default.Feedback, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.feedback_title))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.button_ok)) }
        }
    )
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun getActionLabel(actionId: String, detailed: Boolean = false): String {
    return when (actionId) {
        Action.CLOCK_IN -> stringResource(Res.string.action_clock_in)
        Action.CLOCK_OUT -> stringResource(Res.string.action_clock_out)
        Action.ONCL -> stringResource(Res.string.action_oncl)
        Action.ILL -> stringResource(Res.string.action_ill)
        Action.VAC -> stringResource(Res.string.action_vacation)
        Action.TRAV_IN -> if (detailed) stringResource(Res.string.action_trav_in) else stringResource(Res.string.label_travel)
        Action.TRAV_OUT -> if (detailed) stringResource(Res.string.action_trav_out) else stringResource(Res.string.label_travel)
        else -> actionId
    }
}

internal fun formatDuration(millis: Long, format: DurationFormat = DurationFormat.HHMM): String {
    val absMillis = if (millis < 0) -millis else millis
    val sign = if (millis < 0) "-" else ""

    return when (format) {
        DurationFormat.HHMM -> {
            val totalSeconds = absMillis / 1000
            val h = totalSeconds / 3600
            val m = (totalSeconds % 3600) / 60
            fun pad(n: Long) = n.toString().padStart(2, '0')
            "$sign${pad(h)}:${pad(m)}"
        }
        DurationFormat.Decimal -> {
            val totalHundredths = (absMillis.toDouble() / 36000.0 + 0.5).toLong()
            val h = totalHundredths / 100
            val cent = totalHundredths % 100
            "$sign$h.${cent.toString().padStart(2, '0')}"
        }
    }
}
