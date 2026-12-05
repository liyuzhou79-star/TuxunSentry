@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunsentry.android.ui

// 排版照 InstallerX Revived 三张截图：淡紫底、大标题、分组分组卡、
// 悬浮胶囊导航栏。只学排版和风格，文案和内容全是 USB哨兵自己的。

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunsentry.android.BuildConfig
import com.tuxunsentry.android.R
import com.tuxunsentry.android.logic.SentrySettings
import com.tuxunsentry.android.logic.Strings
import com.tuxunsentry.android.model.Detection
import com.tuxunsentry.android.model.RecordResult
import com.tuxunsentry.android.model.UsbEventRecord
import com.tuxunsentry.android.model.UsbMode
import com.tuxunsentry.android.model.Verdict
import com.tuxunsentry.android.service.SentryState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTime(millis: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

private fun formatFullTime(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(millis))

// ---------------------------------------------------------------- 共用件
// 全页统一：页边距 20dp；大标题 headlineLargeEmphasized 左对齐；
// 分组小标题 titleSmall 紫灰色；分组卡按组内位置给圆角（首／中／末／单），
// 组内卡与卡之间 4dp 小缝，组间靠分组小标题隔开。

/** 分组卡在组里的位置：单卡成组／首卡／中卡／末卡。 */
enum class GroupPosition {
    Single,
    First,
    Middle,
    Last,
}

/** 组内第 index 张（共 size 张）的圆角形状。 */
fun groupShape(position: GroupPosition): Shape = when (position) {
    GroupPosition.Single -> GroupCardShapes.single
    GroupPosition.First -> GroupCardShapes.first
    GroupPosition.Middle -> GroupCardShapes.middle
    GroupPosition.Last -> GroupCardShapes.last
}

fun positionFor(index: Int, size: Int): GroupPosition = when {
    size <= 1 -> GroupPosition.Single
    index == 0 -> GroupPosition.First
    index == size - 1 -> GroupPosition.Last
    else -> GroupPosition.Middle
}

@Composable
fun PageTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineLargeEmphasized,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

/** 一行分组卡：左图标＋标题＋副标题，右边是开关或右箭头或自定义尾部。
 * 点按走震动表（默认轻点，开关行传 Toggle）。 */
@Composable
fun RowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.large,
    hapticKind: HapticKind = HapticKind.Tap,
) {
    val haptics = rememberHaptics()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        onClick = {
                            haptics(hapticKind)
                            onClick()
                        },
                    )
                } else {
                    Modifier
                },
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = shape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun SwitchRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    shape: Shape = MaterialTheme.shapes.large,
) {
    val haptics = rememberHaptics()
    RowCard(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = { onChange(!checked) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = {
                    haptics(HapticKind.Toggle)
                    onChange(it)
                },
                // 开关拇指带图标：开是白勾、关是深叉（照截图的样子）。
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        },
        shape = shape,
        hapticKind = HapticKind.Toggle,
    )
}

@Composable
fun NavRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    shape: Shape = MaterialTheme.shapes.large,
) {
    RowCard(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        shape = shape,
    )
}

/** 装置资讯里的一行分组卡：标题＋值（值可换两行）。 */
@Composable
fun InfoRowCard(title: String, value: String, shape: Shape = MaterialTheme.shapes.large) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = shape,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = color)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = color,
            // 超长值（外置存储根路径）靠右换行，不挤压左侧标签。
            modifier = Modifier.weight(1f, fill = false),
            textAlign = TextAlign.End,
        )
    }
}

// ---------------------------------------------------------------- 确认卡
// 结构不变（图标＋设备名、当前模式大字、可疑原因红条、详情行、
// 拒绝红描边／允许实心），只换圆角 28dp、紫色调、强调字阶。

