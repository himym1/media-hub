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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Server
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.feature.auth.AuthEvent
import com.mediahub.android.feature.auth.AuthViewModel

/**
 * 电视端 10-foot 密码登录页：
 * 复用现有 AuthViewModel，支持遥控器在密码框、登录、显示密码、修改服务器地址间完整切换。
 */
@Composable
internal fun TvAuthScreen(
    viewModel: AuthViewModel,
    serverUrl: String,
    onAuthenticated: () -> Unit,
    onEditServer: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var passwordVisible by remember { mutableStateOf(false) }
    val passwordFocusRequester = remember { FocusRequester() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event == AuthEvent.Authenticated) onAuthenticated()
        }
    }

    LaunchedEffect(Unit) {
        runCatching { passwordFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Canvas)
            .padding(horizontal = TvSpacing.SafeHorizontal, vertical = TvSpacing.SafeVertical),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 520.dp, max = 660.dp)
                .clip(TvShapes.Dialog)
                .background(TvColors.Surface)
                .border(1.dp, TvColors.BorderMuted, TvShapes.Dialog)
                .padding(36.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TvColors.SurfaceElevated)
                        .border(1.dp, TvColors.Accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaHubIcon(
                        imageVector = Lucide.Film,
                        contentDescription = null,
                        tint = TvColors.Accent,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MediaHubText(
                        text = "Media Hub",
                        color = TvColors.TextPrimary,
                        fontSize = TvTypography.PageTitle,
                        fontWeight = FontWeight.Bold,
                    )
                    MediaHubText(
                        text = "当前服务器：$serverUrl",
                        color = TvColors.TextMuted,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            TvTextInputField(
                label = "登录密码",
                value = state.password,
                onValueChange = viewModel::onPasswordChanged,
                placeholder = "按确认键输入密码",
                enabled = !state.submitting,
                password = true,
                passwordVisible = passwordVisible,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                onSubmit = viewModel::login,
                modifier = Modifier.focusRequester(passwordFocusRequester),
            )

            state.errorMessage?.let { error ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TvShapes.Button)
                        .background(TvColors.DangerContainer)
                        .border(1.dp, TvColors.Danger.copy(alpha = 0.5f), TvShapes.Button)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    MediaHubText(
                        text = error,
                        color = TvColors.Danger,
                        fontSize = TvTypography.Body,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TvFocusableButton(
                    label = if (state.submitting) "登录中…" else "登录",
                    icon = Lucide.LogIn,
                    variant = TvButtonVariant.Primary,
                    enabled = !state.submitting,
                    onClick = viewModel::login,
                    modifier = Modifier.weight(1f),
                )
                TvFocusableButton(
                    label = if (passwordVisible) "隐藏密码" else "显示密码",
                    icon = if (passwordVisible) Lucide.EyeOff else Lucide.Eye,
                    variant = TvButtonVariant.Secondary,
                    enabled = !state.submitting,
                    onClick = { passwordVisible = !passwordVisible },
                )
            }

            TvFocusableButton(
                label = "修改服务器地址",
                icon = Lucide.Server,
                variant = TvButtonVariant.Secondary,
                enabled = !state.submitting,
                onClick = onEditServer,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
