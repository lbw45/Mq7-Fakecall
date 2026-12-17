package com.mq7.fakecall.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch
import com.mq7.fakecall.R
import com.mq7.fakecall.data.CallSettings
import com.mq7.fakecall.data.ContactsHelper
import com.mq7.fakecall.schedule.CallAlarmScheduler
import com.mq7.fakecall.schedule.OemAutoStart
import com.mq7.fakecall.telecom.TelecomBridge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

/**
 * 主界面 · 方案 A「单页分区卡片」（豆包布局优化方案）：
 * 来电联系人 → 触发时间 → 响铃时长 → 来电音频（含拨号音九宫格）；
 * 主按钮固定底部始终可见；输入框填充式；chips 选中态渐变。
 * 所有保存/设定类操作均有气泡提示（Toast）。
 */
private fun showToast(context: android.content.Context, message: String) {
    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
}

// 方案 A 语义色（拨号音已配置态）
private val OkGreen = Color(0xFF16A34A)
private val OkGreenContainer = Color(0xFFF0FDF4)

/** 尊重系统"移除动画"设置（Reduce Motion）。 */
@Composable
private fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }
}

/** 按压缩放点击容器：按下 0.97 弹簧回弹（Stringers action_buttons 手感）。 */
@Composable
private fun BouncyBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val reduceMotion = rememberReduceMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = contentAlignment,
        content = content
    )
}

