package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppLanguage
import com.example.ime.ImeStatusHelper
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupGuideScreen
import com.example.ui.screens.TypingStudioScreen
import com.example.ui.theme.MyanKeyTheme
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var requestedTab by mutableStateOf<AppTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedTab = parseRequestedTab(intent)
        enableEdgeToEdge()
        setContent {
            MyanKeyApp(
                requestedTab = requestedTab,
                onRequestedTabConsumed = { requestedTab = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedTab = parseRequestedTab(intent)
    }

    private fun parseRequestedTab(intent: Intent?): AppTab? {
        val tabName = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return null
        return AppTab.entries.firstOrNull { it.name == tabName }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun MyanKeyApp(
    requestedTab: AppTab? = null,
    onRequestedTabConsumed: () -> Unit = {},
    viewModel: MainViewModel = viewModel()
) {
    val activityContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val recentEmojis by viewModel.recentEmojis.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val learnedWords by viewModel.learnedWords.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()

    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current

    val localizedConfiguration = remember(baseConfiguration, settings.appLanguage) {
        val targetLocale = Locale.forLanguageTag(settings.appLanguage.languageTag)
        Configuration(baseConfiguration).apply {
            setLocale(targetLocale)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                setLocales(LocaleList(targetLocale))
            }
        }
    }
    val localizedContext = remember(activityContext, localizedConfiguration) {
        val localizedResources = activityContext.createConfigurationContext(localizedConfiguration).resources
        LocalizedActivityContextWrapper(
            base = activityContext,
            localizedResources = localizedResources
        )
    }

    val compositionLocals = buildList {
        add(LocalConfiguration provides localizedConfiguration)
        add(LocalContext provides localizedContext)
        if (activityResultRegistryOwner != null) {
            add(LocalActivityResultRegistryOwner provides activityResultRegistryOwner)
        }
        if (onBackPressedDispatcherOwner != null) {
            add(LocalOnBackPressedDispatcherOwner provides onBackPressedDispatcherOwner)
        }
    }.toTypedArray()

    CompositionLocalProvider(*compositionLocals) {
        MyanKeyTheme(
            darkTheme = settings.theme.isDarkTheme(systemDark),
            burmeseTypography = settings.appLanguage == AppLanguage.BURMESE
        ) {

    var currentTab by rememberSaveable { mutableStateOf(requestedTab ?: AppTab.STUDIO) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            currentTab = requestedTab
            onRequestedTabConsumed()
        }
    }

    // Refresh IME enabled/selected status whenever user returns from Settings or system picker
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
                viewModel.syncSystemClipboard()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Handle system Back on secondary tabs by returning to Studio
    BackHandler(enabled = currentTab != AppTab.STUDIO) {
        currentTab = AppTab.STUDIO
    }

    val destinations = remember {
        listOf(
            NavDestination(
                tab = AppTab.STUDIO,
                labelRes = R.string.nav_type,
                selectedIcon = Icons.Filled.Edit,
                unselectedIcon = Icons.Outlined.Edit,
                testTag = "nav_studio"
            ),
            NavDestination(
                tab = AppTab.SETUP,
                labelRes = R.string.nav_setup,
                selectedIcon = Icons.Filled.Keyboard,
                unselectedIcon = Icons.Outlined.Keyboard,
                testTag = "nav_setup"
            ),
            NavDestination(
                tab = AppTab.SETTINGS,
                labelRes = R.string.nav_settings,
                selectedIcon = Icons.Filled.Tune,
                unselectedIcon = Icons.Outlined.Tune,
                testTag = "nav_settings"
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useRail) {
                    NavigationRail {
                        destinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        AppTab.STUDIO -> TypingStudioScreen(
                            studioState = studioState,
                            settings = settings,
                            recentEmojis = recentEmojis,
                            clipboardItems = clipboardItems,
                            imeStatus = imeStatus,
                            onModeChange = viewModel::onModeChange,
                            onBuiltInCommit = viewModel::onBuiltInCommit,
                            onBuiltInPasteClipboard = viewModel::onBuiltInPasteRaw,
                            onCaptureClipboard = { text -> viewModel.captureClipboardText(text, pinned = false) },
                            onTogglePinClipboard = viewModel::togglePinClipboardItem,
                            onDeleteClipboard = viewModel::deleteClipboardItem,
                            onClearUnpinnedClipboard = viewModel::clearUnpinnedClipboard,
                            onSyncClipboard = viewModel::syncSystemClipboard,
                            onEnableClipboardHistory = {
                                viewModel.setClipboardHistoryEnabled(true)
                                viewModel.syncSystemClipboard()
                            },
                            onBuiltInReplaceLastCommit = viewModel::onBuiltInReplaceLastCommit,
                            onEmojiPicked = viewModel::recordRecentEmoji,
                            onBuiltInMoveCursor = viewModel::onBuiltInMoveCursor,
                            onBuiltInBackspace = viewModel::onBuiltInBackspace,
                            onBuiltInEnter = viewModel::onBuiltInEnter,
                            onSuggestionClick = viewModel::onSuggestionClick,
                            onSystemTextChanged = viewModel::onSystemTextChanged,
                            onToggleBuiltInMode = viewModel::setUseBuiltInKeyboard,
                            onToggleSplitWide = viewModel::setSplitOnWideScreens,
                            onClearText = viewModel::clearStudioText,
                            onCopiedMessage = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            },
                            onOpenSetup = { currentTab = AppTab.SETUP },
                            onOpenSettings = { currentTab = AppTab.SETTINGS },
                            onOpenImePicker = {
                                ImeStatusHelper.showInputMethodPicker(activityContext)
                                viewModel.refreshImeStatus()
                            }
                        )

                        AppTab.SETUP -> SetupGuideScreen(
                            imeStatus = imeStatus,
                            onOpenImeSettings = {
                                ImeStatusHelper.openInputMethodSettings(activityContext)
                            },
                            onOpenImePicker = {
                                ImeStatusHelper.showInputMethodPicker(activityContext)
                                viewModel.refreshImeStatus()
                            }
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            clipboardItems = clipboardItems,
                            learnedWords = learnedWords,
                            onSelectAppLanguage = viewModel::setAppLanguage,
                            onSelectTheme = viewModel::setTheme,
                            onToggleAutoOrderCorrection = viewModel::setAutoOrderCorrection,
                            onSelectTypingStyle = viewModel::setTypingStyle,
                            onSelectSecondaryKeyGesture = viewModel::setSecondaryKeyGesture,
                            onToggleSuggestions = viewModel::setShowSuggestions,
                            onToggleNumberRow = viewModel::setShowNumberRow,
                            onToggleHints = viewModel::setShowHintLabels,
                            onToggleHaptic = viewModel::setHapticFeedback,
                            onSelectHapticStrength = viewModel::setHapticStrength,
                            onSelectKeyHeight = viewModel::setKeyHeight,
                            onSelectKeyFontSize = viewModel::setKeyFontSize,
                            onSelectDefaultLanguage = viewModel::setDefaultLanguage,
                            onToggleSplitWide = viewModel::setSplitOnWideScreens,
                            onUpdateCustomMyanmarOrder = viewModel::setCustomMyanmarOrder,
                            onResetCustomMyanmarOrder = viewModel::resetCustomMyanmarOrder,
                            onToggleClipboardHistory = viewModel::setClipboardHistoryEnabled,
                            onToggleLocalWordMemory = viewModel::setLocalWordMemoryEnabled,
                            onAddPinnedClip = { text -> viewModel.captureClipboardText(text, pinned = true) },
                            onSyncClipboard = viewModel::syncSystemClipboard,
                            onTogglePinClipboard = viewModel::togglePinClipboardItem,
                            onDeleteClipboard = viewModel::deleteClipboardItem,
                            onClearUnpinnedClipboard = viewModel::clearUnpinnedClipboard,
                            onClearAllClipboard = viewModel::clearAllClipboard,
                            onAddLearnedWord = viewModel::addCustomLearnedWord,
                            onDeleteLearnedWord = viewModel::deleteLearnedWord,
                            onClearLearnedWords = viewModel::clearLearnedWords,
                            onShowMessage = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    }
    }
}

/**
 * Overrides localized Resources for in-app English/Burmese switching while preserving the
 * Activity base context chain so ActivityResultRegistryOwner and system services remain intact.
 */
private class LocalizedActivityContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
    override fun getAssets(): AssetManager = localizedResources.assets
}
