package com.example.bai02.ui.screens.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.bai02.data.local.SettingsManager
import com.example.bai02.data.local.SettingsStorage
import com.example.bai02.worker.NotificationPermissionState
import com.example.bai02.worker.TaskNotificationHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bai02.R
import com.example.bai02.data.model.NotificationItem
import com.example.bai02.data.model.NotificationType
import com.example.bai02.data.model.NotificationUiState
import com.example.bai02.ui.components.localizedNotificationText

private val NotificationTextPrimary = Color(0xFF111827)
private val NotificationTextSecondary = Color(0xFF6B7280)
private val NotificationTextMuted = Color(0xFF94A3B8)

/**
 * Màn hình Thông báo (Stateful Composable) kết nối với NotificationViewModel.
 */
@Composable
fun NotificationContent(
    modifier: Modifier = Modifier,
    viewModel: NotificationViewModel = viewModel(),
    settingsStorage: SettingsStorage? = null,
    onSyncNotificationSchedules: suspend () -> Unit = {},
    onAddNewTaskClick: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNotificationTaskClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val resolvedSettingsStorage = remember(context, settingsStorage) {
        settingsStorage ?: SettingsManager(context.applicationContext)
    }
    val appSettings by resolvedSettingsStorage.settingsFlow.collectAsState(
        initial = com.example.bai02.data.local.AppSettings()
    )
    var permissionCheckVersion by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionCheckVersion++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionState = remember(permissionCheckVersion, appSettings.notificationPermissionAsked) {
        val shouldShowRationale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            false
        }
        TaskNotificationHelper.resolvePermissionState(
            context = context,
            wasAskedBefore = appSettings.notificationPermissionAsked,
            shouldShowRationale = shouldShowRationale
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionCheckVersion++
        coroutineScope.launch {
            resolvedSettingsStorage.markNotificationPermissionAsked()
            if (granted) {
                onSyncNotificationSchedules()
            }
        }
    }

    // Bắt đầu đếm ngược 10 giây khi tab Thông báo được mở (chỉ áp dụng sample mode)
    LaunchedEffect(Unit) {
        viewModel.refreshSession()
        viewModel.onNotificationTabOpened()
    }

    NotificationScreenContent(
        uiState = uiState,
        permissionState = permissionState,
        modifier = modifier,
        onMarkAllAsRead = viewModel::markAllAsRead,
        onNotificationClick = { item ->
            viewModel.markAsRead(item.id)
            item.relatedTaskId?.takeIf { it.isNotBlank() }?.let(onNotificationTaskClick)
        },
        onEnableNotificationsClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                TaskNotificationHelper.openAppNotificationSettings(context)
            }
        },
        onOpenAppSettingsClick = {
            TaskNotificationHelper.openAppNotificationSettings(context)
        },
        onAddNewTaskClick = onAddNewTaskClick,
        onNavigateToSettings = onNavigateToSettings
    )
}

/**
 * Stateless Composable hiển thị giao diện Thông báo dựa trên NotificationUiState.
 */
@Composable
fun NotificationScreenContent(
    uiState: NotificationUiState,
    modifier: Modifier = Modifier,
    permissionState: NotificationPermissionState = NotificationPermissionState.GRANTED,
    onMarkAllAsRead: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {},
    onEnableNotificationsClick: () -> Unit = {},
    onOpenAppSettingsClick: () -> Unit = {},
    onAddNewTaskClick: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Header: "Thông báo" + "Đánh dấu đã đọc" (chỉ hiện khi có thông báo)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.notifications_title),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            if (!uiState.isEmpty) {
                Text(
                    text = stringResource(R.string.notifications_mark_all_read),
                    color = if (uiState.hasUnread) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = uiState.hasUnread) { onMarkAllAsRead() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NotificationPermissionBanner(
            permissionState = permissionState,
            onEnableClick = onEnableNotificationsClick,
            onOpenSystemSettingsClick = onOpenAppSettingsClick,
            onOpenInAppSettingsClick = onNavigateToSettings
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Chuyển đổi mượt mà giữa danh sách thông báo và Empty View khi danh sách về rỗng
        AnimatedContent(
            targetState = uiState.isEmpty,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(250))
            },
            label = "NotificationListOrEmptyTransition",
            modifier = Modifier.weight(1f)
        ) { isEmpty ->
            if (isEmpty) {
                NotificationEmptyView(
                    onAddNewTaskClick = onAddNewTaskClick,
                    onNavigateToSettings = onNavigateToSettings
                )
            } else {
                NotificationListView(
                    notifications = uiState.notifications,
                    onNotificationClick = onNotificationClick
                )
            }
        }
    }
}

