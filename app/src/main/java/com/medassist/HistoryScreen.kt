package com.medassist

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayAdherenceSummary(
    val dateString: String,
    val displayLabel: String,
    val dayInitial: String,
    val isToday: Boolean,
    val totalScheduled: Int,
    val takenCount: Int,
    val skippedCount: Int,
    val pendingCount: Int,
    val adherencePercent: Int?,
    val takenMedNames: List<String>,
    val skippedMedNames: List<String>,
    val pendingMedNames: List<String>,
)

@Composable
fun HistoryScreen(
    medicines: List<Medicine>,
    patientProfile: UserProfile? = null,
    isCaregiver: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    val lowStockMeds = remember(medicines) {
        medicines.filter { it.stock <= it.refillAt }
    }

    val sevenDaySummaries = remember(medicines) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val displayFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        val initialFormat = SimpleDateFormat("EEEEE", Locale.getDefault())

        val dates = (0..6).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val dateStr = dateFormat.format(cal.time)
            val displayLabel = if (daysAgo == 0) "Today"
            else if (daysAgo == 1) "Yesterday"
            else displayFormat.format(cal.time)

            val initial = initialFormat.format(cal.time).uppercase()
            val isToday = daysAgo == 0

            val scheduledForDay = medicines.filter { isMedicineScheduledOnDate(it, cal) }

            val takenMedNames = mutableListOf<String>()
            val skippedMedNames = mutableListOf<String>()
            val pendingMedNames = mutableListOf<String>()

            var takenCountForDay = 0
            var skippedCountForDay = 0
            var pendingCountForDay = 0

            scheduledForDay.forEach { med ->
                val count = med.dosesPerDay.coerceAtLeast(1)
                val times = med.doseTimes.ifEmpty { listOf(med.time24) }
                for (idx in 0 until count) {
                    val t = times.getOrElse(idx) { med.time24 }
                    val slotLabel = if (count > 1) "${med.name} (Dose ${idx + 1} of $count)" else med.name
                    val isTaken = med.isDoseTaken(cal, idx, t)
                    val isSkipped = med.isDoseSkipped(cal, idx, t)

                    if (isTaken) {
                        takenCountForDay++
                        takenMedNames.add(slotLabel)
                    } else if (isSkipped) {
                        skippedCountForDay++
                        skippedMedNames.add(slotLabel)
                    } else {
                        pendingCountForDay++
                        pendingMedNames.add(slotLabel)
                    }
                }
            }

            val totalDosesForDay = takenCountForDay + skippedCountForDay + pendingCountForDay
            val percent = if (totalDosesForDay > 0) ((takenCountForDay.toFloat() / totalDosesForDay.toFloat()) * 100).toInt() else null

            DayAdherenceSummary(
                dateString = dateStr,
                displayLabel = displayLabel,
                dayInitial = initial,
                isToday = isToday,
                totalScheduled = totalDosesForDay,
                takenCount = takenCountForDay,
                skippedCount = skippedCountForDay,
                pendingCount = pendingCountForDay,
                adherencePercent = percent,
                takenMedNames = takenMedNames,
                skippedMedNames = skippedMedNames,
                pendingMedNames = pendingMedNames
            )
        }
        dates
    }

    val overallTaken = sevenDaySummaries.sumOf { it.takenCount }
    val overallTotal = sevenDaySummaries.sumOf { it.totalScheduled }
    val overallSkipped = sevenDaySummaries.sumOf { it.skippedCount }
    val overallPercent = if (overallTotal > 0) ((overallTaken.toFloat() / overallTotal.toFloat()) * 100).toInt() else 100

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Caregiver Quick Contact Banner
        if (isCaregiver && patientProfile != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Caregiver Quick Contact",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val phone = patientProfile.emergencyContact.trim().ifEmpty { "112" }
                                    val intent = Intent(Intent.ACTION_DIAL).apply { data = Uri.parse("tel:$phone") }
                                    try { context.startActivity(intent) } catch (_: Exception) {}
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Call", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = {
                                    val phone = patientProfile.caregiverPhone.ifEmpty { patientProfile.emergencyContact }
                                    val intent = Intent(Intent.ACTION_SENDTO).apply { data = Uri.parse("smsto:$phone") }
                                    try { context.startActivity(intent) } catch (_: Exception) {}
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SMS", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = {
                                    val reportText = "MedAssist Adherence Report for ${patientProfile.firstName}:\nOverall Score: $overallPercent%\nTaken: $overallTaken / $overallTotal doses\nSkipped: $overallSkipped doses."
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TEXT, reportText)
                                        type = "text/plain"
                                    }
                                    try { context.startActivity(Intent.createChooser(sendIntent, "Share Adherence Report")) } catch (_: Exception) {}
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Low Stock Warning Banner
        if (lowStockMeds.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cs.errorContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Warning, contentDescription = null, tint = cs.error, modifier = Modifier.size(24.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Low Stock Alert (${lowStockMeds.size} medicines)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onErrorContainer
                            )
                            val names = lowStockMeds.joinToString(", ") { "${it.name} (${it.stock} left)" }
                            Text(
                                text = "Refill needed soon for: $names",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // 1. Enhanced Hero 7-Day Adherence Overview Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Analytics,
                                    contentDescription = null,
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isCaregiver) "Patient Adherence Score" else stringResource(R.string.adherence_score_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cs.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "$overallTaken of $overallTotal doses completed ($overallSkipped skipped)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = if (overallPercent >= 80) cs.primary else cs.surfaceContainerHigh,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "$overallPercent%",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black,
                                color = if (overallPercent >= 80) cs.onPrimary else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (overallPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = cs.primary,
                        trackColor = cs.surfaceContainerHigh,
                    )

                    // 7-Day Progress Circles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        sevenDaySummaries.reversed().forEach { summary ->
                            val isCompleted = (summary.adherencePercent ?: 0) >= 100 && summary.totalScheduled > 0
                            val isPartial = (summary.adherencePercent ?: 0) in 1..99

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                summary.isToday -> cs.primary
                                                isCompleted -> cs.primaryContainer
                                                isPartial -> cs.surfaceContainerHigh
                                                else -> cs.surfaceContainerHighest
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${summary.takenCount}/${summary.totalScheduled}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            summary.isToday -> cs.onPrimary
                                            isCompleted -> cs.onPrimaryContainer
                                            else -> cs.onSurfaceVariant
                                        }
                                    )
                                }
                                Text(
                                    text = if (summary.isToday) "Today" else summary.dayInitial,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (summary.isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (summary.isToday) cs.primary else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Smart Health Insight Banner
        item {
            val insightMessage = when {
                overallPercent >= 100 -> "🌟 Perfect Adherence! 100% of doses taken over the last 7 days. Excellent consistency for optimal therapeutic effect."
                overallPercent >= 80 -> "👍 Great Progress! You've completed $overallPercent% of your doses this week. Keep up the consistent routine."
                overallPercent >= 50 -> "💡 Fair Consistency ($overallPercent%). Setting alarms or enabling voice reminders can help you avoid missing doses."
                else -> "⚠️ Dosing Attention Needed. Overall completion is $overallPercent%. Timely medication intake is crucial for effective treatment."
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Health Insight",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = insightMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Section Title
        item {
            Text(
                text = stringResource(R.string.daily_adherence_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.primary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        // 4. Daily History List Cards
        items(sevenDaySummaries) { summary ->
            DailyAdherenceCard(summary = summary)
        }
    }
}

@Composable
private fun DailyAdherenceCard(summary: DayAdherenceSummary) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(
            containerColor = if (summary.isToday) cs.surfaceContainerHigh else cs.surfaceContainerLow
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = summary.displayLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    if (summary.isToday) {
                        Surface(
                            color = cs.primary,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "TODAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (summary.adherencePercent != null) {
                    Surface(
                        color = if (summary.adherencePercent >= 80) cs.primaryContainer else cs.surfaceContainerHigh,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${summary.adherencePercent}% Adherence",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (summary.adherencePercent >= 80) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Surface(
                        color = cs.surfaceContainerHighest,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "No doses",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Summary Dose Line
            Text(
                text = if (summary.totalScheduled > 0) {
                    "${summary.takenCount} of ${summary.totalScheduled} doses taken" +
                            if (summary.skippedCount > 0) " (${summary.skippedCount} skipped)" else ""
                } else {
                    "No medicines scheduled for this date"
                },
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            // Mini Progress Bar
            if (summary.totalScheduled > 0) {
                val progress = (summary.takenCount.toFloat() / summary.totalScheduled.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = cs.primary,
                    trackColor = cs.surfaceContainerHighest
                )
            }

            // Expandable Medicine Name Breakdown
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

                    if (summary.takenMedNames.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Taken: ${summary.takenMedNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                        }
                    }

                    if (summary.skippedMedNames.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = null, tint = cs.error, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Skipped: ${summary.skippedMedNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.error
                            )
                        }
                    }

                    if (summary.pendingMedNames.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Pending: ${summary.pendingMedNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
