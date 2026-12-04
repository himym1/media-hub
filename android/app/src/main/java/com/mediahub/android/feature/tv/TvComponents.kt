package com.mediahub.android.feature.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.LibraryBig
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.designsystem.MediaHubText
import com.mediahub.android.core.image.PosterLoader
import com.mediahub.android.core.network.EmbyItem
import com.mediahub.android.feature.library.EmbyPoster

internal enum class TvButtonVariant {
    Primary,
    Secondary,
    Destructive,
}

/**
 * 10-foot 遥控器可聚焦按钮：获焦时放大并显示 #6EE7B7 薄荷绿高亮描边。
 */
@Composable
internal fun TvFocusableButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    variant: TvButtonVariant = TvButtonVariant.Secondary,
    enabled: Boolean = true,
    focusScale: Float = TvSpacing.FocusScale,
    onFocused: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled) focusScale else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tv-button-scale",
    )
    val containerColor = when (variant) {
        TvButtonVariant.Primary -> when {
            !enabled -> TvColors.SurfaceElevated.copy(alpha = 0.5f)
            focused -> TvColors.PrimaryAction
            else -> TvColors.PrimaryAction.copy(alpha = 0.88f)
        }
        TvButtonVariant.Secondary -> when {
            !enabled -> TvColors.Surface.copy(alpha = 0.5f)
            focused -> TvColors.SurfaceFocused
            else -> TvColors.SurfaceElevated
        }
        TvButtonVariant.Destructive -> when {
            !enabled -> TvColors.Surface.copy(alpha = 0.5f)
            focused -> TvColors.Danger
            else -> TvColors.DangerContainer
        }
    }
    val contentColor = when (variant) {
        TvButtonVariant.Primary -> if (enabled) TvColors.OnPrimaryAction else TvColors.TextMuted
        TvButtonVariant.Secondary -> if (enabled) TvColors.TextPrimary else TvColors.TextMuted
        TvButtonVariant.Destructive -> if (focused && enabled) TvColors.OnPrimaryAction else TvColors.Danger
    }
    val borderColor = when {
        focused && enabled -> TvColors.FocusBorder
        variant == TvButtonVariant.Destructive -> TvColors.Danger.copy(alpha = 0.45f)
        else -> TvColors.BorderSubtle
    }

    Box(
        modifier = modifier
            .zIndex(if (focused) 1f else 0f)
            .scale(scale)
            .heightIn(min = 54.dp)
            .clip(TvShapes.Button)
            .background(containerColor)
            .border(
                width = if (focused) TvSpacing.FocusBorderWidth else 1.dp,
                color = borderColor,
                shape = TvShapes.Button,
            )
            .semantics { contentDescription = label }
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) onFocused?.invoke()
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                MediaHubIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            MediaHubText(
                text = label,
                color = contentColor,
                fontSize = TvTypography.Button,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 顶部导航标签（首页 / 设置）。
 */
@Composable
internal fun TvNavTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) TvSpacing.FocusScale else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tv-tab-scale",
    )
    val bgColor = when {
        focused -> TvColors.SurfaceFocused
        selected -> TvColors.FocusGlow
        else -> TvColors.Surface
    }
    val textColor = when {
        focused -> TvColors.TextPrimary
        selected -> TvColors.FocusBorder
        else -> TvColors.TextSecondary
    }
    Box(
        modifier = modifier
            .zIndex(if (focused) 1f else 0f)
            .scale(scale)
            .heightIn(min = 50.dp)
            .clip(TvShapes.Pill)
            .background(bgColor)
            .border(
                width = if (focused) TvSpacing.FocusBorderWidth else 1.dp,
                color = if (focused) TvColors.FocusBorder else if (selected) TvColors.FocusBorder.copy(alpha = 0.55f) else TvColors.BorderSubtle,
                shape = TvShapes.Pill,
            )
            .semantics { contentDescription = label }
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaHubIcon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(20.dp),
            )
            MediaHubText(
                text = label,
                color = textColor,
                fontSize = TvTypography.Button,
                fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

/**
 * 电视端顶部简洁导航栏（仅「首页」与「设置」）。
 */
@Composable
internal fun TvTopBar(
    activeDestination: TvDestination,
    onSelectHome: () -> Unit,
    onSelectSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = TvSpacing.SafeHorizontal,
                end = TvSpacing.SafeHorizontal,
                top = TvSpacing.SafeVertical,
                bottom = 16.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TvColors.SurfaceFocused)
                    .border(1.dp, TvColors.Accent.copy(alpha = 0.40f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                MediaHubIcon(
                    imageVector = Lucide.Film,
                    contentDescription = null,
                    tint = TvColors.FocusBorder,
                    modifier = Modifier.size(22.dp),
                )
            }
            MediaHubText(
                text = "Media Hub",
                color = TvColors.TextPrimary,
                fontSize = TvTypography.PageTitle,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TvNavTab(
                label = "首页",
                icon = Lucide.LibraryBig,
                selected = activeDestination is TvDestination.Home,
                onClick = onSelectHome,
            )
            TvNavTab(
                label = "设置",
                icon = Lucide.Settings,
                selected = activeDestination is TvDestination.Settings,
                onClick = onSelectSettings,
            )
        }
    }
}

