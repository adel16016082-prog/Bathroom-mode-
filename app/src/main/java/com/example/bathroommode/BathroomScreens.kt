package com.example.bathroommode

import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val DeepBlack = Color(0xFF06080D)
private val MidnightBlue = Color(0xFF0C1629)
private val CardSurface = Color(0xFF111C33)
private val AccentBlue = Color(0xFF3B82F6)
private val MutedText = Color(0xFF94A3B8)
private val PrimaryText = Color(0xFFF8FAFC)
private val DangerRed = Color(0xFFEF4444)

private const val PREFS_NAME = "bathroom_mode_prefs"
private const val KEY_MUTE_MEDIA = "mute_media"
private const val KEY_MUTE_NOTIFICATIONS = "mute_notifications"
private const val KEY_ENABLE_DND = "enable_dnd"
private const val KEY_DEFAULT_MINUTES = "default_minutes"

fun loadSavedSettings(context: Context): ModeSettings {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return ModeSettings(
        muteMedia = prefs.getBoolean(KEY_MUTE_MEDIA, true),
        muteNotifications = prefs.getBoolean(KEY_MUTE_NOTIFICATIONS, true),
        enableDnd = prefs.getBoolean(KEY_ENABLE_DND, true),
        defaultMinutes = prefs.getInt(KEY_DEFAULT_MINUTES, 10)
    )
}

fun saveSettingsLocally(context: Context, settings: ModeSettings) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
        .putBoolean(KEY_MUTE_MEDIA, settings.muteMedia)
        .putBoolean(KEY_MUTE_NOTIFICATIONS, settings.muteNotifications)
        .putBoolean(KEY_ENABLE_DND, settings.enableDnd)
        .putInt(KEY_DEFAULT_MINUTES, settings.defaultMinutes)
        .apply()
}

@Composable
fun BathroomModeApp(controller: BathroomModeController) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(loadSavedSettings(context)) }
    var isActive by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(settings.defaultMinutes * 60) }
    var showSettings by remember { mutableStateOf(false) }
    var hasDndPermission by remember { mutableStateOf(controller.hasDndPermission()) }

    LaunchedEffect(showSettings, isActive) {
        hasDndPermission = controller.hasDndPermission()
    }

    LaunchedEffect(isActive, remainingSeconds) {
        if (isActive) {
            if (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            } else {
                isActive = false
                controller.deactivate()
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(MidnightBlue, DeepBlack)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            if (showSettings) {
                SettingsScreen(
                    settings = settings,
                    hasDndPermission = hasDndPermission,
                    onRequestDndPermission = {
                        controller.openDndSettings()
                    },
                    onSave = { updated ->
                        settings = updated
                        saveSettingsLocally(context, updated)
                        if (!isActive) {
                            remainingSeconds = updated.defaultMinutes * 60
                        }
                        showSettings = false
                    },
                    onBack = {
                        showSettings = false
                    }
                )
            } else {
                MainModeScreen(
                    settings = settings,
                    isActive = isActive,
                    remainingSeconds = remainingSeconds,
                    hasDndPermission = hasDndPermission,
                    onOpenSettings = { showSettings = true },
                    onStartMode = {
                        hasDndPermission = controller.hasDndPermission()
                        remainingSeconds = settings.defaultMinutes * 60
                        controller.activate(settings)
                        isActive = true
                    },
                    onStopMode = {
                        isActive = false
                        controller.deactivate()
                        remainingSeconds = settings.defaultMinutes * 60
                    }
                )
            }
        }
    }
}

