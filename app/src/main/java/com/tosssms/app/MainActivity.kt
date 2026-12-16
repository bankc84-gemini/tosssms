package com.tosssms.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tosssms.app.ui.HistoryFilter
import com.tosssms.app.ui.HistoryScreen
import com.tosssms.app.ui.HomeScreen
import com.tosssms.app.ui.MainTab
import com.tosssms.app.ui.MainViewModel
import com.tosssms.app.ui.RulesScreen
import com.tosssms.app.ui.theme.StatusColors
import com.tosssms.app.ui.theme.TossSmsTheme
import com.tosssms.app.util.CsvExporter
import com.tosssms.app.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as TossSmsApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNavigationIntent(intent)

        setContent {
            TossSmsTheme {
                TossSmsRootScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_OPEN_TAB)) {
            TAB_FAILURES -> viewModel.openFailureHistory()
            TAB_HISTORY -> {
                viewModel.selectHistoryFilter(HistoryFilter.ALL)
                viewModel.selectTab(MainTab.HISTORY)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_FAILURES = "failures"
        const val TAB_HISTORY = "history"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TossSmsRootScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshEnvironment(context)
    }

    val batteryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshEnvironment(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshEnvironment(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Text(
                        text = "TossSMS",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "앱 설정"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    MainTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            MainTab.HOME -> Icons.Default.Home
                            MainTab.RULES -> Icons.AutoMirrored.Filled.CompareArrows
                            MainTab.HISTORY -> Icons.Default.History
                        }
                        NavigationBarItem(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            icon = {
                                if (tab == MainTab.HISTORY && uiState.totalFailureCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(containerColor = StatusColors.Failed) {
                                                Text("${uiState.totalFailureCount}")
                                            }
                                        }
                                    ) {
                                        Icon(icon, contentDescription = tab.title)
                                    }
                                } else {
                                    Icon(icon, contentDescription = tab.title)
                                }
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontWeight = if (uiState.selectedTab == tab) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when (uiState.selectedTab) {
            MainTab.HOME -> HomeScreen(
                uiState = uiState,
                onToggleMaster = { enabled -> viewModel.setMasterEnabled(context, enabled) },
                onToggleNotifyFailure = viewModel::setNotifyOnFailure,
                onToggleNotifySuccess = viewModel::setNotifyOnSuccess,
                onRequestPermissions = {
                    permissionLauncher.launch(PermissionHelper.requiredRuntimePermissions())
                },
                onOpenBatterySettings = {
                    runCatching {
                        batteryLauncher.launch(PermissionHelper.createBatteryOptimizationIntent(context))
                    }.onFailure {
                        context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                    }
                },
                onOpenNotificationListenerSettings = {
                    runCatching {
                        context.startActivity(PermissionHelper.createNotificationListenerSettingsIntent())
                    }.onFailure {
                        context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                    }
                },
                onOpenAppSettings = {
                    context.startActivity(PermissionHelper.createAppSettingsIntent(context))
                },
                onClearDiagnostics = viewModel::clearDiagnostics,
                onOpenRules = { viewModel.selectTab(MainTab.RULES) },
                onOpenHistory = {
                    viewModel.selectHistoryFilter(HistoryFilter.ALL)
                    viewModel.selectTab(MainTab.HISTORY)
                },
                onOpenFailures = viewModel::openFailureHistory,
                modifier = Modifier.padding(innerPadding)
            )

            MainTab.RULES -> RulesScreen(
                rules = uiState.rules,
                activeSims = uiState.activeSims,
                onSaveRule = viewModel::saveRule,
                onToggleRule = viewModel::toggleRule,
                onDuplicateRule = viewModel::duplicateRule,
                onDeleteRule = viewModel::deleteRule,
                modifier = Modifier.padding(innerPadding)
            )

            MainTab.HISTORY -> HistoryScreen(
                uiState = uiState,
                onSelectFilter = viewModel::selectHistoryFilter,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onRetryLog = viewModel::retryLog,
                onRetryAllFailed = viewModel::retryAllFailed,
                onAcknowledgeAllFailures = viewModel::acknowledgeAllFailures,
                onDeleteLog = viewModel::deleteLog,
                onDeleteByStatus = viewModel::deleteLogsByStatus,
                onDeleteAll = viewModel::deleteAllLogs,
                onExportCsv = {
                    coroutineScope.launch {
                        val snapshot = withContext(Dispatchers.IO) {
                            (context.applicationContext as TossSmsApplication)
                                .container.repository.getAllLogsSnapshot()
                        }
                        if (snapshot.isEmpty()) {
                            viewModel.showMessage("내보낼 전달 내역이 없습니다.")
                        } else {
                            val shareIntent = withContext(Dispatchers.IO) {
                                CsvExporter.createShareIntent(context, snapshot)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "전달 내역 CSV 공유"))
                        }
                    }
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
