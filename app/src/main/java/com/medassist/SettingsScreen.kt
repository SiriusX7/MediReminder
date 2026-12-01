package com.medassist

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat

@Composable
fun SettingsScreen(
    dataManager: DataManager? = null,
    onLanguageChange: ((String) -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onThemeModeChange: ((String) -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val dm = remember { dataManager ?: DataManager(context) }
    val cs = MaterialTheme.colorScheme

    var voiceRemindersEnabled by remember { mutableStateOf(dm.isVoiceRemindersEnabled()) }
    var soundEnabled by remember { mutableStateOf(dm.isSoundEnabled()) }
    var languageCode by remember {
        val saved = dm.getLanguageCode()
        mutableStateOf(if (saved == "system" || saved == "te") "en" else saved)
    }

    var showDisclaimerDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    fun sendTestNotification() {
        val channelId = "medassist_test_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "MedAssist Dose Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Dose reminder test notifications"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Test Dose Reminder")
            .setContentText("This is a test dose alert from MedAssist.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(999, notification)
        Toast.makeText(context, "Test notification sent to status bar", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Account & Profile Card
        item {
            val currentUser = AuthManager.getCurrentUser()
            SettingsSectionCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUser?.email ?: "Signed in user",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Text(
                                text = "UID: ${currentUser?.uid?.take(12) ?: "N/A"}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                    OutlinedButton(
                        onClick = {
                            AuthManager.signOut()
                            onSignOut?.invoke()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = cs.error
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, cs.error.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out & Switch Account", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Reminders & Notifications
        item {
            SettingsSectionGroup(title = stringResource(R.string.category_reminders)) {
                // Voice Reminders
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingItemLead(
                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
                            title = stringResource(R.string.setting_voice_reminders),
                            subtitle = stringResource(R.string.setting_voice_desc),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = voiceRemindersEnabled,
                            onCheckedChange = {
                                voiceRemindersEnabled = it
                                dm.setVoiceRemindersEnabled(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = cs.onPrimary,
                                checkedTrackColor = cs.primary
                            )
                        )
                    }

                    if (voiceRemindersEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                VoiceReminderManager.speakText(context, "This is a test voice reminder for MedAssist.")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_test_voice), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                // Sound Chime
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingItemLead(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(R.string.setting_sound),
                        subtitle = stringResource(R.string.setting_sound_desc),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = {
                            soundEnabled = it
                            dm.setSoundEnabled(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = cs.onPrimary,
                            checkedTrackColor = cs.primary
                        )
                    )
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                // Test Local Notifications
                SettingActionRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = stringResource(R.string.setting_local_notifications),
                    subtitle = stringResource(R.string.setting_local_desc),
                    onClick = { sendTestNotification() }
                )
            }
        }

        // 4. Regional & Language Settings
        item {
            SettingsSectionGroup(title = "Language Preferences") {
                // Language Selection
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingItemLead(
                        icon = Icons.Outlined.Language,
                        title = stringResource(R.string.setting_language),
                        subtitle = stringResource(R.string.setting_language_desc)
                    )

                    val langOptions = listOf("en" to "English", "hi" to "हिंदी", "pa" to "ਪੰਜਾਬੀ")
                    val selectedLangIndex = langOptions.indexOfFirst { it.first == languageCode }.coerceAtLeast(0)

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        langOptions.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = index == selectedLangIndex,
                                onClick = {
                                    languageCode = option.first
                                    dm.setLanguageCode(option.first)
                                    LocaleHelper.applyLanguage(context, option.first)
                                    onLanguageChange?.invoke(option.first)
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = langOptions.size)
                            ) {
                                Text(option.second, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 5. About & Support
        item {
            SettingsSectionGroup(title = stringResource(R.string.category_about)) {
                // Feedback
                SettingActionRow(
                    icon = Icons.Outlined.Feedback,
                    title = stringResource(R.string.setting_feedback),
                    subtitle = stringResource(R.string.setting_feedback_desc),
                    onClick = { showFeedbackDialog = true }
                )

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                // Disclaimer
                SettingActionRow(
                    icon = Icons.Outlined.Shield,
                    title = stringResource(R.string.setting_disclaimer),
                    subtitle = stringResource(R.string.setting_disclaimer_desc),
                    onClick = { showDisclaimerDialog = true }
                )

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                // App Version
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingItemLead(
                        icon = Icons.Outlined.Info,
                        title = stringResource(R.string.setting_version),
                        subtitle = stringResource(R.string.version_text),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = cs.surfaceContainerHigh,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "v1.0.0",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    // Disclaimer Dialog
    if (showDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showDisclaimerDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = cs.primary) },
            title = { Text("Clinical Safety Disclaimer") },
            text = {
                Text(
                    "MedAssist is a medication reminder and educational tool. AI extraction and search may contain errors. Always verify medicine information against your original prescription before scheduling.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showDisclaimerDialog = false }) {
                    Text("I Understand")
                }
            }
        )
    }

    // Feedback Dialog
    if (showFeedbackDialog) {
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = { Icon(Icons.Outlined.Feedback, contentDescription = null, tint = cs.primary) },
            title = { Text("Send Feedback") },
            text = {
                Text(
                    "Thank you for helping us improve MedAssist! You can share bug reports or feature suggestions with our development team.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = {
                    showFeedbackDialog = false
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:support@medassist.app?subject=MedAssist%20Feedback")
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Feedback registered. Thank you!", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Open Email")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = cs.primary,
            modifier = Modifier.padding(start = 4.dp)
        )
        SettingsSectionCard(content = content)
    }
}

@Composable
private fun SettingsSectionCard(
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = { Column { content() } }
    )
}

@Composable
private fun SettingItemLead(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(cs.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingItemLead(
            icon = icon,
            title = title,
            subtitle = subtitle,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}
