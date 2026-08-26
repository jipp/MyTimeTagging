package de.wobilix.mytimetagging

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import de.wobilix.ui.components.GlassSurface
import de.wobilix.ui.LocalIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mytimetagging.shared.generated.resources.Res
import mytimetagging.shared.generated.resources.about_app
import mytimetagging.shared.generated.resources.action_clock_in
import mytimetagging.shared.generated.resources.action_clock_out
import mytimetagging.shared.generated.resources.action_flx
import mytimetagging.shared.generated.resources.action_ill
import mytimetagging.shared.generated.resources.action_oncl
import mytimetagging.shared.generated.resources.action_trav_in
import mytimetagging.shared.generated.resources.action_trav_out
import mytimetagging.shared.generated.resources.action_vacation
import mytimetagging.shared.generated.resources.app_icon
import mytimetagging.shared.generated.resources.app_name
import mytimetagging.shared.generated.resources.bulk_delete_title
import mytimetagging.shared.generated.resources.button_add
import mytimetagging.shared.generated.resources.button_ok
import mytimetagging.shared.generated.resources.export_cancelled
import mytimetagging.shared.generated.resources.export_success
import mytimetagging.shared.generated.resources.feedback_title
import mytimetagging.shared.generated.resources.import_success
import mytimetagging.shared.generated.resources.info_title
import mytimetagging.shared.generated.resources.label_travel
import mytimetagging.shared.generated.resources.label_version
import mytimetagging.shared.generated.resources.nav_data_input
import mytimetagging.shared.generated.resources.nav_edit_data
import mytimetagging.shared.generated.resources.nav_export
import mytimetagging.shared.generated.resources.nav_import
import mytimetagging.shared.generated.resources.nav_settings
import mytimetagging.shared.generated.resources.nav_show_data
import mytimetagging.shared.generated.resources.nav_statistics
import mytimetagging.shared.generated.resources.stats_no_data
import mytimetagging.shared.generated.resources.stats_overview
import mytimetagging.shared.generated.resources.stats_total_hours
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.ktor.client.HttpClient
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable
sealed interface Route {
    @Serializable data object DataInput : Route
    @Serializable data object ShowData : Route
    @Serializable data object EditData : Route
    @Serializable data object Statistics : Route
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val navController = rememberNavController()
    
    val databaseHelper = koinInject<DatabaseHelper>()
    val settings = koinInject<Settings>()
    val httpClient = koinInject<HttpClient>()