/** 区块交错入场：淡入 + 上浮，stagger 每块 60ms（Stringers 页面加载规范）。 */
@Composable
private fun StaggerIn(index: Int, content: @Composable () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val specAlpha = if (reduceMotion) tween<Float>(0) else tween<Float>(280, delayMillis = index * 60, easing = FastOutSlowInEasing)
    val specOffset = if (reduceMotion) tween<Dp>(0) else tween<Dp>(280, delayMillis = index * 60, easing = FastOutSlowInEasing)
    val alpha by animateFloatAsState(if (shown) 1f else 0f, animationSpec = specAlpha, label = "inA")
    val offset by animateDpAsState(if (shown) 0.dp else 18.dp, animationSpec = specOffset, label = "inY")
    Column(modifier = Modifier.alpha(alpha).offset(y = offset)) { content() }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CallSetupScreen() {
    val context = LocalContext.current
    var name by remember { mutableStateOf(CallSettings.callerName(context)) }
    var number by remember { mutableStateOf(CallSettings.callerNumber(context)) }
    var delaySeconds by remember { mutableStateOf(CallSettings.delaySeconds(context)) }
    var customSec by remember { mutableStateOf("") }
    var customMin by remember { mutableStateOf("") }
    var showTimeDialog by remember { mutableStateOf(false) }
    // 精确时刻：从持久化恢复（未过期才恢复）
    var exactApplied by remember {
        mutableStateOf(CallSettings.exactAt(context) > System.currentTimeMillis())
    }
    var exactTomorrow by remember {
        mutableStateOf(
            CallSettings.exactAt(context) > System.currentTimeMillis() &&
                CallSettings.exactTomorrow(context)
        )
    }
    // 已预约触发时刻（0=无预约）：取消定时按钮显示依据 + 过期对账
    var scheduledAt by remember { mutableStateOf(CallSettings.scheduledAt(context)) }

    // 总结卡点击跳转：BringIntoViewRequester 由滚动系统精确计算位置 + 目标卡闪烁
    val scrollState = rememberScrollState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val timeCardRequester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val ringCardRequester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var timeFlash by remember { mutableStateOf(0) }
    var ringFlash by remember { mutableStateOf(0) }
    var ringTimeout by remember { mutableStateOf(CallSettings.ringTimeoutSeconds(context)) }
    var scheduleSet by remember { mutableStateOf(CallSettings.isScheduleSet(context)) }
    var ringSet by remember { mutableStateOf(CallSettings.isRingSet(context)) }
    var ringSecInput by remember { mutableStateOf("") }
    var ringMinInput by remember { mutableStateOf("") }

    // 顶部气泡（设置/清除完成提示，1.6s 自动消失）
    var bubbleMsg by remember { mutableStateOf<String?>(null) }
    var bubbleSeq by remember { mutableStateOf(0) }
    fun showBubble(message: String) {
        bubbleMsg = message
        bubbleSeq++
    }
    LaunchedEffect(bubbleSeq) {
        if (bubbleSeq > 0) {
            kotlinx.coroutines.delay(1600)
            bubbleMsg = null
        }
    }

    // 触发时间类参数被修改 → 作废已确定的预约（取消旧 alarm），回到"待确定"状态
    fun invalidateScheduledOnChange() {
        if (scheduledAt > System.currentTimeMillis()) {
            CallAlarmScheduler.cancel(context)
            scheduledAt = 0L
            CallSettings.saveScheduledAt(context, 0L)
        }
    }

    // 设置类气泡后缀：无有效预约时追加"· 待确定"（已有预约则状态为已预约，不追加）
    fun pendingSuffix(message: String): String =
        if (scheduledAt > System.currentTimeMillis()) message
        else message + " · " + context.getString(R.string.pending_confirm_suffix)
    var answerAudioName by remember { mutableStateOf(CallSettings.answerAudioName(context)) }
    var showAudioLib by remember { mutableStateOf(false) }
    var keySounds by remember { mutableStateOf(CallSettings.keySounds(context)) }
    var status by remember { mutableStateOf("") }
    var accountEnabled by remember { mutableStateOf(false) }
    var exactAlarmOk by remember { mutableStateOf(true) }

    // 时间选择状态（弹窗滚轮值）
    var compassHour by remember { mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) }
    var compassMin by remember { mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)) }
    var compassApplied by remember { mutableStateOf(false) }
    var compassDisplay by remember {
        mutableStateOf(
            if (CallSettings.exactAt(context) > System.currentTimeMillis()) {
                CallSettings.exactLabel(context)
            } else ""
        )
    }

    // 启动对账：过期预约/精确时刻清理回待设置（alarm 已丢/未触发）
    LaunchedEffect(Unit) {
        val nowMs = System.currentTimeMillis()
        val at = CallSettings.scheduledAt(context)
        if (at in 1 until nowMs) {
            CallSettings.saveScheduledAt(context, 0L)
            CallSettings.saveScheduleSet(context, false)
            CallSettings.saveDelaySeconds(context, 10)
            scheduledAt = 0L
            scheduleSet = false
            delaySeconds = 10
        }
        val ex = CallSettings.exactAt(context)
        if (ex in 1 until nowMs) {
            CallSettings.clearExact(context)
            exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
            exactTomorrow = false
            compassDisplay = ""
        }
    }
    // 预约到期（到点触发）：清预约值 + UI 归位待设置（与 Receiver 清 prefs 对齐，横幅来电不触发 ON_RESUME）
    LaunchedEffect(scheduledAt) {
        val at = scheduledAt
        val nowMs = System.currentTimeMillis()
        if (at > nowMs) {
            kotlinx.coroutines.delay(at - nowMs + 300)
            if (scheduledAt == at) {
                scheduledAt = 0L
                CallSettings.saveScheduledAt(context, 0L)
                scheduleSet = false
                CallSettings.saveScheduleSet(context, false)
                delaySeconds = 10
                CallSettings.saveDelaySeconds(context, 10)
                customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false
                CallSettings.clearExact(context)
            }
        }
    }

    // 旧版本"跳转自启动设置即标记已获取"会误报（跳转≠开启），升级时重置一次恢复诚实状态
    CallSettings.migrateAutoStartReset(context)
    var refreshKey by remember { mutableStateOf(0) }
    var batteryOk by remember {
        mutableStateOf(CallAlarmScheduler.isIgnoringBatteryOptimizations(context))
    }
    // 自启动：系统无法程序检测，引导开启即记为已处理
    var autoStartDone by remember { mutableStateOf(CallSettings.autoStartDone(context)) }
    // 运行时权限状态（电话/通讯录），供"权限设置"卡展示
    var phonePermOk by remember {
        mutableStateOf(
            hasPermissions(
                context,
                android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_PHONE_NUMBERS
            )
        )
    }
    var contactsPermOk by remember {
        mutableStateOf(
            hasPermissions(
                context,
                android.Manifest.permission.READ_CONTACTS,
                android.Manifest.permission.WRITE_CONTACTS
            )
        )
    }
    var audioPermOk by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                if (android.os.Build.VERSION.SDK_INT >= 33)
                    android.Manifest.permission.READ_MEDIA_AUDIO
                else android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    // 顶部电池/自启动提醒的忽略标记（持久；状态就绪后自动清除）
    var batteryIgnored by remember { mutableStateOf(CallSettings.topWarnIgnored(context, "battery")) }
    var autostartIgnored by remember { mutableStateOf(CallSettings.topWarnIgnored(context, "autostart")) }
    // 从设置返回后延迟复查一次（MIUI 等厂商"省电策略=无限制"异步写白名单，
    // 第一次 ON_RESUME 查询可能仍是 false，导致顶部提醒第二次返回才消失）
    val permRecheckHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val permRecheck = remember {
        Runnable {
            exactAlarmOk = CallAlarmScheduler.canScheduleExact(context)
            batteryOk = CallAlarmScheduler.isIgnoringBatteryOptimizations(context)
            autoStartDone = CallSettings.autoStartDone(context)
            if (batteryOk && batteryIgnored) {
                batteryIgnored = false
                CallSettings.saveTopWarnIgnored(context, "battery", false)
            }
            if (autoStartDone && autostartIgnored) {
                autostartIgnored = false
                CallSettings.saveTopWarnIgnored(context, "autostart", false)
            }
            accountEnabled = TelecomBridge.isAccountEnabled(context)
        }
    }
    var showBgGuard by remember { mutableStateOf(false) }
    LaunchedEffect(refreshKey) {
        // 顶部提示相关的轻量检查先行；较慢的 Telecom 账户查询放最后，避免提示条延迟消失
        exactAlarmOk = CallAlarmScheduler.canScheduleExact(context)
        batteryOk = CallAlarmScheduler.isIgnoringBatteryOptimizations(context)
        autoStartDone = CallSettings.autoStartDone(context)
        if (batteryOk && batteryIgnored) {
            batteryIgnored = false
            CallSettings.saveTopWarnIgnored(context, "battery", false)
        }
        if (autoStartDone && autostartIgnored) {
            autostartIgnored = false
            CallSettings.saveTopWarnIgnored(context, "autostart", false)
        }
        TelecomBridge.registerAccount(context, CallSettings.providerLabel(context))
        accountEnabled = TelecomBridge.isAccountEnabled(context)
        phonePermOk = hasPermissions(
            context,
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.READ_PHONE_NUMBERS
        )
        contactsPermOk = hasPermissions(
            context,
            android.Manifest.permission.READ_CONTACTS,
            android.Manifest.permission.WRITE_CONTACTS
        )
        audioPermOk = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            if (android.os.Build.VERSION.SDK_INT >= 33)
                android.Manifest.permission.READ_MEDIA_AUDIO
            else android.Manifest.permission.READ_EXTERNAL_STORAGE
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    // 从系统设置返回时自动重查权限/账户状态：设置完成返回即消除顶部提示
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // 顶部提示相关的轻量检查先行；较慢的 Telecom 账户查询放最后
                exactAlarmOk = CallAlarmScheduler.canScheduleExact(context)
                batteryOk = CallAlarmScheduler.isIgnoringBatteryOptimizations(context)
                autoStartDone = CallSettings.autoStartDone(context)
                if (batteryOk && batteryIgnored) {
                    batteryIgnored = false
                    CallSettings.saveTopWarnIgnored(context, "battery", false)
                }
                if (autoStartDone && autostartIgnored) {
                    autostartIgnored = false
                    CallSettings.saveTopWarnIgnored(context, "autostart", false)
                }
                accountEnabled = TelecomBridge.isAccountEnabled(context)
                phonePermOk = hasPermissions(
                    context,
                    android.Manifest.permission.READ_PHONE_STATE,
                    android.Manifest.permission.READ_PHONE_NUMBERS
                )
                contactsPermOk = hasPermissions(
                    context,
                    android.Manifest.permission.READ_CONTACTS,
                    android.Manifest.permission.WRITE_CONTACTS
                )
                audioPermOk = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            if (android.os.Build.VERSION.SDK_INT >= 33)
                android.Manifest.permission.READ_MEDIA_AUDIO
            else android.Manifest.permission.READ_EXTERNAL_STORAGE
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                // 分享导入的音频：刷新显示 + 气泡提示
                answerAudioName = CallSettings.answerAudioName(context)
                val sharedAudioName = CallSettings.sharePendingName(context)
                if (sharedAudioName.isNotBlank()) {
                    CallSettings.clearSharePending(context)
                    status = context.getString(R.string.toast_answer_audio_set, sharedAudioName)
                    showBubble(status)
                }
                // 对账重读：来电触发/过期后状态归位
                scheduledAt = CallSettings.scheduledAt(context)
                scheduleSet = CallSettings.isScheduleSet(context)
                delaySeconds = CallSettings.delaySeconds(context)
                ringTimeout = CallSettings.ringTimeoutSeconds(context)
                ringSet = CallSettings.isRingSet(context)
                permRecheckHandler.removeCallbacks(permRecheck)
                permRecheckHandler.postDelayed(permRecheck, 1500)
                val ex = CallSettings.exactAt(context)
                exactApplied = ex > System.currentTimeMillis()
                if (exactApplied) {
                    compassDisplay = CallSettings.exactLabel(context)
                    exactTomorrow = CallSettings.exactTomorrow(context)
                } else if (ex > 0) {
                    CallSettings.clearExact(context)
                    compassDisplay = ""
                    exactTomorrow = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* 结果由触发时检查兜底 */ }
    LaunchedEffect(Unit) {
        // 首次启动请求一次；之后由用户在"权限设置"卡自主开关，不再自动弹
        if (!CallSettings.phonePermAsked(context)) {
            CallSettings.savePhonePermAsked(context)
            permissionLauncher.launch(
                arrayOf(
                    android.Manifest.permission.READ_PHONE_STATE,
                    android.Manifest.permission.READ_PHONE_NUMBERS
                )
            )
        }
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        val message = if (allGranted) {
            when (ContactsHelper.saveContact(context, name, number)) {
                ContactsHelper.SaveResult.SAVED -> context.getString(R.string.toast_contact_saved)
                ContactsHelper.SaveResult.ALREADY_EXISTS -> context.getString(R.string.toast_contact_exists)
                else -> context.getString(R.string.toast_contact_failed)
            }
        } else context.getString(R.string.toast_contact_failed)
        status = message
        showBubble(message)
    }

    var showContactPicker by remember { mutableStateOf(false) }
    var contacts by remember { mutableStateOf(listOf<ContactsHelper.ContactEntry>()) }
    val readContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contacts = ContactsHelper.loadContacts(context)
            showContactPicker = contacts.isNotEmpty()
        } else {
            status = context.getString(R.string.toast_contact_failed)
        }
    }

    var pendingKey by remember { mutableStateOf<Char?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val pk = pendingKey
        pendingKey = null
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = queryDisplayName(context, uri)
            if (pk != null) {
                CallSettings.setKeySound(context, pk, uri.toString())
                keySounds = CallSettings.keySounds(context)
                status = context.getString(R.string.toast_key_sound_set, pk.toString(), displayName)
            } else {
                CallSettings.saveAnswerAudio(context, uri.toString(), displayName)
                answerAudioName = displayName
                status = context.getString(R.string.toast_answer_audio_set, displayName)
            }
            showBubble(status)
        }
    }



    // 方案 A chips：选中态渐变填充 + 按压弹簧
    @Composable
    fun GradChip(label: String, selected: Boolean, onClick: () -> Unit) {
        BouncyBox(
            onClick = onClick,
            modifier = Modifier
                .then(
                    if (selected) Modifier.background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                        ),
                        RoundedCornerShape(10.dp)
                    ) else Modifier.background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(10.dp)
                    )
                )
                .heightIn(min = 44.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }

    // 填充式输入框（浅灰底、无边框、label 外置）
    @Composable
    fun FillField(
        label: String,
        value: String,
        onValueChange: (String) -> Unit,
        modifier: Modifier = Modifier
    ) {
        Column(modifier = modifier) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(11.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ---- Appbar（固定）----
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.title_main),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            stringResource(R.string.subtitle_app),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // 状态胶囊：展示当前状态摘要（已预约 HH:mm / 已设置），无内容时不展示；瞬时消息由顶部气泡负责
                    val stateSummary = when {
                        scheduledAt > System.currentTimeMillis() -> context.getString(
                            R.string.summary_scheduled,
                            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                .format(java.util.Date(scheduledAt))
                        )
                        scheduleSet || ringSet -> context.getString(R.string.summary_configured)
                        else -> ""
                    }
                    AnimatedVisibility(
                        visible = stateSummary.isNotBlank(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = 10.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stateSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                modifier = Modifier.widthIn(max = 160.dp)
                            )
                        }
                    }
                }
                // 待获取的权限清单：电话账户 / 闹钟 / 电池白名单 / 自启动 逐项展示
                val pendingPerms = buildList {
                    if (!accountEnabled) add("account")
                    if (!exactAlarmOk) add("alarm")
                    // 电池/自启动支持"忽略"：忽略后顶部不再提示（状态就绪后自动恢复提醒）
                    if (!batteryOk && !batteryIgnored) add("battery")
                    if (!autoStartDone && !autostartIgnored) add("autostart")
                }
                if (pendingPerms.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    pendingPerms.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (p) {
                                    "account" -> stringResource(R.string.warn_account_disabled)
                                    "alarm" -> stringResource(R.string.warn_exact_alarm)
                                    "battery" -> stringResource(R.string.warn_battery)
                                    else -> stringResource(R.string.warn_autostart)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    when (p) {
                                        "account" -> TelecomBridge.openAccountSettings(context)
                                        "alarm" -> CallAlarmScheduler.openExactAlarmSettings(context)
                                        "battery" -> CallAlarmScheduler.requestIgnoreBatteryOptimizations(context)
                                        "autostart" -> {
                                            // 自启动无公开检测 API：跳转≠开启，不自动标记；
                                            // 用户确认已开启后用"忽略"隐藏顶部提醒
                                            OemAutoStart.openOrAppDetails(context)
                                        }
                                    }
                                    refreshKey++
                                },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 8.dp,
                                    vertical = 0.dp
                                )
                            ) {
                                Text(
                                    text = when (p) {
                                        "account" -> stringResource(R.string.warn_action_enable)
                                        "alarm" -> stringResource(R.string.warn_action_grant)
                                        "battery" -> stringResource(R.string.warn_action_allow)
                                        else -> stringResource(R.string.warn_action_enable)
                                    },
                                    fontSize = 12.sp
                                )
                            }
                            // 电池/自启动：额外提供"忽略"（点了顶部不再提示，状态就绪后自动恢复提醒）
                            if (p == "battery" || p == "autostart") {
                                TextButton(
                                    onClick = {
                                        if (p == "battery") {
                                            batteryIgnored = true
                                            CallSettings.saveTopWarnIgnored(context, "battery", true)
                                        } else {
                                            autostartIgnored = true
                                            CallSettings.saveTopWarnIgnored(context, "autostart", true)
                                        }
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = 8.dp,
                                        vertical = 0.dp
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.warn_action_ignore),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ---- 滚动卡片区 ----
            Column(
                modifier = Modifier
                    .weight(1f)  // fill=true: 强制占满剩余空间；小屏上避免被压成 0 高度导致卡片区空白
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ---- 卡 1：来电联系人 ----
                SectionCard(index = "1", title = stringResource(R.string.card_contacts), stagger = 1) {
                    FloatingLabelField(
                        label = stringResource(R.string.label_caller_name),
                        value = name,
                        onValueChange = { name = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    FloatingLabelField(
                        label = stringResource(R.string.label_caller_number),
                        value = number,
                        onValueChange = { input ->
                            // 只允许号码字符（数字 / + / - / 空格）
                            number = input.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    // 两个功能按钮：明确按钮样式（描边/填充 + 图标），一眼可点
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BouncyBox(
                            onClick = {
                                val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.READ_CONTACTS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    contacts = ContactsHelper.loadContacts(context)
                                    showContactPicker = contacts.isNotEmpty()
                                } else {
                                    readContactsLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .border(
                                    1.5.dp,
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(12.dp)
                                )
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Contacts,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.action_pick_from_contacts),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        BouncyBox(
                            onClick = {
                                if (number.trim().isBlank()) {
                                    status = context.getString(R.string.toast_contact_need_number)
                                    showBubble(status)
                                } else {
                                    contactPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.READ_CONTACTS,
                                            android.Manifest.permission.WRITE_CONTACTS
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.PersonAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.action_save_contact),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.privacy_contacts_local),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // ---- 卡 2：触发时间 ----
                SectionCard(
                    stagger = 2,
                    index = "2",
                    title = stringResource(R.string.card_time),
                    hint = stringResource(R.string.hint_when),
                    modifier = Modifier.bringIntoViewRequester(timeCardRequester),
                    flashTrigger = timeFlash
                ) {
                    // chips 单行；小屏（如 360dp）可横向滑动适配
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GradChip(stringResource(R.string.chip_now), scheduleSet && delaySeconds == 0 && !exactApplied) {
                            delaySeconds = 0; CallSettings.saveDelaySeconds(context, 0)
 CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                            customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                            status = context.getString(R.string.toast_set, context.getString(R.string.sum_start_now))
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_10s), scheduleSet && delaySeconds == 10 && !exactApplied) {
                            delaySeconds = 10; CallSettings.saveDelaySeconds(context, 10)
 CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                            customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_start_delay, formatDelay(context, 10))
                            )
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_30s), scheduleSet && delaySeconds == 30 && !exactApplied) {
                            delaySeconds = 30; CallSettings.saveDelaySeconds(context, 30)
 CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                            customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_start_delay, formatDelay(context, 30))
                            )
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_1min), scheduleSet && delaySeconds == 60 && !exactApplied) {
                            delaySeconds = 60; CallSettings.saveDelaySeconds(context, 60)
 CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                            customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_start_delay, formatDelay(context, 60))
                            )
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_5min), scheduleSet && delaySeconds == 300 && !exactApplied) {
                            delaySeconds = 300; CallSettings.saveDelaySeconds(context, 300)
 CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                            customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_start_delay, formatDelay(context, 300))
                            )
                            showBubble(pendingSuffix(status))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // 自定义：秒 / 分 双框占满一行（填入即生效，互清防冲突）
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FillField(
                            label = stringResource(R.string.field_sec),
                            value = customSec,
                                    onValueChange = { text ->
                                        customSec = text
                                        text.toIntOrNull()?.takeIf { it > 0 }?.let { seconds ->
                                            delaySeconds = seconds; CallSettings.saveDelaySeconds(context, seconds)
                                            customMin = ""
                                            exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                                            CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                                            status = context.getString(R.string.toast_custom_delay, seconds)
                                            showBubble(pendingSuffix(status))
                                        }
                                    },
                            modifier = Modifier.weight(1f)
                        )
                        FillField(
                            label = stringResource(R.string.field_min),
                            value = customMin,
                                    onValueChange = { text ->
                                        customMin = text
                                        text.toIntOrNull()?.takeIf { it > 0 }?.let { minutes ->
                                            delaySeconds = minutes * 60; CallSettings.saveDelaySeconds(context, minutes * 60)
                                            customSec = ""
                                            exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                                            CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                                            status = context.getString(R.string.toast_custom_delay, minutes * 60)
                                            showBubble(pendingSuffix(status))
                                        }
                                    },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // 绝对时刻入口：占满一行，点按弹滚轮选择（按压缩放）
                    BouncyBox(
                        onClick = { showTimeDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(13.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "%02d:%02d".format(compassHour, compassMin),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    stringResource(R.string.exact_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                stringResource(R.string.action_change),
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // ---- 卡 3：响铃时长 ----
                SectionCard(
                    stagger = 3,
                    index = "3",
                    title = stringResource(R.string.label_ring_timeout),
                    hint = stringResource(R.string.hint_ring),
                    modifier = Modifier.bringIntoViewRequester(ringCardRequester),
                    flashTrigger = ringFlash
                ) {
                    // 预设 chips 单行（同卡2布局）；小屏可横向滑动
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GradChip(stringResource(R.string.chip_ring_15), ringSet && ringTimeout == 15) {
                            ringTimeout = 15; CallSettings.saveRingTimeoutSeconds(context, 15)
                            CallSettings.saveRingSet(context, true); ringSet = true
                            ringSecInput = ""; ringMinInput = ""
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_ring_value, formatDelay(context, 15))
                            )
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_ring_30), ringSet && ringTimeout == 30) {
                            ringTimeout = 30; CallSettings.saveRingTimeoutSeconds(context, 30)
                            CallSettings.saveRingSet(context, true); ringSet = true
                            ringSecInput = ""; ringMinInput = ""
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_ring_value, formatDelay(context, 30))
                            )
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_ring_45), ringSet && ringTimeout == 45) {
                            ringTimeout = 45; CallSettings.saveRingTimeoutSeconds(context, 45)
                            CallSettings.saveRingSet(context, true); ringSet = true
                            ringSecInput = ""; ringMinInput = ""
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_ring_value, formatDelay(context, 45))
                            )
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_ring_60), ringSet && ringTimeout == 60) {
                            ringTimeout = 60; CallSettings.saveRingTimeoutSeconds(context, 60)
                            CallSettings.saveRingSet(context, true); ringSet = true
                            ringSecInput = ""; ringMinInput = ""
                            status = context.getString(
                                R.string.toast_set,
                                context.getString(R.string.sum_ring_value, formatDelay(context, 60))
                            )
                            showBubble(pendingSuffix(status))
                        }
                        GradChip(stringResource(R.string.chip_ring_off), ringSet && ringTimeout == 0) {
                            ringTimeout = 0; CallSettings.saveRingTimeoutSeconds(context, 0)
                            CallSettings.saveRingSet(context, true); ringSet = true
                            ringSecInput = ""; ringMinInput = ""
                            status = context.getString(
                                R.string.toast_set, context.getString(R.string.banner_ring_off)
                            )
                            showBubble(pendingSuffix(status))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // 自定义：秒 / 分 双框占满一行（同卡2布局，互清防冲突）
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FillField(
                            label = stringResource(R.string.field_sec),
                            value = ringSecInput,
                            onValueChange = { text ->
                                ringSecInput = text
                                text.toIntOrNull()?.takeIf { it > 0 }?.let { seconds ->
                                    ringTimeout = seconds; CallSettings.saveRingTimeoutSeconds(context, seconds)
                                    ringMinInput = ""
                                    CallSettings.saveRingSet(context, true); ringSet = true
                                    status = context.getString(
                                        R.string.toast_set,
                                        context.getString(R.string.sum_ring_value, formatDelay(context, seconds))
                                    )
                                    showBubble(pendingSuffix(status))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FillField(
                            label = stringResource(R.string.field_min),
                            value = ringMinInput,
                            onValueChange = { text ->
                                ringMinInput = text
                                text.toIntOrNull()?.takeIf { it > 0 }?.let { minutes ->
                                    ringTimeout = minutes * 60; CallSettings.saveRingTimeoutSeconds(context, minutes * 60)
                                    ringSecInput = ""
                                    CallSettings.saveRingSet(context, true); ringSet = true
                                    status = context.getString(
                                        R.string.toast_set,
                                        context.getString(R.string.sum_ring_value, formatDelay(context, minutes * 60))
                                    )
                                    showBubble(pendingSuffix(status))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // 提示小字
                    Text(
                        stringResource(R.string.ring_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }

                // ---- 卡 4：来电音频（音频行 + 拨号音九宫格）----
                SectionCard(index = "4", title = stringResource(R.string.card_audio), stagger = 4) {
                    // 接听音频行
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(13.dp))
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                answerAudioName.ifBlank { stringResource(R.string.answer_audio_unset) },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                stringResource(R.string.audio_sub),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            stringResource(R.string.action_change),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { showAudioLib = true }
                        )
                        if (answerAudioName.isNotBlank()) {
                            Text(
                                stringResource(R.string.action_clear),
                                color = MaterialTheme.colorScheme.tertiary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    CallSettings.clearAnswerAudio(context)
                                    answerAudioName = ""
                                    status = context.getString(R.string.toast_answer_audio_cleared)
                                    showBubble(status)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.key_sounds_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    // 拨号音九宫格：点击配置，长按已配置项清除
                    val keyRows = listOf(
                        listOf('1', '2', '3'),
                        listOf('4', '5', '6'),
                        listOf('7', '8', '9'),
                        listOf('*', '0', '#')
                    )
                    keyRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            row.forEach { key ->
                                val configured = keySounds.containsKey(key)
                                Box(modifier = Modifier.weight(1f)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (configured) OkGreenContainer
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            pendingKey = key
                                            showAudioLib = true
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        key.toString(),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(
                                                    if (configured) OkGreen
                                                    else MaterialTheme.colorScheme.outlineVariant,
                                                    CircleShape
                                                )
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (configured) stringResource(R.string.key_sound_configured)
                                            else stringResource(R.string.key_sound_unset),
                                            fontSize = 10.sp,
                                            color = if (configured) OkGreen
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                    // 左上角 ×：取消该键已配置的音频（不再长按）
                                    if (configured) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(3.dp)
                                                .size(20.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.error,
                                                    CircleShape
                                                )
                                                .clickable {
                                                    CallSettings.clearKeySound(context, key)
                                                    keySounds = CallSettings.keySounds(context)
                                                    status = context.getString(
                                                        R.string.toast_key_sound_cleared, key.toString()
                                                    )
                                                    showBubble(status)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "×",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(9.dp))
                    }
                }

                // ---- 卡 5：权限设置（已获取/未获取展示，点击跳系统设置，完全由用户开关） ----
                SectionCard(
                    index = "5",
                    title = stringResource(R.string.card_permissions),
                    stagger = 5,
                    hint = stringResource(R.string.perm_hint)
                ) {
                    val permItems: List<Triple<String, Boolean, () -> Unit>> = listOf(
                        Triple(stringResource(R.string.perm_phone), phonePermOk) {
                            openAppDetailsSettings(context)
                        },
                        Triple(stringResource(R.string.perm_contacts), contactsPermOk) {
                            openAppDetailsSettings(context)
                        },
                        Triple(stringResource(R.string.perm_audio), audioPermOk) {
                            openAppDetailsSettings(context)
                        },
                        Triple(stringResource(R.string.perm_account), accountEnabled) {
                            TelecomBridge.openAccountSettings(context)
                        },
                        Triple(stringResource(R.string.perm_alarm), exactAlarmOk) {
                            CallAlarmScheduler.openExactAlarmSettings(context)
                        },
                        Triple(stringResource(R.string.perm_battery), batteryOk) {
                            CallAlarmScheduler.requestIgnoreBatteryOptimizations(context)
                        },
                        Triple(stringResource(R.string.perm_autostart), autoStartDone) {
                            OemAutoStart.openOrAppDetails(context)
                        }
                    )
                    permItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { item.third() }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        if (item.second) OkGreen
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        CircleShape
                                    )
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                item.first,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (item.second) stringResource(R.string.perm_granted)
                                else stringResource(R.string.perm_not_granted),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.second) OkGreen
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(R.string.perm_footer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }

                Spacer(Modifier.height(4.dp))
            }

            // ---- 底部固定区：总结双卡 + 主按钮 ----
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                // 左：来电时间（点击跳到触发时间卡）｜右：响铃时长（点击跳到响铃卡）
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryCard(
                        title = stringResource(R.string.sum_time_title),
                        value = if (!scheduleSet) context.getString(R.string.sum_pending)
                        else when {
                            exactApplied -> context.getString(
                                if (exactTomorrow) R.string.sum_start_exact_tomorrow
                                else R.string.sum_start_exact,
                                compassDisplay
                            )
                            delaySeconds > 0 -> context.getString(
                                R.string.sum_start_delay, formatDelay(context, delaySeconds)
                            )
                            else -> context.getString(R.string.sum_start_now)
                        },
                        icon = Icons.Outlined.Schedule,
                        gradient = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        ),
                        onClick = {
                            timeFlash++
                            scope.launch { timeCardRequester.bringIntoView() }
                        },
                        clearEnabled = scheduleSet,
                        onClear = {
                            CallAlarmScheduler.cancel(context)
                            scheduledAt = 0L; CallSettings.saveScheduledAt(context, 0L)
                            delaySeconds = 10; CallSettings.saveDelaySeconds(context, 10)
                            customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                            scheduleSet = false; CallSettings.saveScheduleSet(context, false)
                            status = context.getString(R.string.toast_cleared_time)
                            showBubble(status)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCard(
                        title = stringResource(R.string.sum_ring_title),
                        value = if (!ringSet) context.getString(R.string.sum_pending)
                        else if (ringTimeout == 0) context.getString(R.string.sum_ring_off)
                        else context.getString(
                            R.string.sum_ring_value, formatDelay(context, ringTimeout)
                        ),
                        icon = Icons.Outlined.AlarmOn,
                        gradient = listOf(
                            MaterialTheme.colorScheme.secondary,
                            Color(0xFF3ECFCF)
                        ),
                        onClick = {
                            ringFlash++
                            scope.launch { ringCardRequester.bringIntoView() }
                        },
                        clearEnabled = ringSet,
                        onClear = {
                            ringTimeout = 45; CallSettings.saveRingTimeoutSeconds(context, 45)
                            ringSecInput = ""; ringMinInput = ""
                            ringSet = false; CallSettings.saveRingSet(context, false)
                            status = context.getString(R.string.toast_cleared_ring)
                            showBubble(status)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                BouncyBox(
                    onClick = {
                        val trimmedNumber = number.trim()
                        if (trimmedNumber.isBlank()) {
                            status = context.getString(R.string.status_need_number)
                            showBubble(status)
                            return@BouncyBox
                        }
                        CallSettings.saveCaller(context, name, trimmedNumber)
                        TelecomBridge.registerAccount(context, CallSettings.providerLabel(context))
                        if (!TelecomBridge.isAccountEnabled(context)) {
                            status = context.getString(R.string.status_account_disabled)
                            showBubble(status)
                            return@BouncyBox
                        }
                        val ok = if (delaySeconds <= 0) {
                            TelecomBridge.placeIncomingCall(context, name, trimmedNumber)
                        } else {
                            val schedOk = CallAlarmScheduler.schedule(
                                context, delaySeconds, name, trimmedNumber
                            )
                            if (schedOk) {
                                // 预约成功 → 设置态同步为"已设置" + 记录已预约（消解"预约成功但卡片仍待设置"）
                                scheduleSet = true
                                CallSettings.saveScheduleSet(context, true)
                                scheduledAt = System.currentTimeMillis() + delaySeconds * 1000L
                                CallSettings.saveScheduledAt(context, scheduledAt)
                                // 首次预约：提示保持后台（划掉任务/省电清理会导致定时失效）
                                if (!CallSettings.bgHintShown(context)) showBgGuard = true
                            }
                            schedOk
                        }
                        status = when {
                            ok && delaySeconds <= 0 -> context.getString(R.string.status_call_triggered)
                            ok -> context.getString(
                                R.string.status_scheduled, delaySeconds, name, trimmedNumber
                            )
                            else -> context.getString(R.string.status_schedule_failed)
                        }
                        showBubble(status)
                        refreshKey++
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                            ),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (delaySeconds > 0) stringResource(R.string.action_call_scheduled)
                        else stringResource(R.string.action_call_now),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (scheduledAt > System.currentTimeMillis()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.sched_keep_bg_hint) + " · 去开启自启动",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { CallAlarmScheduler.openAutoStartSettings(context) },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    BouncyBox(
                        onClick = {
                            CallAlarmScheduler.cancel(context)
                            scheduledAt = 0L; CallSettings.saveScheduledAt(context, 0L)
                            delaySeconds = 10; CallSettings.saveDelaySeconds(context, 10)
                            customSec = ""; customMin = ""; exactApplied = false; exactTomorrow = false; CallSettings.clearExact(context)
                            scheduleSet = false; CallSettings.saveScheduleSet(context, false)
                            status = context.getString(R.string.status_schedule_cancelled)
                            showBubble(status)
                            refreshKey++
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(R.string.action_cancel_schedule),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        // 顶部气泡（设置/清除完成提示，自顶滑入滑出）
        AnimatedVisibility(
            visible = bubbleMsg != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 78.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0xE62A2440), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(
                    bubbleMsg.orEmpty(),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        }
    }

    if (showTimeDialog) {
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text(stringResource(R.string.dialog_set_time)) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelPicker(
                        label = stringResource(R.string.compass_mode_hour),
                        value = compassHour,
                        range = 0..23
                    ) { compassHour = it }
                    Text(
                        ":",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    WheelPicker(
                        label = stringResource(R.string.compass_mode_min),
                        value = compassMin,
                        range = 0..59
                    ) { compassMin = it }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    // 计算目标时刻对应的延迟秒数（已过则顺延一天）
                    val cal = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, compassHour)
                        set(java.util.Calendar.MINUTE, compassMin)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val rawDelay = ((cal.timeInMillis - System.currentTimeMillis()) / 1000L).toInt()
                    val crossDay = rawDelay <= 0
                    val delay = if (crossDay) rawDelay + 24 * 3600 else rawDelay
                    delaySeconds = delay
                    CallSettings.saveDelaySeconds(context, delay)
                    CallSettings.saveScheduleSet(context, true); scheduleSet = true; invalidateScheduledOnChange()
                    exactApplied = true
                    exactTomorrow = crossDay
                    compassDisplay = "%02d:%02d".format(compassHour, compassMin)
                    CallSettings.saveExact(
                        context,
                        System.currentTimeMillis() + delay * 1000L,
                        compassDisplay,
                        crossDay
                    )
                    status = context.getString(
                        if (crossDay) R.string.compass_applied_tomorrow
                        else R.string.compass_applied,
                        compassDisplay
                    )
                    showBubble(pendingSuffix(status))
                    showTimeDialog = false
                }) { Text(stringResource(R.string.compass_apply)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimeDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    if (showAudioLib) {
        AudioLibraryDialog(
            onPick = { uri, name ->
                showAudioLib = false
                val pk = pendingKey
                pendingKey = null
                if (pk != null) {
                    CallSettings.setKeySound(context, pk, uri.toString())
                    keySounds = CallSettings.keySounds(context)
                    status = context.getString(R.string.toast_key_sound_set, pk.toString(), name)
                } else {
                    CallSettings.saveAnswerAudio(context, uri.toString(), name)
                    answerAudioName = name
                    status = context.getString(R.string.toast_answer_audio_set, name)
                }
                showBubble(status)
            },
            onBrowse = {
                showAudioLib = false
                audioPicker.launch(arrayOf("audio/*"))
            },
            onDismiss = {
                showAudioLib = false
                pendingKey = null
            }
        )
    }

    if (showBgGuard) {
        AlertDialog(
            onDismissRequest = {
                showBgGuard = false
                CallSettings.saveBgHintShown(context)
            },
            shape = RoundedCornerShape(20.dp),
            title = { Text(stringResource(R.string.bg_guard_title)) },
            text = { Text(stringResource(R.string.bg_guard_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    showBgGuard = false
                    CallSettings.saveBgHintShown(context)
                    if (!CallAlarmScheduler.isIgnoringBatteryOptimizations(context)) {
                        CallAlarmScheduler.requestIgnoreBatteryOptimizations(context)
                    } else {
                        CallAlarmScheduler.openAutoStartSettings(context)
                    }
                }) { Text(stringResource(R.string.bg_guard_go)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showBgGuard = false
                    CallSettings.saveBgHintShown(context)
                }) { Text(stringResource(R.string.bg_guard_ok)) }
            }
        )
    }

    if (showContactPicker) {
        ContactPickerDialog(
            contacts = contacts,
            onPick = { entry ->
                name = entry.name
                number = entry.number
                showContactPicker = false
                status = context.getString(
                    R.string.toast_contact_picked, entry.name, entry.number
                )
                showBubble(status)
            },
            onDismiss = { showContactPicker = false }
        )
    }
}

/** 浮动标签输入框：label 未输入时居于框内，聚焦/有值时上浮至左上边线（Stringers 微交互）。 */
@Composable
private fun FloatingLabelField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val floated = focused || value.isNotEmpty()
    val reduceMotion = rememberReduceMotion()
    val specDp = if (reduceMotion) tween<Dp>(0) else tween<Dp>(190, easing = FastOutSlowInEasing)
    val specF = if (reduceMotion) tween<Float>(0) else tween<Float>(190, easing = FastOutSlowInEasing)
    val specC = if (reduceMotion) tween<Color>(0) else tween<Color>(190, easing = FastOutSlowInEasing)
    val labelY by animateDpAsState(
        targetValue = if (floated) (-8).dp else 18.dp,
        animationSpec = specDp, label = "floatLabelY"
    )
    val labelX by animateDpAsState(
        targetValue = if (floated) 8.dp else 16.dp,
        animationSpec = specDp, label = "floatLabelX"
    )
    val labelScale by animateFloatAsState(
        targetValue = if (floated) 0.78f else 1f,
        animationSpec = specF, label = "floatLabelScale"
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            floated && focused -> MaterialTheme.colorScheme.primary
            floated -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
        },
        animationSpec = specC, label = "floatLabelColor"
    )

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(11.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            )
        )
        Text(
            text = label,
            fontSize = 15.sp,
            color = labelColor,
            fontWeight = if (floated) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier
                .offset(x = labelX, y = labelY)
                .graphicsLayer {
                    scaleX = labelScale
                    scaleY = labelScale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .background(
                    if (floated) MaterialTheme.colorScheme.surface else Color.Transparent,
                    RoundedCornerShape(4.dp)
                )
                .padding(horizontal = if (floated) 4.dp else 0.dp)
        )
    }
}

/** 区块卡片：小方块编号徽章 + 标题 + 可选右侧 hint + 交错入场。 */
@Composable
private fun SectionCard(
    index: String,
    title: String,
    hint: String? = null,
    stagger: Int = 0,
    modifier: Modifier = Modifier,
    flashTrigger: Int = 0,
    content: @Composable () -> Unit
) {
    // 跳转定位时卡片边框脉冲闪烁 3 次
    val flashAlpha = remember { Animatable(0f) }
    LaunchedEffect(flashTrigger) {
        if (flashTrigger > 0) {
            flashAlpha.snapTo(0f)
            repeat(3) {
                flashAlpha.animateTo(1f, tween(150))
                flashAlpha.animateTo(0f, tween(230))
            }
        }
    }
    StaggerIn(index = stagger) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = flashAlpha.value),
                    shape = RoundedCornerShape(16.dp)
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            index,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(7.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (hint != null) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

@Composable
private fun ContactPickerDialog(
    contacts: List<ContactsHelper.ContactEntry>,
    onPick: (ContactsHelper.ContactEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        if (query.isBlank()) contacts
        else contacts.filter {
            it.name.contains(query, ignoreCase = true) || it.number.contains(query)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.dialog_pick_contact)) },
        text = {
            Column {
                Text(
                    stringResource(R.string.privacy_contacts_local),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.dialog_search_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    items(filtered) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onPick(entry) }
                            ) {
                                Text(entry.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    entry.number,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_cancel)) }
        }
    )
}

/** 竖向滚轮选择器（自行实现）：3 行可视、吸附滚动、中间高亮、触觉反馈。 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun WheelPicker(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    val itemHeight = 40.dp
    val itemHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemHeight.toPx() }.toInt()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(value - range.first)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val snapFling = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(listState)

    // 外部值变化 → 同步滚轮位置
    LaunchedEffect(value) {
        val target = (value - range.first).coerceIn(0, range.last - range.first)
        if ((listState.firstVisibleItemIndex - target).let { kotlin.math.abs(it) } > 1) {
            listState.scrollToItem(target)
        }
    }
    // 滚动 → 计算选中项回调
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow {
            listState.firstVisibleItemIndex +
                if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2) 1 else 0
        }.collect { index ->
            val selected = range.first + index.coerceIn(0, range.last - range.first)
            if (selected != value) {
                haptics.performHapticFeedback(
                    androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                )
                onValueChange(selected)
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(itemHeight * 3)
        ) {
        androidx.compose.foundation.lazy.LazyColumn(
            state = listState,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = itemHeight),
            flingBehavior = snapFling
        ) {
            items(range.count()) { index ->
                val displayed = range.first + index
                val isSelected = displayed == value
                Text(
                    text = displayed.toString().padStart(2, '0'),
                    fontSize = if (isSelected) 20.sp else 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .height(itemHeight)
                        .padding(vertical = 4.dp)
                )
            }
        }
        // 中央选中高亮条
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .height(itemHeight)
                .fillMaxWidth()
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    RoundedCornerShape(14.dp)
                )
        )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

private fun hasPermissions(context: android.content.Context, vararg perms: String): Boolean =
    perms.all {
        androidx.core.content.ContextCompat.checkSelfPermission(context, it) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

private fun openAppDetailsSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(android.net.Uri.parse("package:" + context.packageName))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/** 时长格式化：<60 → 秒；整分钟 → 分钟；其余 → 分+秒。 */
private fun formatDelay(context: android.content.Context, seconds: Int): String = when {
    seconds < 60 -> context.getString(R.string.unit_sec, seconds)
    seconds % 60 == 0 -> context.getString(R.string.unit_min, seconds / 60)
    else -> context.getString(R.string.unit_min_sec, seconds / 60, seconds % 60)
}

/** 底部总结双卡：标题+值+图标，点击平滑滚动到对应功能区。 */
@Composable
private fun SummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    onClear: () -> Unit,
    clearEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    BouncyBox(
        onClick = onClick,
        modifier = modifier
            .background(Brush.linearGradient(gradient), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    value,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            // 清除按钮：重置该项为"待设置"（内层点击不触发卡片跳转）；待设置时禁用
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        Color.White.copy(alpha = if (clearEnabled) 0.22f else 0.10f),
                        CircleShape
                    )
                    .clickable(enabled = clearEnabled) { onClear() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_clear),
                    tint = Color.White.copy(alpha = if (clearEnabled) 1f else 0.4f),
                    modifier = Modifier.size(13.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull().orEmpty().ifBlank { context.getString(com.mq7.fakecall.R.string.audio_picked) }
}