@Composable
fun ConfirmCard(
    detection: Detection,
    isOtg: Boolean,
    otgKindLabel: String,
    busy: Boolean,
    onAllow: () -> Unit,
    onDeny: () -> Unit,
) {
    val suspicious = detection.verdict == Verdict.SUSPICIOUS
    val warning = detection.verdict == Verdict.WARNING
    val haptics = rememberHaptics()
    val containerColor = when {
        suspicious -> MaterialTheme.colorScheme.errorContainer
        warning -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val onContainer = when {
        suspicious -> MaterialTheme.colorScheme.onErrorContainer
        warning -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        suspicious -> Icons.Outlined.WarningAmber
                        warning -> Icons.Outlined.WarningAmber
                        else -> Icons.Outlined.Usb
                    },
                    contentDescription = null,
                    tint = if (suspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.size(12.dp))
                Column {
                    Text(
                        text = when {
                            suspicious -> Strings.confirmTitleSuspicious
                            isOtg -> otgKindLabel
                            else -> Strings.confirmTitle
                        },
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = onContainer,
                    )
                    Text(
                        text = detection.deviceName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainer,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isOtg) otgKindLabel else Strings.modeName(detection.mode),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = onContainer,
            )
            if (detection.reasons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                for (reason in detection.reasons) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (suspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = Strings.reasonText(reason),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onContainer,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            if (detection.detailLines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                for ((k, v) in detection.detailLines) {
                    DetailRow(label = k, value = v, color = onContainer)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (busy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LoadingIndicator(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = Strings.switchingBack,
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainer,
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics(HapticKind.Reject)
                            onDeny()
                        },
                        modifier = Modifier.weight(1f),
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(Strings.denyButton)
                    }
                    Button(
                        onClick = {
                            haptics(HapticKind.Confirm)
                            onAllow()
                        },
                        modifier = Modifier.weight(1f),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (isOtg) Strings.allowOtgButton else Strings.allowButton)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 首启权限页
// 大标题＋副文案＋每项一分组卡（标题＋状态字＋副文案＋未开时去开启按钮）
// ＋「全部去开启」＋进入按钮。

data class OnboardingItem(
    val title: String,
    val desc: String,
    val isOn: Boolean,
    val onOpen: () -> Unit,
)

@Composable
fun OnboardingScreen(
    items: List<OnboardingItem>,
    onEnter: () -> Unit,
    onOpenAll: (() -> Unit)? = null,
) {
    val remaining = items.count { !it.isOn }
    val haptics = rememberHaptics()
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Icon(
                imageVector = Icons.Outlined.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp).padding(top = 24.dp),
            )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
        item {
            Text(
                text = Strings.onboardingTitle,
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        item {
            Text(
                text = Strings.onboardingBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        // 权限项连成一组：组内 4dp 小缝，按组内位置给圆角。
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((index, item) in items.withIndex()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                shape = groupShape(positionFor(index, items.size)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (item.isOn) Strings.permOn else Strings.permOff,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (item.isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!item.isOn) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                haptics(HapticKind.Tap)
                                item.onOpen()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(Strings.tapToOpenSettings)
                        }
                    }
                }
            }
            }
            }
        }
        item {
            if (remaining > 0) {
                Text(
                    text = Strings.onboardingRemaining.format(remaining),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (remaining > 0 && onOpenAll != null) {
            item {
                ButtonGroup(
                    overflowIndicator = {},
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    clickableItem(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onOpenAll()
                        },
                        label = Strings.onboardingOpenAll,
                        weight = 1f,
                    )
                    clickableItem(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onEnter()
                        },
                        label = Strings.onboardingEnter,
                        weight = 1f,
                    )
                }
            }
        } else {
            item {
                Button(
                    onClick = {
                        haptics(HapticKind.Tap)
                        onEnter()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(Strings.onboardingEnter)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(104.dp)) }
    }
}

// ---------------------------------------------------------------- 主页
// 照截图重画：大标题「主页」＋紫色渐变大状态卡＋两个并排数字卡
// （今天插了几次／今天拒绝几次）＋「装置资讯」分组分组卡＋外置存储卡。

@Composable
fun HomeScreen(
    detection: Detection,
    powerText: String,
    isCharging: Boolean,
    todayPlugged: Int,
    todayDenied: Int,
    pending: SentryState.PendingConfirm?,
    storageScan: SentryState.StorageScanState?,
    deviceModel: String,
    systemText: String,
    authorizerText: String,
    settings: SentrySettings,
    crashNotice: Boolean = false,
    onCrashNoticeDismiss: () -> Unit = {},
    onGoRecords: () -> Unit,
    onGoConfirm: () -> Unit,
) {
    val dark = resolveDark(settings, androidx.compose.foundation.isSystemInDarkTheme())
    val haptics = rememberHaptics()
    // 可疑／警告一出现就两下重震提醒（只在状态变过来时震一次）。
    LaunchedEffect(detection.verdict) {
        if (detection.verdict == Verdict.SUSPICIOUS || detection.verdict == Verdict.WARNING) {
            haptics(HapticKind.Error)
        }
    }
    val statusSub = when {
        detection.mode == UsbMode.DISCONNECTED -> Strings.statusNotConnectedBody
        else -> Strings.modeName(detection.mode)
    }
    // 状态卡渐变：安全／未连接走紫色调色盘；可疑／警告画实色容器，
    // 不拿同色起止假装渐变。
    val useGradient = detection.verdict != Verdict.SUSPICIOUS &&
        detection.verdict != Verdict.WARNING
    val (gradFrom, gradTo) = when (detection.verdict) {
        Verdict.SUSPICIOUS -> MaterialTheme.colorScheme.errorContainer to
            MaterialTheme.colorScheme.errorContainer
        Verdict.WARNING -> MaterialTheme.colorScheme.tertiaryContainer to
            MaterialTheme.colorScheme.tertiaryContainer
        else -> statusGradient(settings, dark)
    }
    val statusOnColor = when (detection.verdict) {
        Verdict.SUSPICIOUS -> MaterialTheme.colorScheme.onErrorContainer
        Verdict.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { PageTitle(Strings.homeTitle) }
        if (crashNotice) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = Strings.crashNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                haptics(HapticKind.Tap)
                                onCrashNoticeDismiss()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(Strings.crashNoticeDismiss)
                        }
                    }
                }
            }
        }
        // 紫色大状态卡
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useGradient) {
                            Modifier.background(
                                Brush.linearGradient(listOf(gradFrom, gradTo)),
                                MaterialTheme.shapes.extraLarge,
                            )
                        } else {
                            Modifier.background(
                                gradFrom,
                                MaterialTheme.shapes.extraLarge,
                            )
                        },
                    )
                    .padding(20.dp)
                    .animateItem(),
            ) {
                Column {
                    // 状态一切换就淡入＋缩放过渡，不许瞬间换；标题在过渡里
                    // 按新状态算，旧内容出去、新内容进来各用各的字。
                    val motionScheme = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = detection.verdict,
                        transitionSpec = {
                            (fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                                scaleIn(
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                    initialScale = 0.9f,
                                )) togetherWith
                                (fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                                    scaleOut(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        targetScale = 0.9f,
                                    ))
                        },
                        label = "statusChange",
                    ) { verdict ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when (verdict) {
                                Verdict.SAFE -> if (detection.mode == UsbMode.DISCONNECTED) Icons.Outlined.Usb else Icons.Outlined.CheckCircle
                                Verdict.SUSPICIOUS, Verdict.WARNING -> Icons.Outlined.WarningAmber
                                Verdict.NEEDS_CONFIRM -> Icons.Outlined.Security
                            },
                            contentDescription = null,
                            tint = statusOnColor,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(modifier = Modifier.size(16.dp))
                        Column {
                            Text(
                                text = when {
                                    detection.mode == UsbMode.DISCONNECTED -> Strings.statusNotConnected
                                    verdict == Verdict.SUSPICIOUS -> Strings.statusSuspicious
                                    verdict == Verdict.WARNING -> Strings.statusWarning
                                    detection.mode.isDataMode -> Strings.statusData
                                    else -> Strings.statusCharging
                                },
                                style = MaterialTheme.typography.titleLargeEmphasized,
                                color = statusOnColor,
                            )
                            Text(
                                text = statusSub,
                                style = MaterialTheme.typography.bodyMedium,
                                color = statusOnColor,
                            )
                        }
                    }
                    }
                    if (detection.mode != UsbMode.DISCONNECTED) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${Strings.powerLabel}：$powerText",
                            style = MaterialTheme.typography.bodyLarge,
                            color = statusOnColor,
                        )
                        if (!isCharging && detection.mode == UsbMode.CHARGING_ONLY) {
                            Text(
                                text = Strings.statusCharging,
                                style = MaterialTheme.typography.bodyMedium,
                                color = statusOnColor,
                            )
                        }
                    }
                    if (pending != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                haptics(HapticKind.Tap)
                                onGoConfirm()
                            },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(Strings.goConfirm)
                        }
                    }
                }
            }
        }
        // 两个并排数字卡
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                StatCard(
                    number = todayPlugged,
                    label = Strings.statPlugged,
                    modifier = Modifier.weight(1f),
                    onClick = null,
                )
                StatCard(
                    number = todayDenied,
                    label = Strings.statDenied,
                    modifier = Modifier.weight(1f),
                    onClick = onGoRecords,
                )
            }
        }
        // 装置资讯：一组连起来的分组卡，组内 4dp 小缝。
        item { SectionLabel(Strings.deviceInfoSection) }
        item {
            val infoRows = buildList {
                add(Strings.deviceLabel to deviceModel)
                add(Strings.systemLabel to systemText)
                add(Strings.authorizerLabel to authorizerText)
                add(Strings.currentModeLabel to Strings.modeName(detection.mode))
                if (detection.mode != UsbMode.DISCONNECTED) {
                    add(Strings.peerDeviceLabel to detection.deviceName.ifBlank { Strings.unknown })
                    if (detection.vendorName.isNotBlank()) {
                        add(Strings.vendorLabel to detection.vendorName)
                    }
                    addAll(detection.detailLines)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((index, row) in infoRows.withIndex()) {
                    InfoRowCard(
                        row.first,
                        row.second,
                        shape = groupShape(positionFor(index, infoRows.size)),
                    )
                }
            }
        }
        val scan = storageScan
        if (scan != null) {
            item { StorageCard(scan = scan) }
        }
        item { Spacer(modifier = Modifier.height(104.dp)) }
    }
}

