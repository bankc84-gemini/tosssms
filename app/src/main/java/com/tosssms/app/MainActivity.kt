package com.tosssms.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tosssms.app.data.model.ThemeMode
import com.tosssms.app.ui.HistoryFilter
import com.tosssms.app.ui.HistoryScreen
import com.tosssms.app.ui.HomeScreen
import com.tosssms.app.ui.MainTab
import com.tosssms.app.ui.MainUiState
import com.tosssms.app.ui.MainViewModel
import com.tosssms.app.ui.RulesScreen
import com.tosssms.app.ui.theme.StatusColors
import com.tosssms.app.ui.theme.TossSmsTheme
import com.tosssms.app.ui.theme.resolveIsDarkTheme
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
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = resolveIsDarkTheme(uiState.themeMode)

            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            TossSmsTheme(themeMode = uiState.themeMode) {
                TossSmsRootScreen(viewModel = viewModel, uiState = uiState)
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
private fun TossSmsRootScreen(
    viewModel: MainViewModel,
    uiState: MainUiState
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showSettingsDialog by remember { mutableStateOf(false) }

    // 홈 이외의 탭에서는 시스템 뒤로가기를 누르면 앱 종료 대신 홈 화면으로 복귀
    BackHandler(enabled = uiState.selectedTab != MainTab.HOME) {
        viewModel.selectTab(MainTab.HOME)
    }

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
                navigationIcon = {
                    if (uiState.selectedTab != MainTab.HOME) {
                        IconButton(onClick = { viewModel.selectTab(MainTab.HOME) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "홈으로 돌아가기"
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = when (uiState.selectedTab) {
                            MainTab.HOME -> "TossSMS"
                            MainTab.RULES -> "필터 규칙"
                            MainTab.HISTORY -> "전달 내역"
                        },
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                actions = {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "테마 및 앱 설정"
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
                onRetryAllFailed = viewModel::retryAllFailed,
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

    if (showSettingsDialog) {
        AppSettingsDialog(
            themeMode = uiState.themeMode,
            notifyOnSuccess = uiState.notifyOnSuccess,
            notifyOnFailure = uiState.notifyOnFailure,
            onSelectThemeMode = viewModel::setThemeMode,
            onToggleNotifySuccess = viewModel::setNotifyOnSuccess,
            onToggleNotifyFailure = viewModel::setNotifyOnFailure,
            onOpenSystemAppInfo = {
                showSettingsDialog = false
                context.startActivity(PermissionHelper.createAppSettingsIntent(context))
            },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun AppSettingsDialog(
    themeMode: ThemeMode,
    notifyOnSuccess: Boolean,
    notifyOnFailure: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleNotifySuccess: (Boolean) -> Unit,
    onToggleNotifyFailure: (Boolean) -> Unit,
    onOpenSystemAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("앱 설정", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "화면 테마",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                ThemeMode.entries.forEach { mode ->
                    val selected = themeMode == mode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectThemeMode(mode) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectThemeMode(mode) }
                                )
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusColors.Success,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("전달 완료 시 상단바 알림", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = notifyOnSuccess, onCheckedChange = onToggleNotifySuccess)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("실패 시 즉시 푸시 알림", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = notifyOnFailure, onCheckedChange = onToggleNotifyFailure)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                OutlinedButton(
                    onClick = onOpenSystemAppInfo,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("휴대폰 앱 정보 열기")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("닫기")
            }
        }
    )
}