    val viewModel = koinViewModel<TimeTaggingViewModel>()
    val settingsViewModel = koinViewModel<SettingsViewModel>()
    val appViewModel = koinViewModel<AppViewModel>()
    val feedbackViewModel = koinViewModel<FeedbackViewModel>()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshEntries()
    }

    val themeMode by settingsViewModel.themeMode.collectAsState()

    // We still keep appViewModel for dialog states
    val showSettingsDialog by appViewModel.showSettingsDialog.collectAsState()
    val showInfoDialog by appViewModel.showInfoDialog.collectAsState()
    val showBulkDeleteDialog by appViewModel.showBulkDeleteDialog.collectAsState()
    val snackbarMessage by appViewModel.snackbarMessage.collectAsState()

    val entries by viewModel.entries.collectAsState()
    val deductLunch by settingsViewModel.deductLunchBreak.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()

    LaunchedEffect(deductLunch) {
        viewModel.setDeductLunch(deductLunch)
    }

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

    val adaptiveInfo = currentWindowAdaptiveInfo()
    val isExpanded = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

    LaunchedEffect(isExpanded) {
        appViewModel.setExpanded(isExpanded)
    }

    MyTimeTaggingTheme(darkTheme = darkTheme) {
        val appBarContainerColor = MaterialTheme.colorScheme.primary
        val appBarContentColor = MaterialTheme.colorScheme.onPrimary

        PlatformAppContainer {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val destination = navBackStackEntry?.destination
            
            val isShowData = destination?.hasRoute<Route.ShowData>() == true
            val isEditData = destination?.hasRoute<Route.EditData>() == true
            val isStatistics = destination?.hasRoute<Route.Statistics>() == true
            val isDataInput = destination?.hasRoute<Route.DataInput>() == true
            
            val shouldShowSupportingPane = isExpanded && (isShowData || isStatistics)

            NavigationSuiteScaffold(
            navigationSuiteItems = {
                item(
                    icon = { Icon(LocalIcons.Input, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_data_input),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        ) 
                    },
                    selected = isDataInput,
                    onClick = { 
                        navController.navigate(Route.DataInput) {
                            popUpTo(Route.DataInput) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
                item(
                    icon = { Icon(LocalIcons.Visibility, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_show_data),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        ) 
                    },
                    selected = isShowData,
                    onClick = { 
                        navController.navigate(Route.ShowData) {
                            launchSingleTop = true
                        }
                    },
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
                    selected = isEditData,
                    onClick = { 
                        navController.navigate(Route.EditData) {
                            launchSingleTop = true
                        }
                    },
                )
                item(
                    icon = { Icon(LocalIcons.BarChart, contentDescription = null) },
                    label = { 
                        Text(
                            stringResource(Res.string.nav_statistics),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis, softWrap = false,
                            ) 
                    },
                    selected = isStatistics,
                    onClick = { 
                        navController.navigate(Route.Statistics) {
                            launchSingleTop = true
                        }
                    },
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
                        navigationIcon = {},
                        actions = {
                            IconButton(onClick = { appViewModel.setShowInfoDialog(show = true) }) {
                                Icon(Icons.Default.Info, contentDescription = stringResource(Res.string.info_title))
                            }
                            if (isEditData) {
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
                                        Icon(LocalIcons.Upload, contentDescription = stringResource(Res.string.nav_import))
                                    }
                                    IconButton(onClick = { appViewModel.setShowBulkDeleteDialog(show = true) }) {
                                        Icon(LocalIcons.DeleteSweep, contentDescription = stringResource(Res.string.bulk_delete_title))
                                    }
                                }
                            }
                            if (isShowData) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val entries = viewModel.getEntriesForExport()
                                                val format = settingsViewModel.exportFormat.value
                                                val content = withContext(Dispatchers.Default) { buildExport(entries, format) }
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
                                        }
                                    ) {
                                        Icon(LocalIcons.Download, contentDescription = stringResource(Res.string.nav_export))
                                    }
                            }
                            if (!isDataInput) {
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
                        NavHost(
                            navController = navController,
                            startDestination = Route.DataInput,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable<Route.DataInput> { DataInputScreen(viewModel) }
                            composable<Route.ShowData> { DataShowScreen(viewModel, settingsViewModel) }
                            composable<Route.EditData> { EditDataScreen(viewModel) }
                            composable<Route.Statistics> { StatisticsScreen(viewModel, settingsViewModel) }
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
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        val totalMillis by viewModel.totalWorkMillis.collectAsState()
                                        val oncl by viewModel.onclCount.collectAsState()
                                        val ill by viewModel.illCount.collectAsState()
                                        val vac by viewModel.vacationCount.collectAsState()
                                        val flx by viewModel.flxCount.collectAsState()
                                        
                                        StatRow(stringResource(Res.string.stats_total_hours), formatDuration(totalMillis, durationFormat))
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                        StatRow(getActionLabel(Action.ONCL), oncl.toString())
                                        StatRow(getActionLabel(Action.ILL), ill.toString())
                                        StatRow(getActionLabel(Action.VAC), vac.toString())
                                        StatRow(getActionLabel(Action.FLX), flx.toString())
                                    }
                                }
                                
                                Text(
                                    stringResource(Res.string.nav_statistics),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                GlassSurface(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                        Text(
                                            stringResource(Res.string.stats_no_data).takeIf { entries.isEmpty() } ?: "Detailed view available in Statistics tab",
                                            style = MaterialTheme.typography.bodyMedium,
                                            textAlign = TextAlign.Center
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
        icon = {
            Image(
                painter = painterResource(Res.drawable.app_icon),
                contentDescription = null,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        },
        title = { 
            Text(
                stringResource(Res.string.info_title),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            ) 
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    BuildKonfig.APP_NAME, 
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${stringResource(Res.string.label_version)} ${BuildKonfig.VERSION_NAME} (${BuildKonfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(Res.string.about_app),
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
        Text(
            text = label, 
            style = MaterialTheme.typography.bodyMedium, 
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value, 
            style = MaterialTheme.typography.bodyLarge, 
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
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
        Action.FLX -> stringResource(Res.string.action_flx)
        Action.TRAV_IN -> if (detailed) stringResource(Res.string.action_trav_in) else stringResource(Res.string.label_travel)
        Action.TRAV_OUT -> if (detailed) stringResource(Res.string.action_trav_out) else stringResource(Res.string.label_travel)
        else -> actionId
    }
}