@Composable
private fun MainModeScreen(
    settings: ModeSettings,
    isActive: Boolean,
    remainingSeconds: Int,
    hasDndPermission: Boolean,
    onOpenSettings: () -> Unit,
    onStartMode: () -> Unit,
    onStopMode: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "وضع الحمام",
                    color = PrimaryText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isActive) "الوضع نشط الآن" else "جاهز لكتم الأصوات والتنبيهات",
                    color = if (isActive) AccentBlue else MutedText,
                    fontSize = 14.sp
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CardSurface)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "الإعدادات",
                    tint = PrimaryText
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .clip(CircleShape)
                    .background(CardSurface),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isActive) formatSeconds(remainingSeconds) else "${settings.defaultMinutes}:00",
                        color = PrimaryText,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isActive) "الوقت المتبقي" else "مدة المؤقت الافتراضية",
                        color = MutedText,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if ((settings.enableDnd || settings.muteNotifications) && !hasDndPermission) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "لتفعيل وضع عدم الإزعاج وكتم الإشعارات بدقة، يُفضّل منح صلاحية الوصول لسياسة الإشعارات من الإعدادات.",
                            color = MutedText,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusLine(
                        icon = Icons.Outlined.VolumeOff,
                        label = "كتم الوسائط وإيقاف الصوت",
                        enabled = settings.muteMedia
                    )
                    StatusLine(
                        icon = Icons.Outlined.NotificationsOff,
                        label = "كتم الإشعارات",
                        enabled = settings.muteNotifications
                    )
                    StatusLine(
                        icon = Icons.Outlined.DoNotDisturbOn,
                        label = "عدم الإزعاج (مع احترام مكالمات الطوارئ)",
                        enabled = settings.enableDnd
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            if (!isActive) {
                Button(
                    onClick = onStartMode,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "دخول الحمام",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onStopMode,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "خروج / إنهاء الوضع",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "يعمل محليًا على جهازك دون قراءة محتوى التطبيقات أو جمع بيانات.",
                color = MutedText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StatusLine(
    icon: ImageVector,
    label: String,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) AccentBlue else MutedText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                color = if (enabled) PrimaryText else MutedText,
                fontSize = 14.sp
            )
        }
        Text(
            text = if (enabled) "مفعّل" else "معطّل",
            color = if (enabled) AccentBlue else MutedText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SettingsScreen(
    settings: ModeSettings,
    hasDndPermission: Boolean,
    onRequestDndPermission: () -> Unit,
    onSave: (ModeSettings) -> Unit,
    onBack: () -> Unit
) {
    var muteMedia by remember { mutableStateOf(settings.muteMedia) }
    var muteNotifications by remember { mutableStateOf(settings.muteNotifications) }
    var enableDnd by remember { mutableStateOf(settings.enableDnd) }
    var defaultMinutes by remember { mutableIntStateOf(settings.defaultMinutes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "إعدادات وضع الحمام",
                color = PrimaryText,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            SettingSwitchCard(
                title = "كتم صوت الوسائط",
                subtitle = "طلب تركيز الصوت وكتم صوت الوسائط عند التفعيل",
                checked = muteMedia,
                onCheckedChange = { muteMedia = it }
            )

            SettingSwitchCard(
                title = "كتم الإشعارات",
                subtitle = "كتم صوت الإشعارات والوضع الصامت عند الإمكان",
                checked = muteNotifications,
                onCheckedChange = { muteNotifications = it }
            )

            SettingSwitchCard(
                title = "تفعيل وضع عدم الإزعاج",
                subtitle = "تفعيل وضع الأولويات مع الإبقاء على تنبيهات الطوارئ",
                checked = enableDnd,
                onCheckedChange = { enableDnd = it }
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "مدة المؤقت الافتراضية",
                            color = PrimaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$defaultMinutes دقيقة",
                            color = AccentBlue,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = defaultMinutes.toFloat(),
                        onValueChange = { defaultMinutes = it.toInt().coerceIn(1, 60) },
                        valueRange = 1f..60f,
                        colors = SliderDefaults.colors(
                            thumbColor = AccentBlue,
                            activeTrackColor = AccentBlue,
                            inactiveTrackColor = DeepBlack
                        )
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "صلاحية عدم الإزعاج (Do Not Disturb)",
                        color = PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hasDndPermission) {
                            "الصلاحية ممنوحة للتطبيق."
                        } else {
                            "غير ممنوحة بعد؛ اضغط لفتح إعدادات أندرويد ومنحها."
                        },
                        color = if (hasDndPermission) AccentBlue else MutedText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRequestDndPermission,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "فتح إعدادات الصلاحية",
                            color = PrimaryText
                  
