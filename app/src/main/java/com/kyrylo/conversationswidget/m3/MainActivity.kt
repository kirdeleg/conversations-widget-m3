package com.kyrylo.conversationswidget.m3

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyrylo.conversationswidget.m3.data.LocaleHelper
import com.kyrylo.conversationswidget.m3.data.model.AppLanguage
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.model.DisplayMode
import com.kyrylo.conversationswidget.m3.data.model.WidgetSizePreset
import com.kyrylo.conversationswidget.m3.launch.OpenConversationActivity
import com.kyrylo.conversationswidget.m3.ui.MainUiState
import com.kyrylo.conversationswidget.m3.ui.MainViewModel
import com.kyrylo.conversationswidget.m3.ui.screens.AppsPickerScreen
import com.kyrylo.conversationswidget.m3.ui.screens.FeedScreen
import com.kyrylo.conversationswidget.m3.ui.screens.WidgetHomeScreen
import com.kyrylo.conversationswidget.m3.ui.theme.ConversationsM3ExpressiveTheme
import com.kyrylo.conversationswidget.m3.widget.ConversationsWidgetReceiver
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory(application)
    }

    private var configureWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureFlow: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleConfigureIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val localizedCtx = remember(uiState.settings.language) {
                LocaleHelper.localizedContext(this, uiState.settings.language)
            }

            CompositionLocalProvider(LocalContext provides localizedCtx) {
                ConversationsM3ExpressiveTheme {
                    ConversationsCompanionScaffold(
                        uiState = uiState,
                        isConfigureFlow = isConfigureFlow,
                        onFinishConfigure = { finishConfigureSuccess() },
                        onOpenNotificationAccess = { openNotificationListenerSettings() },
                        onOpenAppDetails = { openAppDetailsSettings() },
                        onPinWidget = { requestPinConversationsWidget(localizedCtx) },
                        onSelectPreviewSize = { viewModel.selectPreviewSize(it) },
                        onSelectDisplayMode = { viewModel.setDisplayMode(it) },
                        onSelectLanguage = { viewModel.setLanguage(it) },
                        onToggleDemoMode = { viewModel.setDemoMode(it) },
                        onSearchQueryChange = { viewModel.setSearchQuery(it) },
                        onTogglePackage = { pkg, enabled -> viewModel.setPackageEnabled(pkg, enabled) },
                        onResetDefaults = { viewModel.resetToDefaultPackages() },
                        onResyncNow = { viewModel.resyncNow() },
                        onClearHistory = { viewModel.clearHistory() },
                        hasLivePendingIntent = { viewModel.hasLivePendingIntent(it) },
                        onOpenConversation = { openConversation(it) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshEnvironment()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleConfigureIntent(intent)
    }

    private fun handleConfigureIntent(incoming: Intent?) {
        val widgetId = incoming?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        isConfigureFlow = incoming?.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE &&
            widgetId != AppWidgetManager.INVALID_APPWIDGET_ID

        if (isConfigureFlow) {
            configureWidgetId = widgetId
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
            )
        }
    }

    private fun finishConfigureSuccess() {
        if (configureWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, configureWidgetId),
            )
        }
        viewModel.resyncNow()
        finish()
    }

    private fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    private fun openAppDetailsSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    private fun openConversation(item: ConversationItem) {
        val intent = OpenConversationActivity.createIntent(
            context = this,
            conversationKey = item.key,
            packageName = item.packageName,
            isDemo = item.isDemo,
        )
        runCatching { startActivity(intent) }
    }

    private fun requestPinConversationsWidget(localizedCtx: Context): String {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) {
            return localizedCtx.getString(R.string.pin_widget_unsupported)
        }
        val provider = ComponentName(this, ConversationsWidgetReceiver::class.java)
        manager.requestPinAppWidget(provider, null, null)
        return localizedCtx.getString(R.string.pin_widget_sent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationsCompanionScaffold(
    uiState: MainUiState,
    isConfigureFlow: Boolean,
    onFinishConfigure: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onPinWidget: () -> String,
    onSelectPreviewSize: (WidgetSizePreset) -> Unit,
    onSelectDisplayMode: (DisplayMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onResyncNow: () -> Unit,
    onClearHistory: () -> Unit,
    hasLivePendingIntent: (String) -> Boolean,
    onOpenConversation: (ConversationItem) -> Unit,
) {
    val ctx = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val topTitle = when (selectedTab) {
        0 -> ctx.getString(R.string.app_name)
        1 -> ctx.getString(R.string.tab_apps)
        else -> ctx.getString(R.string.title_feed)
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = topTitle) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (isConfigureFlow) {
                ExtendedFloatingActionButton(
                    onClick = onFinishConfigure,
                    icon = { Icon(Icons.Rounded.Check, contentDescription = null) },
                    text = { Text(ctx.getString(R.string.configure_done)) },
                )
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                    label = { Text(ctx.getString(R.string.tab_widget)) },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
                    label = { Text(ctx.getString(R.string.tab_apps)) },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Forum, contentDescription = null) },
                    label = { Text(ctx.getString(R.string.tab_feed)) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                0 -> WidgetHomeScreen(
                    uiState = uiState,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onOpenAppDetails = onOpenAppDetails,
                    onSelectPreviewSize = onSelectPreviewSize,
                    onSelectDisplayMode = onSelectDisplayMode,
                    onSelectLanguage = onSelectLanguage,
                    onToggleDemoMode = onToggleDemoMode,
                    onPinWidget = {
                        val msg = onPinWidget()
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onResyncNow = {
                        onResyncNow()
                        scope.launch {
                            snackbarHostState.showSnackbar(ctx.getString(R.string.snackbar_widget_updated))
                        }
                    },
                    onConversationClick = onOpenConversation,
                )

                1 -> AppsPickerScreen(
                    uiState = uiState,
                    onSearchQueryChange = onSearchQueryChange,
                    onTogglePackage = onTogglePackage,
                    onResetDefaults = {
                        onResetDefaults()
                        scope.launch {
                            snackbarHostState.showSnackbar(ctx.getString(R.string.snackbar_defaults_restored))
                        }
                    },
                )

                else -> FeedScreen(
                    uiState = uiState,
                    hasLivePendingIntent = hasLivePendingIntent,
                    onConversationClick = onOpenConversation,
                    onResyncNow = {
                        onResyncNow()
                        scope.launch {
                            snackbarHostState.showSnackbar(ctx.getString(R.string.snackbar_notifications_synced))
                        }
                    },
                    onClearHistory = {
                        onClearHistory()
                        scope.launch {
                            snackbarHostState.showSnackbar(ctx.getString(R.string.snackbar_history_cleared))
                        }
                    },
                )
            }
        }
    }
}
