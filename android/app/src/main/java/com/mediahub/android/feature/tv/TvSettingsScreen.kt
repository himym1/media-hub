package com.mediahub.android.feature.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Server
import com.mediahub.android.core.designsystem.MediaHubText

/**
 * 电视端极简设置页：仅保留「服务器地址」与「退出登录」，不暴露管理/运维入口。
 */
@Composable
internal fun TvSettingsScreen(
    serverUrl: String,
    onEditServer: () -> Unit,
    onLogout: () -> Unit,
    onSelectHome: () -> Unit,
) {
    var logoutConfirmVisible by remember { mutableStateOf(false) }
    val editServerFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { editServerFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Canvas),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TvTopBar(
                activeDestination = TvDestination.Settings,
                onSelectHome = onSelectHome,
                onSelectSettings = {},
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TvSpacing.SafeHorizontal, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                MediaHubText(
                    text = "设置",
                    color = TvColors.TextPrimary,
                    fontSize = TvTypography.SectionTitle,
                    fontWeight = FontWeight.Bold,
                )

                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .clip(TvShapes.Dialog)
                        .background(TvColors.Surface)
                        .border(1.dp, TvColors.BorderSubtle, TvShapes.Dialog)
                        .padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MediaHubText(
                                text = "服务器地址",
                                color = TvColors.TextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            MediaHubText(
                                text = serverUrl,
                                color = TvColors.TextSecondary,
                                fontSize = TvTypography.Body,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TvFocusableButton(
                            label = "修改地址",
                            icon = Lucide.Server,
                            variant = TvButtonVariant.Primary,
                            onClick = onEditServer,
                            modifier = Modifier.focusRequester(editServerFocusRequester),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth()
                        .clip(TvShapes.Dialog)
                        .background(TvColors.Surface)
                        .border(1.dp, TvColors.BorderSubtle, TvShapes.Dialog)
                        .padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MediaHubText(
                                text = "账号会话",
                                color = TvColors.TextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            MediaHubText(
                                text = "退出当前登录状态并返回密码登录页",
                                color = TvColors.TextSecondary,
                                fontSize = TvTypography.Body,
                            )
                        }
                        TvFocusableButton(
                            label = "退出登录",
                            icon = Lucide.LogOut,
                            variant = TvButtonVariant.Destructive,
                            onClick = { logoutConfirmVisible = true },
                        )
                    }
                }
            }
        }

        if (logoutConfirmVisible) {
            TvConfirmDialog(
                title = "退出登录",
                message = "确认退出当前账号吗？退出后需重新输入密码登录。",
                confirmLabel = "确认退出",
                cancelLabel = "取消",
                confirmDestructive = true,
                onConfirm = {
                    logoutConfirmVisible = false
                    onLogout()
                },
                onDismiss = { logoutConfirmVisible = false },
            )
        }
    }
}
