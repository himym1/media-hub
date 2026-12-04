package com.mediahub.android.feature.tv

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.Server
import com.mediahub.android.BuildConfig
import com.mediahub.android.MediaHubApplication
import com.mediahub.android.app.AppState
import com.mediahub.android.app.AppViewModel
import com.mediahub.android.app.ConfiguredDependencies
import com.mediahub.android.app.MediaHubViewModelFactory
import com.mediahub.android.core.designsystem.MediaHubCircularProgress
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.designsystem.MediaHubTheme
import com.mediahub.android.feature.auth.AuthViewModel
import com.mediahub.android.feature.library.LibraryDetailViewModel
import com.mediahub.android.feature.player.PlayerActivity
import com.mediahub.android.playback.EmbyItemTarget
import com.mediahub.android.playback.PlaybackRequest

/**
 * 电视/投影仪 10-foot 模式根入口：
 * 复用现有 AppContainer、ServerUrlStore、AppViewModel、AuthViewModel、LibraryDetailViewModel 与 PlayerActivity，
 * 仅提供纯观看链路（登录 -> 首页海报墙 -> 详情选集 -> 播放 + 极简设置）。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun MediaHubTvApp() {
    val context = LocalContext.current
    val inputModeManager = LocalInputModeManager.current
    val application = context.applicationContext as MediaHubApplication
    val container = application.container
    var configuredServerUrl by rememberSaveable {
        mutableStateOf(container.serverUrlStore.load(BuildConfig.API_BASE_URL))
    }
    var editingServer by rememberSaveable { mutableStateOf(configuredServerUrl.isBlank()) }

    LaunchedEffect(inputModeManager) {
        inputModeManager.requestInputMode(InputMode.Keyboard)
    }

    MediaHubTheme {
        if (editingServer || configuredServerUrl.isBlank()) {
            TvServerConfigScreen(
                initialUrl = configuredServerUrl.ifBlank { BuildConfig.API_BASE_URL },
                canCancel = configuredServerUrl.isNotBlank(),
                onSaved = { url ->
                    container.serverUrlStore.save(url)
                    configuredServerUrl = url
                    editingServer = false
                },
                onCancel = { editingServer = false },
            )
            return@MediaHubTheme
        }

        val dependencies = remember(configuredServerUrl) {
            container.configureServer(configuredServerUrl)
        }
        val factory = remember(dependencies) {
            MediaHubViewModelFactory(
                repository = dependencies.repository,
                evictItemCaches = dependencies.posterLoader::evict,
            )
        }
        val serverViewModelStoreOwner = rememberTvServerViewModelStoreOwner(dependencies.generation)

        key(dependencies.generation) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides serverViewModelStoreOwner) {
                val appViewModel: AppViewModel = viewModel(factory = factory)
                val appState by appViewModel.state.collectAsState()

                when (val state = appState) {
                    AppState.Loading -> TvLoadingScreen("正在连接服务器…")

                    AppState.Unauthenticated -> {
                        val authViewModel: AuthViewModel = viewModel(factory = factory)
                        TvAuthScreen(
                            viewModel = authViewModel,
                            serverUrl = configuredServerUrl,
                            onAuthenticated = appViewModel::onAuthenticated,
                            onEditServer = { editingServer = true },
                        )
                    }

                    AppState.Authenticated -> {
                        TvAuthenticatedShell(
                            serverUrl = configuredServerUrl,
                            dependencies = dependencies,
                            factory = factory,
                            onEditServer = { editingServer = true },
                            onLogout = appViewModel::logout,
                        )
                    }

                    is AppState.Error -> {
                        TvErrorScreen(
                            message = state.message,
                            onRetry = appViewModel::restoreSession,
                            onEditServer = { editingServer = true },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvAuthenticatedShell(
    serverUrl: String,
    dependencies: ConfiguredDependencies,
    factory: MediaHubViewModelFactory,
    onEditServer: () -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val homeViewModel: TvHomeViewModel = viewModel(factory = factory)
    val detailViewModel: LibraryDetailViewModel = viewModel(factory = factory)
    val homeState by homeViewModel.uiState.collectAsState()
    val detailState by detailViewModel.uiState.collectAsState()

    var navState by remember { mutableStateOf(TvNavigationState()) }
    var focusRestoreSignal by remember { mutableIntStateOf(0) }

    LaunchedEffect(homeViewModel) {
        homeViewModel.load()
    }

    BackHandler(enabled = true) {
        val (nextState, effect) = TvNavigationReducer.handleBack(navState)
        val returningToHome = navState.destination !is TvDestination.Home && nextState.destination is TvDestination.Home
        navState = nextState
        if (returningToHome) {
            focusRestoreSignal += 1
        }
        if (effect == TvBackEffect.ExitApp) {
            activity?.finish()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val destination = navState.destination) {
            TvDestination.Home -> {
                TvHomeScreen(
                    state = homeState,
                    posterLoader = dependencies.posterLoader,
                    restoreFocusAnchor = navState.lastHomeFocus,
                    focusRestoreSignal = focusRestoreSignal,
                    onCardFocused = { anchor ->
                        navState = TvNavigationReducer.recordHomeFocus(navState, anchor)
                    },
                    onSelectItem = { rowId, item ->
                        detailViewModel.load(item.id)
                        navState = TvNavigationReducer.openDetail(
                            state = navState,
                            rowId = rowId,
                            itemId = item.id,
                            title = item.name,
                        )
                    },
                    onLoadMore = homeViewModel::loadMore,
                    onRetry = { homeViewModel.load(force = true) },
                    onSelectSettings = {
                        navState = TvNavigationReducer.openSettings(navState)
                    },
                )
            }

            is TvDestination.Detail -> {
                TvDetailScreen(
                    fallbackTitle = destination.fallbackTitle,
                    state = detailState,
                    posterLoader = dependencies.posterLoader,
                    onPlayItem = { item, fallback ->
                        context.startActivity(
                            PlayerActivity.intent(
                                context = context,
                                request = PlaybackRequest(
                                    target = EmbyItemTarget(item.id),
                                    title = item.name,
                                    serverIdentity = dependencies.serverIdentity,
                                    fallback = fallback,
                                ),
                            ),
                        )
                    },
                    onRetry = { detailViewModel.load(destination.itemId) },
                    onBack = {
                        val (nextState, _) = TvNavigationReducer.handleBack(navState)
                        navState = nextState
                        focusRestoreSignal += 1
                    },
                )
            }

            TvDestination.Settings -> {
                TvSettingsScreen(
                    serverUrl = serverUrl,
                    onEditServer = onEditServer,
                    onLogout = onLogout,
                    onSelectHome = {
                        navState = TvNavigationReducer.openHome(navState)
                        focusRestoreSignal += 1
                    },
                )
            }
        }

        if (navState.exitConfirmVisible) {
            TvConfirmDialog(
                title = "退出 Media Hub",
                message = "确定要退出 Media Hub 电视模式吗？",
                confirmLabel = "退出应用",
                cancelLabel = "继续观看",
                confirmDestructive = false,
                onConfirm = {
                    val (nextState, effect) = TvNavigationReducer.confirmExit(navState)
                    navState = nextState
                    if (effect == TvBackEffect.ExitApp) {
                        activity?.finish()
                    }
                },
                onDismiss = {
                    navState = TvNavigationReducer.dismissExitConfirm(navState)
                    focusRestoreSignal += 1
                },
            )
        }
    }
}

@Composable
private fun TvLoadingScreen(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Canvas),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            MediaHubCircularProgress()
            MediaHubText(
                text = message,
                color = TvColors.TextSecondary,
                fontSize = TvTypography.Body,
            )
        }
    }
}

@Composable
private fun TvErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onEditServer: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Canvas)
            .padding(horizontal = TvSpacing.SafeHorizontal),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            MediaHubText(
                text = "无法连接到服务器",
                color = TvColors.TextPrimary,
                fontSize = TvTypography.PageTitle,
                fontWeight = FontWeight.Bold,
            )
            MediaHubText(
                text = message,
                color = TvColors.TextSecondary,
                fontSize = TvTypography.Body,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvFocusableButton(
                    label = "重试连接",
                    icon = Lucide.RotateCw,
                    variant = TvButtonVariant.Primary,
                    onClick = onRetry,
                )
                TvFocusableButton(
                    label = "修改服务器地址",
                    icon = Lucide.Server,
                    variant = TvButtonVariant.Secondary,
                    onClick = onEditServer,
                )
            }
        }
    }
}

@Composable
private fun rememberTvServerViewModelStoreOwner(generation: Long): ViewModelStoreOwner {
    val owner = remember(generation) {
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }
    return owner
}