@Composable
private fun StatCard(
    number: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    Card(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier.clickable(
                    onClick = {
                        haptics(HapticKind.Tap)
                        onClick()
                    },
                )
            } else {
                Modifier
            },
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$number",
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------- 外置存储卡
// 容量、文件系统、文件列表预览，分组卡样式。

@Composable
fun StorageCard(scan: SentryState.StorageScanState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = Strings.storageTitle,
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Text(
                text = Strings.storageOnlyExternal,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            when (scan) {
                SentryState.StorageScanState.Scanning -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(text = Strings.storageScanning, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is SentryState.StorageScanState.Unavailable -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = scan.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                is SentryState.StorageScanState.Done -> {
                    val r = scan.result
                    DetailRow(
                        Strings.storageCapacity,
                        "${com.tuxunsentry.android.logic.StorageScanner.formatSize(r.totalBytes - r.freeBytes)} / ${com.tuxunsentry.android.logic.StorageScanner.formatSize(r.totalBytes)}",
                        MaterialTheme.colorScheme.onSurface,
                    )
                    DetailRow(Strings.storageFileSystem, r.fileSystem, MaterialTheme.colorScheme.onSurface)
                    DetailRow(Strings.deviceLabel, r.rootPath, MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = Strings.storageFiles,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                    )
                    if (r.entries.isEmpty()) {
                        Text(text = Strings.logEmpty, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        for (entry in r.entries) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (entry.isDir) Icons.Outlined.Folder else Icons.Outlined.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!entry.isDir) {
                                    Text(
                                        text = com.tuxunsentry.android.logic.StorageScanner.formatSize(entry.sizeBytes),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                        if (r.truncated) {
                            Text(
                                text = Strings.storageTruncated.format(com.tuxunsentry.android.logic.StorageScanner.MAX_ENTRIES),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 记录页
// 大标题「记录」＋右上清空；每条一分组卡，可疑整卡红底；点开详情弹窗。

@Composable
fun RecordsScreen(
    records: List<UsbEventRecord>,
    onClear: () -> Unit,
) {
    var showClear by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<UsbEventRecord?>(null) }
    val haptics = rememberHaptics()
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PageTitle(Strings.records)
            TextButton(
                onClick = {
                    haptics(HapticKind.Tap)
                    showClear = true
                },
                shapes = ButtonDefaults.shapes(),
                enabled = records.isNotEmpty(),
            ) {
                Icon(imageVector = Icons.Outlined.Delete, contentDescription = null)
                Spacer(modifier = Modifier.size(4.dp))
                Text(Strings.clearLog)
            }
        }
        if (records.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = Strings.logEmpty,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Text(
                    text = Strings.logEmptyBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // 记录连成一组：组内 4dp 小缝，按组内位置给圆角。
                // 点按开详情（轻震动），长按也开详情（重震动）。
                itemsIndexed(records, key = { _, record -> record.id }) { index, record ->
                    val suspicious = record.suspicious
                    Card(
                        modifier = Modifier.fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    haptics(HapticKind.Tap)
                                    selected = record
                                },
                                onLongClick = {
                                    haptics(HapticKind.LongPress)
                                    selected = record
                                },
                            )
                            .animateItem(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (suspicious) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        ),
                        shape = groupShape(positionFor(index, records.size)),
                    ) {
                        // 前置状态图标：拒绝是方块禁行、可疑是警告三角、允许是勾、
                        // 插拔是 USB，颜色跟右边结果字走同一档。
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = when (record.result) {
                                    RecordResult.DENIED -> Icons.Outlined.Block
                                    RecordResult.SUSPICIOUS -> Icons.Outlined.WarningAmber
                                    RecordResult.ALLOWED -> Icons.Outlined.CheckCircle
                                    else -> Icons.Outlined.Usb
                                },
                                contentDescription = null,
                                tint = when (record.result) {
                                    RecordResult.DENIED, RecordResult.SUSPICIOUS ->
                                        MaterialTheme.colorScheme.error
                                    RecordResult.ALLOWED -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = record.deviceName,
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                )
                                Text(
                                    text = resultText(record.result),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when (record.result) {
                                        RecordResult.DENIED, RecordResult.SUSPICIOUS ->
                                            MaterialTheme.colorScheme.error
                                        RecordResult.ALLOWED -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            Text(
                                text = "${record.modeLabel} · ${formatTime(record.timeMillis)}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(104.dp)) }
            }
        }
    }
    if (showClear) {
        AlertDialog(
            onDismissRequest = { showClear = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(Strings.clearLogTitle, style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text(Strings.clearLogText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics(HapticKind.Confirm)
                        showClear = false
                        onClear()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(Strings.confirm) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics(HapticKind.Tap)
                        showClear = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(Strings.cancel) }
            },
        )
    }
    val sel = selected
    if (sel != null) {
        AlertDialog(
            onDismissRequest = { selected = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(sel.deviceName, style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    Text(
                        text = "${Strings.timeLabel}：${formatFullTime(sel.timeMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "${Strings.modeLabel}：${sel.modeLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "${Strings.resultAllowed} / ${Strings.resultDenied}：${resultText(sel.result)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (sel.detailLines.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(Strings.detailTitle, style = MaterialTheme.typography.titleSmallEmphasized)
                        for ((k, v) in sel.detailLines) {
                            Text(
                                text = "$k：$v",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics(HapticKind.Tap)
                        selected = null
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(Strings.close) }
            },
        )
    }
}

private fun resultText(result: RecordResult): String = when (result) {
    RecordResult.ALLOWED -> Strings.resultAllowed
    RecordResult.DENIED -> Strings.resultDenied
    RecordResult.SUSPICIOUS -> Strings.resultSuspicious
    RecordResult.PLUGGED -> Strings.resultPlugged
    RecordResult.UNPLUGGED -> Strings.resultUnplugged
}

// ---------------------------------------------------------------- 设置页
// 大标题「设定」＋分组：个人化（主题设定入口）、检测（4 个开关）、
// 权限（6 项＋Shizuku 全留）、关于（关于页入口＋版本＋实话＋崩溃记录）。

@Composable
fun SettingsScreen(
    settings: SentrySettings,
    onSettingsChange: (SentrySettings) -> Unit,
    overlayOn: Boolean,
    a11yOn: Boolean,
    notifyOn: Boolean,
    usbOn: Boolean,
    storageOn: Boolean,
    switchLog: String,
    crashLog: String? = null,
    onCopyCrashLog: () -> Unit = {},
    batteryOn: Boolean = false,
    onOpenBatterySettings: () -> Unit = {},
    shizukuLabel: String = "",
    shizukuActionEnabled: Boolean = false,
    onShizukuAction: () -> Unit = {},
    onGoAbout: () -> Unit = {},
    onGoTheme: () -> Unit = {},
    onOpenOverlaySettings: () -> Unit,
    onOpenA11ySettings: () -> Unit,
    onOpenNotifySettings: () -> Unit,
    onOpenUsbSettings: () -> Unit,
    onOpenStorageSettings: () -> Unit,
) {
    var showCrash by remember { mutableStateOf(false) }
    var crashCopied by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item { PageTitle(Strings.settingsTitle) }
        item { SectionLabel(Strings.personalSection) }
        item {
            NavRowCard(
                icon = Icons.Outlined.Palette,
                title = Strings.themeGoTo,
                subtitle = Strings.themeGoToDesc,
                onClick = onGoTheme,
                shape = groupShape(GroupPosition.Single),
            )
        }
        item { SectionLabel(Strings.detectSection) }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.Security,
                title = Strings.setAutoAllowCharging,
                subtitle = Strings.setAutoAllowChargingDesc,
                checked = settings.autoAllowCharging,
                onChange = { onSettingsChange(settings.copy(autoAllowCharging = it)) },
                shape = groupShape(GroupPosition.First),
            )
        }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.CheckCircle,
                title = Strings.setRememberAllowed,
                subtitle = Strings.setRememberAllowedDesc,
                checked = settings.rememberAllowedDevices,
                onChange = { onSettingsChange(settings.copy(rememberAllowedDevices = it)) },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.WarningAmber,
                title = Strings.setPublicReminder,
                subtitle = Strings.setPublicReminderDesc,
                checked = settings.publicChargingReminder,
                onChange = { onSettingsChange(settings.copy(publicChargingReminder = it)) },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.NightsStay,
                title = Strings.setAutoSwitchLock,
                subtitle = Strings.setAutoSwitchLockDesc,
                checked = settings.autoSwitchOnLock,
                onChange = { onSettingsChange(settings.copy(autoSwitchOnLock = it)) },
                shape = groupShape(GroupPosition.Last),
            )
        }
        item { SectionLabel(Strings.permissionSection) }
        item {
            RowCard(
                icon = Icons.Outlined.Security,
                title = Strings.permOverlay,
                subtitle = Strings.permOverlayDesc,
                onClick = onOpenOverlaySettings,
                trailing = {
                    TextButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onOpenOverlaySettings()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (overlayOn) Strings.permOn else Strings.tapToOpenSettings)
                    }
                },
                shape = groupShape(GroupPosition.First),
            )
        }
        item {
            RowCard(
                icon = Icons.Outlined.Security,
                title = Strings.permA11y,
                subtitle = Strings.permA11yDesc,
                onClick = onOpenA11ySettings,
                trailing = {
                    TextButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onOpenA11ySettings()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (a11yOn) Strings.permOn else Strings.tapToOpenSettings)
                    }
                },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            RowCard(
                icon = Icons.Outlined.Info,
                title = Strings.permNotify,
                subtitle = Strings.permNotifyDesc,
                onClick = onOpenNotifySettings,
                trailing = {
                    TextButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onOpenNotifySettings()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (notifyOn) Strings.permOn else Strings.tapToOpenSettings)
                    }
                },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            RowCard(
                icon = Icons.Outlined.Usb,
                title = Strings.permUsb,
                subtitle = Strings.permUsbDesc,
                onClick = onOpenUsbSettings,
                trailing = {
                    TextButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onOpenUsbSettings()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (usbOn) Strings.permOn else Strings.tapToOpenSettings)
                    }
                },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            RowCard(
                icon = Icons.Outlined.Folder,
                title = Strings.permStorage,
                subtitle = Strings.permStorageDesc,
                onClick = onOpenStorageSettings,
                trailing = {
                    TextButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onOpenStorageSettings()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (storageOn) Strings.permOn else Strings.tapToOpenSettings)
                    }
                },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            RowCard(
                icon = Icons.Outlined.Info,
                title = Strings.permBattery,
                subtitle = Strings.permBatteryDesc,
                onClick = onOpenBatterySettings,
                trailing = {
                    TextButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onOpenBatterySettings()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (batteryOn) Strings.permOn else Strings.tapToOpenSettings)
                    }
                },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            RowCard(
                icon = Icons.Outlined.Security,
                title = Strings.shizukuTitle,
                subtitle = Strings.shizukuDesc,
                onClick = if (shizukuActionEnabled) onShizukuAction else null,
                trailing = {
                    TextButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onShizukuAction()
                        },
                        enabled = shizukuActionEnabled,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(shizukuLabel)
                    }
                },
                shape = groupShape(GroupPosition.Last),
            )
        }
        item { SectionLabel(Strings.aboutSection) }
        item {
            NavRowCard(
                icon = Icons.Outlined.Info,
                title = Strings.aboutGoTo,
                subtitle = Strings.aboutGoToDesc,
                onClick = onGoAbout,
                shape = groupShape(GroupPosition.First),
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                shape = groupShape(GroupPosition.Last),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "${Strings.versionLabel} ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMediumEmphasized,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = Strings.aboutHonest, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = Strings.openSource, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = Strings.crashTitle,
                            style = MaterialTheme.typography.bodyMediumEmphasized,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                haptics(HapticKind.Tap)
                                showCrash = true
                                crashCopied = false
                            },
                            shapes = ButtonDefaults.shapes(),
                            enabled = crashLog != null,
                        ) {
                            Text(if (crashLog != null) Strings.crashView else Strings.crashNone)
                        }
                    }
                    if (switchLog.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = switchLog,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(104.dp)) }
    }
    if (showCrash && crashLog != null) {
        AlertDialog(
            onDismissRequest = { showCrash = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(Strings.crashTitle, style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(text = crashLog, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics(HapticKind.Confirm)
                        onCopyCrashLog()
                        crashCopied = true
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(if (crashCopied) Strings.crashCopied else Strings.crashCopy)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics(HapticKind.Tap)
                        showCrash = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(Strings.close) }
            },
        )
    }
}

// ---------------------------------------------------------------- 主题设定页
// 照截图：返回圆钮＋标题；「主题风格」组只有 Google Material 3 一张选中卡
// （Miuix 不做）；「Google Material 3」组：模糊、主题模式（点按循环）、
// AMOLED、调色盘（点按循环）、颜色规格（固定 Expressive）、动态颜色。
// 每个开关都真的改外观，不许摆样子。

@Composable
fun ThemeSettingsScreen(
    settings: SentrySettings,
    onSettingsChange: (SentrySettings) -> Unit,
    onBack: () -> Unit,
) {
    val haptics = rememberHaptics()
    val dark = resolveDark(settings, androidx.compose.foundation.isSystemInDarkTheme())
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 24.dp),
            ) {
                IconButton(
                    onClick = {
                        haptics(HapticKind.Tap)
                        onBack()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = Strings.themeTitle,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    modifier = Modifier.weight(1f),
                )
                // 小预览卡：当前调色盘渐变＋App 名＋调色盘名，纯展示主题效果。
                val (previewFrom, previewTo) = statusGradient(settings, dark)
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 64.dp)
                        .background(
                            Brush.linearGradient(listOf(previewFrom, previewTo)),
                            MaterialTheme.shapes.large,
                        )
                        .padding(8.dp),
                ) {
                    Column {
                        Text(
                            text = Strings.aboutAppName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                        Text(
                            text = when (settings.palette) {
                                "vibrant" -> Strings.themePaletteVibrant
                                "expressive" -> Strings.themePaletteExpressive
                                else -> Strings.themePaletteTonalSpot
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        item { SectionLabel(Strings.themeStyleSection) }
        item {
            // 主题风格只有 Google Material 3 一项，选中态淡紫底＋单选钮。
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                shape = groupShape(GroupPosition.Single),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = Strings.themeStyleM3,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = Strings.themeStyleM3Desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    RadioButton(selected = true, onClick = null)
                }
            }
        }
        item { SectionLabel(Strings.themeM3Section) }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.BlurOn,
                title = Strings.themeBlur,
                subtitle = Strings.themeBlurDesc,
                checked = settings.blur,
                onChange = { onSettingsChange(settings.copy(blur = it)) },
                shape = groupShape(GroupPosition.Single),
            )
        }
        item { SectionLabel(Strings.themeModeTitle) }
        item {
            ButtonGroup(
                overflowIndicator = {},
                modifier = Modifier.fillMaxWidth(),
            ) {
                toggleableItem(
                    checked = settings.themeMode == "system",
                    label = Strings.themeModeSystem,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onSettingsChange(settings.copy(themeMode = "system"))
                        }
                    },
                    weight = 1f,
                )
                toggleableItem(
                    checked = settings.themeMode == "light",
                    label = Strings.themeModeLight,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onSettingsChange(settings.copy(themeMode = "light"))
                        }
                    },
                    weight = 1f,
                )
                toggleableItem(
                    checked = settings.themeMode == "dark",
                    label = Strings.themeModeDark,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onSettingsChange(settings.copy(themeMode = "dark"))
                        }
                    },
                    weight = 1f,
                )
            }
        }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.Contrast,
                title = Strings.themeAmoled,
                subtitle = Strings.themeAmoledDesc,
                checked = settings.amoled,
                onChange = { onSettingsChange(settings.copy(amoled = it)) },
                shape = groupShape(GroupPosition.Single),
            )
        }
        item { SectionLabel(Strings.themePalette) }
        item {
            ButtonGroup(
                overflowIndicator = {},
                modifier = Modifier.fillMaxWidth(),
            ) {
                toggleableItem(
                    checked = settings.palette == "tonal_spot",
                    label = Strings.themePaletteTonalSpot,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onSettingsChange(settings.copy(palette = "tonal_spot"))
                        }
                    },
                    weight = 1f,
                )
                toggleableItem(
                    checked = settings.palette == "vibrant",
                    label = Strings.themePaletteVibrant,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onSettingsChange(settings.copy(palette = "vibrant"))
                        }
                    },
                    weight = 1f,
                )
                toggleableItem(
                    checked = settings.palette == "expressive",
                    label = Strings.themePaletteExpressive,
                    onCheckedChange = {
                        if (it) {
                            haptics(HapticKind.Toggle)
                            onSettingsChange(settings.copy(palette = "expressive"))
                        }
                    },
                    weight = 1f,
                )
            }
        }
        item {
            RowCard(
                icon = Icons.Outlined.WaterDrop,
                title = Strings.themeSpec,
                subtitle = Strings.themeSpecValue,
                shape = groupShape(GroupPosition.First),
            )
        }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.Palette,
                title = Strings.themeDynamic,
                subtitle = Strings.themeDynamicDesc,
                checked = settings.dynamicColor,
                onChange = { onSettingsChange(settings.copy(dynamicColor = it)) },
                shape = groupShape(GroupPosition.Last),
            )
        }
        item { Spacer(modifier = Modifier.height(104.dp)) }
    }
}

