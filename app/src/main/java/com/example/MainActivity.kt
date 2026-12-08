package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.MonoBadge
import com.example.ui.screens.CodecSettingsScreen
import com.example.ui.screens.CompressScreen
import com.example.ui.screens.DeviceScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.theme.Av1StudioTheme
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

private enum class StudioTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    COMPRESS(R.string.nav_compress, Icons.Filled.Compress, Icons.Outlined.Compress, "tab_compress"),
    CODEC(R.string.nav_codec, Icons.Filled.Tune, Icons.Outlined.Tune, "tab_codec"),
    HISTORY(R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "tab_history"),
    DEVICE(R.string.nav_device, Icons.Filled.PhoneAndroid, Icons.Outlined.PhoneAndroid, "tab_device")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val isDark by viewModel.isDarkTheme.collectAsStateWithLifecycle()

            Av1StudioTheme(darkTheme = isDark) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Av1StudioApp(
                        viewModel = viewModel,
                        isDarkTheme = isDark
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Av1StudioApp(
    viewModel: StudioViewModel,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(StudioTab.COMPRESS) }

    val config by viewModel.config.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val activePresetId by viewModel.activePresetId.collectAsStateWithLifecycle()
    val selectedVideo by viewModel.selectedVideo.collectAsStateWithLifecycle()
    val isProbing by viewModel.isProbingVideo.collectAsStateWithLifecycle()
    val probeError by viewModel.probeError.collectAsStateWithLifecycle()
    val estimate by viewModel.estimate.collectAsStateWithLifecycle()
    val compressionState by viewModel.compressionState.collectAsStateWithLifecycle()
    val jobHistory by viewModel.jobHistory.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()

    // Zero-permission Android Photo Picker (Play Policy compliant on Android 13+)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onVideoPicked(uri)
        }
    }

    val launchVideoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val copyToClipboard: (String, String) -> Unit = { text, message ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("SVT-AV1 4.3.1", text))
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val playVideoUri: (String) -> Unit = { uriString ->
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_play)))
        }.onFailure {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.no_player_error)) }
        }
    }

    val shareVideoUri: (String, String) -> Unit = { uriString, name ->
        val uri = Uri.parse(uriString)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.action_share)))
        }
    }

    // Back from secondary tabs returns to Compress tab
    BackHandler(enabled = currentTab != StudioTab.COMPRESS) {
        currentTab = StudioTab.COMPRESS
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = stringResource(R.string.app_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            MonoBadge(text = "4.3.1", color = MaterialTheme.colorScheme.primary)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleTheme() },
                            modifier = Modifier.testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (isDarkTheme) "تم روشن" else "تم تیره",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    if (tab == StudioTab.DEVICE) viewModel.refreshTelemetry()
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    if (tab == StudioTab.DEVICE) viewModel.refreshTelemetry()
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                when (currentTab) {
                    StudioTab.COMPRESS -> CompressScreen(
                        telemetry = telemetry,
                        config = config,
                        customPresets = customPresets,
                        activePresetId = activePresetId,
                        selectedVideo = selectedVideo,
                        isProbing = isProbing,
                        probeError = probeError,
                        estimate = estimate,
                        compressionState = compressionState,
                        onPickVideo = launchVideoPicker,
                        onClearVideo = viewModel::clearSelectedVideo,
                        onSelectPreset = viewModel::applyPreset,
                        onStartCompression = viewModel::startCompression,
                        onCancelCompression = viewModel::cancelCompression,
                        onDismissResult = viewModel::dismissCompressionResult,
                        onOpenSettings = { currentTab = StudioTab.CODEC },
                        onOpenDeviceTab = {
                            viewModel.refreshTelemetry()
                            currentTab = StudioTab.DEVICE
                        },
                        onCopyCli = { cmd ->
                            copyToClipboard(cmd, context.getString(R.string.copied_snackbar))
                        },
                        onPlayUri = playVideoUri,
                        onShareUri = shareVideoUri,
                        modifier = Modifier.weight(1f)
                    )

                    StudioTab.CODEC -> CodecSettingsScreen(
                        config = config,
                        telemetry = telemetry,
                        customPresets = customPresets,
                        selectedVideoName = selectedVideo?.displayName ?: "input.mp4",
                        onUpdateConfig = viewModel::updateConfig,
                        onResetDefaults = {
                            viewModel.resetToS20FeDefaults()
                            scope.launch {
                                snackbarHostState.showSnackbar("تنظیمات به پیش‌فرض Galaxy S20 FE 5G بازنشانی شد")
                            }
                        },
                        onSaveCustomPreset = { name ->
                            viewModel.saveCurrentAsPreset(name)
                            scope.launch {
                                snackbarHostState.showSnackbar("پروفایل «$name» ذخیره شد")
                            }
                        },
                        onDeleteCustomPreset = viewModel::deleteCustomPreset,
                        onApplyPreset = { preset ->
                            viewModel.applyPreset(preset)
                            scope.launch {
                                snackbarHostState.showSnackbar("پروفایل «${preset.nameFa}» اعمال شد")
                            }
                        },
                        onCopyCli = { cmd ->
                            copyToClipboard(cmd, context.getString(R.string.copied_snackbar))
                        },
                        modifier = Modifier.weight(1f)
                    )

                    StudioTab.HISTORY -> HistoryScreen(
                        records = jobHistory,
                        onPlayUri = playVideoUri,
                        onShareUri = shareVideoUri,
                        onDeleteItem = viewModel::deleteHistoryItem,
                        onClearAll = viewModel::clearHistory,
                        modifier = Modifier.weight(1f)
                    )

                    StudioTab.DEVICE -> DeviceScreen(
                        telemetry = telemetry,
                        onRefresh = viewModel::refreshTelemetry,
                        onCopyNdkCommand = { cmd ->
                            copyToClipboard(cmd, "دستورات کامپایل NDK در حافظه کپی شد")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
