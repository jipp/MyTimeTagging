package de.wobilix.mytimetagging

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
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
    val feedbackViewModel = viewModel {
        FeedbackViewModel(FeedbackRepository(FeedbackViewModel.createHttpClient()))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshEntries()
    }

    val themeMode by settingsViewModel.themeMode.collectAsState()

    var currentScreen by remember { mutableStateOf(Screen.DataInput) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    val darkTheme = when (themeMode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> isSystemInDarkTheme()
    }

    MyTimeTaggingTheme(darkTheme = darkTheme) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                                .clickable {
                                    currentScreen = Screen.DataInput
                                    scope.launch { drawerState.close() }
                                }
                                .padding(24.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.Schedule,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp),
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    stringResource(Res.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        Spacer(Modifier.height(8.dp))

                        NavigationDrawerItem(
                            icon = { Icon(Icons.AutoMirrored.Filled.Input, contentDescription = null) },
                            label = { Text(stringResource(Res.string.nav_data_input)) },
                            selected = currentScreen == Screen.DataInput,
                            onClick = { currentScreen = Screen.DataInput; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Visibility, contentDescription = null) },
                            label = { Text(stringResource(Res.string.nav_show_data)) },
                            selected = currentScreen == Screen.ShowData,
                            onClick = { currentScreen = Screen.ShowData; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            label = { Text(stringResource(Res.string.nav_edit_data)) },
                            selected = currentScreen == Screen.EditData,
                            onClick = { currentScreen = Screen.EditData; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                            label = { Text(stringResource(Res.string.nav_statistics)) },
                            selected = currentScreen == Screen.Statistics,
                            onClick = { currentScreen = Screen.Statistics; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            label = { Text(stringResource(Res.string.nav_settings)) },
                            selected = false,
                            onClick = { showSettingsDialog = true; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                            label = { Text(stringResource(Res.string.nav_feedback)) },
                            selected = false,
                            onClick = { feedbackViewModel.open(); scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Info, contentDescription = null) },
                            label = { Text(stringResource(Res.string.nav_info)) },
                            selected = false,
                            onClick = { showInfoDialog = true; scope.launch { drawerState.close() } },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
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
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = stringResource(Res.string.nav_data_input))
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
                                                snackbarMessage = getString(Res.string.import_success, count)
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Default.Upload, contentDescription = stringResource(Res.string.nav_import))
                                    }
                                    IconButton(onClick = { showBulkDeleteDialog = true }) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(Res.string.bulk_delete_title))
                                    }
                                }
                            }
                            if (currentScreen == Screen.ShowData) {
                                IconButton(onClick = {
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
                                        snackbarMessage = if (path != null) {
                                            getString(Res.string.export_success, path)
                                        } else {
                                            getString(Res.string.export_cancelled)
                                        }
                                    }
                                }) {
                                    Icon(Icons.Default.Download, contentDescription = stringResource(Res.string.nav_export))
                                }
                            }
                            if (currentScreen == Screen.ShowData || currentScreen == Screen.EditData || currentScreen == Screen.Statistics) {
                                YearSelector(viewModel)
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = MaterialTheme.colorScheme.onPrimary,
                            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    key(currentScreen) {
                        when (currentScreen) {
                            Screen.DataInput -> DataInputScreen(viewModel)
                            Screen.ShowData -> DataShowScreen(viewModel, settingsViewModel)
                            Screen.EditData -> EditDataScreen(viewModel)
                            Screen.Statistics -> StatisticsScreen(viewModel, settingsViewModel)
                        }
                    }
                }

                if (showSettingsDialog) {
                    SettingsDialog(
                        settingsViewModel = settingsViewModel,
                        onDismiss = { showSettingsDialog = false }
                    )
                }

                if (showInfoDialog) {
                    InfoDialog(
                        onDismiss = { showInfoDialog = false }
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
                        onDismiss = { showBulkDeleteDialog = false }
                    )
                }
            }
        }
    }
}

@Composable
fun InfoDialog(onDismiss: () -> Unit) {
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.button_ok)) }
        }
    )
}

@Composable
fun getActionLabel(actionId: String): String {
    return when (actionId) {
        Action.CLOCK_IN -> stringResource(Res.string.action_clock_in)
        Action.CLOCK_OUT -> stringResource(Res.string.action_clock_out)
        Action.ONCL -> stringResource(Res.string.action_oncl)
        Action.ILL -> stringResource(Res.string.action_ill)
        Action.VAC -> stringResource(Res.string.action_vacation)
        Action.TRAV_IN -> stringResource(Res.string.action_trav)
        Action.TRAV_OUT -> stringResource(Res.string.action_trav)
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