// ---------------------------------------------------------------- 关于页
// 大标题「关于」＋大圆角卡（图标块＋App 名＋版本）＋「关于」分组
// （查看原始码／许可／取得更新）＋「侦错」分组（储存日志开关＋汇出日志）。

@Composable
fun AboutScreen(
    storeLogs: Boolean,
    onStoreLogsChange: (Boolean) -> Unit,
    onExportLogs: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenUpdates: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    var showLicense by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            if (onBack != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 24.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics(HapticKind.Tap)
                            onBack()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                CircleShape,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = Strings.aboutTitle,
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                    )
                }
            } else {
                PageTitle(Strings.aboutTitle)
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 真 App 图标，不是通用盾牌。
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_image),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialTheme.shapes.large),
                    )
                    Spacer(modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = Strings.aboutAppName,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                        Text(
                            text = "${Strings.versionLabel} ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { SectionLabel(Strings.aboutSection) }
        item {
            NavRowCard(
                icon = Icons.Outlined.Code,
                title = Strings.aboutSourceTitle,
                subtitle = Strings.aboutSourceDesc,
                onClick = onOpenSource,
                shape = groupShape(GroupPosition.First),
            )
        }
        item {
            NavRowCard(
                icon = Icons.Outlined.Description,
                title = Strings.aboutLicenseTitle,
                subtitle = Strings.aboutLicenseDesc,
                onClick = { showLicense = true },
                shape = groupShape(GroupPosition.Middle),
            )
        }
        item {
            NavRowCard(
                icon = Icons.Outlined.Update,
                title = Strings.aboutUpdatesTitle,
                subtitle = Strings.aboutUpdatesDesc,
                onClick = onOpenUpdates,
                shape = groupShape(GroupPosition.Last),
            )
        }
        item { SectionLabel(Strings.debugSection) }
        item {
            SwitchRowCard(
                icon = Icons.Outlined.Info,
                title = Strings.storeLogsTitle,
                subtitle = Strings.storeLogsDesc,
                checked = storeLogs,
                onChange = onStoreLogsChange,
                shape = groupShape(GroupPosition.First),
            )
        }
        item {
            NavRowCard(
                icon = Icons.Outlined.Description,
                title = Strings.exportLogsTitle,
                subtitle = Strings.exportLogsDesc,
                onClick = onExportLogs,
                shape = groupShape(GroupPosition.Last),
            )
        }
        item { Spacer(modifier = Modifier.height(104.dp)) }
    }
    if (showLicense) {
        AlertDialog(
            onDismissRequest = { showLicense = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(Strings.aboutLicenseTitle, style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text(Strings.aboutLicenseText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics(HapticKind.Tap)
                        showLicense = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(Strings.close) }
            },
        )
    }
}