@Composable
private fun NotificationPermissionBanner(
    permissionState: NotificationPermissionState,
    onEnableClick: () -> Unit,
    onOpenSystemSettingsClick: () -> Unit,
    onOpenInAppSettingsClick: () -> Unit
) {
    when (permissionState) {
        NotificationPermissionState.NOT_GRANTED -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.notifications_permission_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.notifications_permission_desc),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onEnableClick) {
                        Text(
                            text = stringResource(R.string.notifications_permission_cta),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        NotificationPermissionState.BLOCKED -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.notifications_permission_blocked_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.notifications_permission_blocked_desc),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onOpenSystemSettingsClick) {
                        Text(
                            text = stringResource(R.string.notifications_permission_open_settings),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        NotificationPermissionState.GRANTED -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onOpenInAppSettingsClick)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.notifications_permission_enabled_title),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(R.string.notifications_permission_manage),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun NotificationListView(
    notifications: List<NotificationItem>,
    onNotificationClick: (NotificationItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    notifications.forEachIndexed { index, item ->
                        NotificationRow(
                            item = item,
                            onClick = { onNotificationClick(item) }
                        )
                        if (index < notifications.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val style = item.type.toVisualStyle()
    val (displayTitle, displayMessage) = localizedNotificationText(item)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Icon theo loại thông báo
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(style.containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatNotificationTime(item),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    if (item.isUnread) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = displayMessage,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun NotificationEmptyView(
    onAddNewTaskClick: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Biểu tượng chuông kèm badge tick xanh lá
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(42.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-4).dp, y = (-4).dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E))
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.notifications_empty_title),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.notifications_empty_subtitle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onAddNewTaskClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.notifications_empty_add_task),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        TextButton(onClick = onNavigateToSettings) {
            Text(
                text = stringResource(R.string.notifications_empty_settings),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private data class NotificationVisualStyle(
    val icon: ImageVector,
    val iconTint: Color,
    val containerColor: Color
)

@Composable
private fun NotificationType.toVisualStyle(): NotificationVisualStyle = when (this) {
    NotificationType.UPCOMING_DEADLINE -> NotificationVisualStyle(
        icon = Icons.Outlined.Alarm,
        iconTint = MaterialTheme.colorScheme.primary,
        containerColor = MaterialTheme.colorScheme.primaryContainer
    )
    NotificationType.OVERDUE -> NotificationVisualStyle(
        icon = Icons.Outlined.WarningAmber,
        iconTint = Color(0xFFEF4444),
        containerColor = Color(0xFFFEECEC)
    )
    NotificationType.GREAT_JOB -> NotificationVisualStyle(
        icon = Icons.Outlined.Check,
        iconTint = Color(0xFF22C55E),
        containerColor = Color(0xFFE8F8EE)
    )
    NotificationType.REMINDER -> NotificationVisualStyle(
        icon = Icons.Outlined.Alarm,
        iconTint = Color(0xFF8B5CF6),
        containerColor = Color(0xFFF3E8FF)
    )
}

@Composable
private fun formatNotificationTime(item: NotificationItem): String {
    if (item.createdAt <= 0L) return item.timeText
    val nowCal = Calendar.getInstance()
    val itemCal = Calendar.getInstance().apply { timeInMillis = item.createdAt }
    val sameYear = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - itemCal.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.createdAt))
        sameYear && dayDiff == 1 -> stringResource(R.string.notifications_time_yesterday)
        else -> SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(item.createdAt))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FD)
@Composable
private fun NotificationListPreview() {
    NotificationScreenContent(
        uiState = NotificationUiState(notifications = NotificationItem.getSampleNotifications())
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FD)
@Composable
private fun NotificationEmptyPreview() {
    NotificationScreenContent(
        uiState = NotificationUiState(notifications = emptyList())
    )
}