/**
 * 10-foot 海报卡片：2:3 纵向海报，获焦时平滑放大 1.08x 并出现 #6EE7B7 薄荷绿描边。
 */
@Composable
internal fun TvPosterCard(
    item: EmbyItem,
    posterLoader: PosterLoader,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) TvSpacing.FocusScale else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "tv-poster-scale",
    )

    Column(
        modifier = modifier
            .width(TvSpacing.CardWidth)
            .zIndex(if (focused) 2f else 0f)
            .scale(scale)
            .semantics { contentDescription = item.name }
            .onFocusChanged { state ->
                focused = state.isFocused
                if (state.isFocused) onFocused()
            }
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(TvShapes.Card)
                .background(TvColors.Surface)
                .border(
                    width = if (focused) TvSpacing.FocusBorderWidth else 1.dp,
                    color = if (focused) TvColors.FocusBorder else TvColors.BorderSubtle,
                    shape = TvShapes.Card,
                ),
        ) {
            EmbyPoster(
                itemId = item.id,
                loader = posterLoader,
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
            )
            if (focused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TvColors.FocusGlow.copy(alpha = 0.06f)),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            MediaHubText(
                text = item.name,
                color = if (focused) TvColors.FocusBorder else TvColors.TextSecondary,
                fontSize = TvTypography.CardTitle,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = buildList {
                item.year?.let { add(it.toString()) }
                if (item.type == "Series") add("剧集")
                else if (item.type == "Movie") add("电影")
            }.joinToString(" · ")
            if (subtitle.isNotEmpty()) {
                MediaHubText(
                    text = subtitle,
                    color = TvColors.TextMuted,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 10-foot 遥控器友好输入框（两段式聚焦/编辑）：
 * - 浏览态：作为标准可聚焦控件参与 D-pad 上下移动，不会自动弹出系统输入法阻断方向键；
 * - 编辑态：按确认键进入输入并拉起键盘，按返回键退出编辑回到浏览态，按键盘 Done/Enter 直接提交。
 */
@Composable
internal fun TvTextInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    password: Boolean = false,
    passwordVisible: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onSubmit: () -> Unit = {},
) {
    var wrapperFocused by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var editorEverFocused by remember { mutableStateOf(false) }
    var hadEdited by remember { mutableStateOf(false) }
    val wrapperFocusRequester = remember { FocusRequester() }
    val editorFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val active = wrapperFocused || editing

    BackHandler(enabled = editing) {
        editing = false
        keyboardController?.hide()
    }

    LaunchedEffect(editing) {
        if (editing) {
            hadEdited = true
            editorEverFocused = false
            withFrameNanos { }
            runCatching { editorFocusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            keyboardController?.hide()
            if (hadEdited) {
                withFrameNanos { }
                runCatching { wrapperFocusRequester.requestFocus() }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MediaHubText(
            text = label,
            color = if (active) TvColors.FocusBorder else TvColors.TextSecondary,
            fontSize = TvTypography.Body,
            fontWeight = FontWeight.Medium,
        )
        if (editing) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    color = TvColors.TextPrimary,
                    fontSize = TvTypography.Body,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(TvColors.FocusBorder),
                visualTransformation = if (password && !passwordVisible) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = imeAction,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        editing = false
                        keyboardController?.hide()
                        onSubmit()
                    },
                    onGo = {
                        editing = false
                        keyboardController?.hide()
                        onSubmit()
                    },
                ),
                modifier = modifier
                    .fillMaxWidth()
                    .focusRequester(editorFocusRequester)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            editorEverFocused = true
                        } else if (editorEverFocused && editing) {
                            editing = false
                            keyboardController?.hide()
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        if (!enabled) return@onPreviewKeyEvent false
                        when {
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown -> {
                                editing = false
                                keyboardController?.hide()
                                focusManager.moveFocus(FocusDirection.Down)
                                true
                            }
                            event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> {
                                editing = false
                                keyboardController?.hide()
                                focusManager.moveFocus(FocusDirection.Up)
                                true
                            }
                            event.type == KeyEventType.KeyUp &&
                                (event.key == Key.Enter || event.key == Key.NumPadEnter) -> {
                                editing = false
                                keyboardController?.hide()
                                onSubmit()
                                true
                            }
                            else -> false
                        }
                    }
                    .semantics { contentDescription = label },
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(TvShapes.Input)
                            .background(TvColors.SurfaceFocused)
                            .border(
                                width = TvSpacing.FocusBorderWidth,
                                color = TvColors.FocusBorder,
                                shape = TvShapes.Input,
                            )
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty()) {
                            MediaHubText(
                                text = placeholder,
                                color = TvColors.TextMuted,
                                fontSize = TvTypography.Body,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        } else {
            val displayText = when {
                value.isEmpty() -> placeholder
                password && !passwordVisible -> "•".repeat(value.length)
                else -> value
            }
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .focusRequester(wrapperFocusRequester)
                    .clip(TvShapes.Input)
                    .background(if (wrapperFocused) TvColors.SurfaceFocused else TvColors.InputBackground)
                    .border(
                        width = if (wrapperFocused) TvSpacing.FocusBorderWidth else 1.dp,
                        color = if (wrapperFocused) TvColors.FocusBorder else TvColors.BorderMuted,
                        shape = TvShapes.Input,
                    )
                    .semantics { contentDescription = label }
                    .onFocusChanged { wrapperFocused = it.isFocused }
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { editing = true },
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                MediaHubText(
                    text = displayText,
                    color = if (value.isEmpty()) TvColors.TextMuted else TvColors.TextPrimary,
                    fontSize = TvTypography.Body,
                    fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 10-foot 居中确认弹窗（用于退出应用或退出登录确认）。
 */
@Composable
internal fun TvConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String = "取消",
    confirmDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cancelFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { cancelFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 440.dp, max = 580.dp)
                .clip(TvShapes.Dialog)
                .background(TvColors.Surface)
                .border(1.5.dp, TvColors.BorderMuted, TvShapes.Dialog)
                .padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MediaHubText(
                text = title,
                color = TvColors.TextPrimary,
                fontSize = TvTypography.SectionTitle,
                fontWeight = FontWeight.Bold,
            )
            MediaHubText(
                text = message,
                color = TvColors.TextSecondary,
                fontSize = TvTypography.Body,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
            ) {
                TvFocusableButton(
                    label = cancelLabel,
                    onClick = onDismiss,
                    variant = TvButtonVariant.Secondary,
                    modifier = Modifier.focusRequester(cancelFocusRequester),
                )
                TvFocusableButton(
                    label = confirmLabel,
                    onClick = onConfirm,
                    variant = if (confirmDestructive) TvButtonVariant.Destructive else TvButtonVariant.Primary,
                )
            }
        }
    }
}
