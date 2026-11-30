package com.medassist

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.zIndex
import androidx.compose.ui.zIndex
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material3.Switch
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import android.widget.Toast
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medassist.ui.theme.MedAssistTheme
import com.medassist.ui.theme.Success
import com.medassist.ui.theme.SuccessContainer
import kotlinx.coroutines.delay

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission is granted
        } else {
            // Explain to the user that the feature is unavailable
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // Granted
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dataManager = DataManager(applicationContext)
        
        val langCode = dataManager.getLanguageCode()
        LocaleHelper.getLocale(langCode).let { locale ->
            VoiceReminderManager.setLanguage(locale)
        }

        askNotificationPermission()
        AlarmScheduler.scheduleAll(applicationContext)

        setContent {
            var appThemeMode by remember { mutableStateOf(dataManager.getThemeMode()) }
            var currentUser by remember { mutableStateOf(AuthManager.getCurrentUser()) }
            var isCheckingProfile by remember { mutableStateOf(false) }
            var needsProfileSetup by remember { mutableStateOf(false) }
            var pendingChosenRole by remember { mutableStateOf<UserRole?>(null) }

            LaunchedEffect(currentUser) {
                val user = currentUser
                if (user != null) {
                    val uid = user.uid
                    if (dataManager.isProfileSetup(uid)) {
                        val chosen = pendingChosenRole
                        if (chosen != null) {
                            val currentProfile = dataManager.loadUserProfile(uid)
                            if (currentProfile.role != chosen) {
                                val updatedProfile = currentProfile.copy(role = chosen)
                                dataManager.saveUserProfile(updatedProfile, uid, syncToCloud = true)
                            }
                            pendingChosenRole = null
                        }
                        needsProfileSetup = false
                        isCheckingProfile = false
                    } else {
                        isCheckingProfile = true
                        FirestoreSyncManager.fetchProfile(uid) { remoteProfile ->
                            if (remoteProfile != null) {
                                val chosen = pendingChosenRole
                                val finalProfile = if (chosen != null) remoteProfile.copy(role = chosen) else remoteProfile
                                dataManager.saveUserProfile(finalProfile, uid, syncToCloud = (chosen != null))
                                dataManager.markProfileSetup(uid)
                                pendingChosenRole = null
                                FirestoreSyncManager.fetchMedicines(uid) { remoteMeds ->
                                    dataManager.saveMedicines(remoteMeds, uid, syncToCloud = false)
                                    needsProfileSetup = false
                                    isCheckingProfile = false
                                }
                            } else {
                                needsProfileSetup = true
                                isCheckingProfile = false
                            }
                        }
                    }
                } else {
                    isCheckingProfile = false
                    needsProfileSetup = false
                    pendingChosenRole = null
                }
            }

            MedAssistTheme(themeMode = appThemeMode) {
                var showSplash by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    delay(1_400)
                    showSplash = false
                }
                if (showSplash) {
                    MedAssistSplashScreen()
                } else if (currentUser == null) {
                    LoginScreen(
                        onLoginSuccess = { chosenRole ->
                            pendingChosenRole = chosenRole
                            currentUser = AuthManager.getCurrentUser()
                        }
                    )
                } else if (isCheckingProfile) {
                    ProfileLoadingScreen()
                } else if (needsProfileSetup) {
                    val uid = currentUser?.uid ?: ""
                    ProfileSetupScreen(
                        initialRole = pendingChosenRole ?: UserRole.PATIENT,
                        onProfileCompleted = { profile ->
                            dataManager.saveUserProfile(profile, uid, syncToCloud = true)
                            if (uid.isNotBlank()) dataManager.markProfileSetup(uid)
                            needsProfileSetup = false
                            pendingChosenRole = null
                        },
                        onCancel = {
                            AuthManager.signOut()
                            currentUser = null
                            needsProfileSetup = false
                            isCheckingProfile = false
                            pendingChosenRole = null
                        }
                    )
                } else {
                    MedAssistApp(
                        dataManager = dataManager,
                        onThemeModeChange = { appThemeMode = it },
                        onSignOut = {
                            currentUser = null
                            needsProfileSetup = false
                            isCheckingProfile = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileLoadingScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Syncing profile data...",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun MedAssistSplashScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(112.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    tonalElevation = 6.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Medication,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "MedAssist",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Medicine reminders, made simple",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.76f),
                )
            }
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp)
                    .size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        }
    }
}

private fun Context.findActivityOwner(): ActivityResultRegistryOwner? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is ActivityResultRegistryOwner) return ctx
        ctx = ctx.baseContext
    }
    return ctx as? ActivityResultRegistryOwner
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedAssistApp(
    dataManager: DataManager,
    onThemeModeChange: ((String) -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var appLanguage by remember { mutableStateOf(dataManager.getLanguageCode()) }
    val localizedContext = remember(appLanguage) {
        LocaleHelper.getLocalizedContext(context, appLanguage)
    }

    val activityOwner = remember(context) { context.findActivityOwner() }
    val compositionProviders = remember(localizedContext, activityOwner) {
        val list = mutableListOf<ProvidedValue<*>>(LocalContext provides localizedContext)
        if (activityOwner != null) {
            list.add(LocalActivityResultRegistryOwner provides activityOwner)
        }
        list.toTypedArray()
    }

    CompositionLocalProvider(*compositionProviders) {
        val currentUid = AuthManager.getCurrentUser()?.uid ?: "default_user"
        var userProfile by remember(currentUid) { mutableStateOf(dataManager.loadUserProfile(currentUid)) }
        val isCaregiver = userProfile.role == UserRole.CAREGIVER

        var caregiverPatients by remember(currentUid) {
            mutableStateOf(dataManager.getCaregiverLinkedPatients(currentUid))
        }
        var selectedPatientIndex by remember(currentUid) { mutableStateOf(0) }
        var showPatientSelectionDialog by remember { mutableStateOf(false) }

        val activeTargetUid = if (isCaregiver && caregiverPatients.isNotEmpty()) {
            caregiverPatients[selectedPatientIndex.coerceIn(0, caregiverPatients.lastIndex)].patientUid
        } else {
            currentUid
        }

        val activePatientProfile = remember(activeTargetUid) { dataManager.loadUserProfile(activeTargetUid) }

        var selectedCalendar by remember { mutableStateOf(Calendar.getInstance()) }
        var tab by remember { mutableStateOf("Today") }

        BackHandler(enabled = tab != "Today") {
            tab = "Today"
        }

        var nextId by remember(activeTargetUid) { mutableStateOf(dataManager.loadNextId(activeTargetUid)) }
        val savedMedicines = remember(activeTargetUid) { dataManager.loadMedicines(activeTargetUid) }
        val medicines = remember(activeTargetUid) { mutableStateListOf(*savedMedicines.toTypedArray()) }

        val activePatientNameOnly = remember(isCaregiver, caregiverPatients, selectedPatientIndex) {
            if (isCaregiver && caregiverPatients.isNotEmpty()) {
                caregiverPatients[selectedPatientIndex.coerceIn(0, caregiverPatients.lastIndex)].name
            } else ""
        }

        val activePatientSubheadText = remember(isCaregiver, caregiverPatients, selectedPatientIndex, activePatientProfile) {
            if (isCaregiver && caregiverPatients.isNotEmpty()) {
                val linkedP = caregiverPatients[selectedPatientIndex.coerceIn(0, caregiverPatients.lastIndex)]
                val profileP = activePatientProfile

                val ageVal = if (linkedP.age > 0) linkedP.age else profileP.age
                val ageStr = if (ageVal > 0) "$ageVal yrs" else ""

                val rawGender = linkedP.gender.ifBlank { profileP.gender }.trim()
                val genderStr = if (rawGender.isNotBlank() && !rawGender.equals("Select...", ignoreCase = true)) rawGender else ""

                val rawCond = linkedP.medicalNotes.ifBlank { profileP.medicalConditions }.trim()
                val issueStr = if (rawCond.isNotBlank() && !rawCond.equals("None", ignoreCase = true) && !rawCond.equals("Select...", ignoreCase = true) && !rawCond.startsWith("Linked via code", ignoreCase = true)) rawCond else ""

                listOf(ageStr, genderStr, issueStr).filter { it.isNotBlank() }.joinToString(" · ")
            } else ""
        }

        val activePatientAdherenceScore = remember(isCaregiver, caregiverPatients, selectedPatientIndex, medicines.size) {
            if (isCaregiver && caregiverPatients.isNotEmpty()) {
                val p = caregiverPatients[selectedPatientIndex.coerceIn(0, caregiverPatients.lastIndex)]
                val pMeds = dataManager.loadMedicines(p.patientUid)
                calculate7DayAdherence(pMeds)
            } else null
        }
        var editing by remember { mutableStateOf<Medicine?>(null) }
        var autoScanMode by remember { mutableStateOf(0) }
        var showHomeFabMenu by remember { mutableStateOf(false) }
        var reminder by remember { mutableStateOf<Medicine?>(null) }
        var showCalendar by remember { mutableStateOf(false) }
        var currentThemeMode by remember { mutableStateOf(dataManager.getThemeMode()) }
        val isSystemDark = isSystemInDarkTheme()

        fun cycleTheme() {
            val activeMode = if (currentThemeMode == "system") {
                if (isSystemDark) "dark" else "light"
            } else {
                currentThemeMode
            }

            val nextMode = if (activeMode == "dark") "light" else "dark"
            currentThemeMode = nextMode
            dataManager.setThemeMode(nextMode)
            onThemeModeChange?.invoke(nextMode)
        }

        LaunchedEffect(currentUid, isCaregiver) {
            if (isCaregiver && !currentUid.startsWith("default")) {
                FirestoreSyncManager.fetchCaregiverLinkedPatients(currentUid) { cloudPatients ->
                    if (cloudPatients.isNotEmpty()) {
                        cloudPatients.forEach { p ->
                            dataManager.addLinkedPatient(p, currentUid)
                            FirestoreSyncManager.fetchMedicines(p.patientUid) { meds ->
                                dataManager.saveMedicines(meds, p.patientUid, syncToCloud = false)
                            }
                        }
                        caregiverPatients = dataManager.getCaregiverLinkedPatients(currentUid)
                    }
                }
            }
        }

        LaunchedEffect(activeTargetUid, isCaregiver) {
            if (isCaregiver && activeTargetUid.isNotBlank()) {
                FirestoreSyncManager.listenToPatientMedicines(activeTargetUid) { remoteMeds ->
                    medicines.clear()
                    medicines.addAll(remoteMeds)
                }
            }
        }

        val scheduledMedicines = medicines.filter { isMedicineScheduledOnDate(it, selectedCalendar) }
        val scheduledDosesCount = scheduledMedicines.sumOf { it.dosesPerDay.coerceAtLeast(1) }
        val completedDosesCount = scheduledMedicines.sumOf { it.getTakenDoseSlotsCount(selectedCalendar) }

        fun persistMedicines() {
            dataManager.saveMedicines(medicines, activeTargetUid)
        }

        fun toggle(id: Int, cal: Calendar, slotIndex: Int = 0, time24: String = "") {
            val i = medicines.indexOfFirst { it.id == id }
            if (i >= 0) {
                val med = medicines[i]
                val dateIso = getIsoDateForCalendar(cal)
                val slotKey = "${dateIso}_slot_${slotIndex}"
                val timeKey = if (time24.isNotBlank()) "${dateIso}_${time24}" else dateIso

                val newTakenDates = med.takenDates.toMutableSet()
                var newStock = med.stock

                val isCurrentlyTaken = med.isDoseTaken(cal, slotIndex, time24)

                if (isCurrentlyTaken) {
                    newTakenDates.remove(slotKey)
                    newTakenDates.remove(timeKey)
                    newTakenDates.remove(dateIso)
                    newStock += med.quantity // Revert stock deduction when unticking
                } else {
                    newTakenDates.add(slotKey)
                    if (time24.isNotBlank()) newTakenDates.add(timeKey)
                    newStock = maxOf(0, med.stock - med.quantity) // Deduct stock when ticking
                }
                medicines[i] = med.copy(takenDates = newTakenDates, stock = newStock)
                persistMedicines()
                AlarmScheduler.scheduleNextAlarm(context, medicines[i])
            }
        }

        fun save(med: Medicine) {
            val i = medicines.indexOfFirst { it.id == med.id }
            if (i >= 0) medicines[i] = med else medicines.add(med)
            persistMedicines()
            dataManager.saveNextId(nextId, activeTargetUid)
            AlarmScheduler.scheduleNextAlarm(context, med)
        }

        fun saveMultiple(list: List<Medicine>) {
            list.forEach { med ->
                val i = medicines.indexOfFirst { it.id == med.id }
                if (i >= 0) medicines[i] = med else medicines.add(med)
                AlarmScheduler.scheduleNextAlarm(context, med)
            }
            persistMedicines()
            dataManager.saveNextId(nextId, activeTargetUid)
        }

        fun delete(id: Int) {
            medicines.removeAll { it.id == id }
            persistMedicines()
            dataManager.deleteMedicine(id, activeTargetUid)
            AlarmScheduler.cancelAlarm(context, id)
        }

        fun updateProfile(newProfile: UserProfile) {
            userProfile = newProfile
            dataManager.saveUserProfile(newProfile, currentUid)
        }

    if (editing != null) {
        val draft = editing!!
        val isNew = medicines.none { it.id == draft.id }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            MedicineFormScreen(
                draft = draft,
                isNew = isNew,
                nextId = nextId,
                autoScanMode = autoScanMode,
                onSave = {
                    save(it)
                    autoScanMode = 0
                    editing = null
                },
                onSaveMultiple = { list ->
                    saveMultiple(list)
                    nextId += list.size
                    autoScanMode = 0
                    editing = null
                },
                onDelete = {
                    delete(it)
                    autoScanMode = 0
                    editing = null
                },
                onCancel = {
                    autoScanMode = 0
                    editing = null
                },
            )
        }
    } else {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = { BottomNav(tab, userProfile.role) { tab = it } },
            floatingActionButton = {
                if (tab == "Home" || tab == "Today" || tab == "Medicines" || tab == "Medicine") {
                    FloatingActionButton(
                        onClick = { showHomeFabMenu = true },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add medicine reminder")
                    }
                }
            },
        ) { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = inner.calculateBottomPadding())
            ) {
                if (tab == "Med Info" || tab == "AI Chat") {
                    MedicineChatScreen(
                        activeMedicines = medicines,
                        topBar = {
                            TopBar(
                                userProfile = if (isCaregiver && caregiverPatients.isNotEmpty()) activePatientProfile else userProfile,
                                isCaregiver = isCaregiver,
                                activePatientName = activePatientNameOnly,
                                activePatientSubhead = activePatientSubheadText,
                                activePatientAdherence = activePatientAdherenceScore,
                                themeMode = currentThemeMode,
                                onThemeToggle = { cycleTheme() },
                                onPatientSelectorClick = {
                                    if (isCaregiver) {
                                        showPatientSelectionDialog = true
                                    } else {
                                        val number = userProfile.emergencyContact.trim().ifEmpty { "112" }
                                        val intent = Intent(Intent.ACTION_DIAL).apply { data = "tel:$number".toUri() }
                                        try { context.startActivity(intent) } catch (_: Exception) {}
                                    }
                                },
                                onAvatarClick = { tab = "Profile" },
                            )
                        }
                    )
                } else if (tab == "History") {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        HistoryScreen(
                            medicines = medicines,
                            patientProfile = if (isCaregiver && caregiverPatients.isNotEmpty()) activePatientProfile else userProfile,
                            isCaregiver = isCaregiver
                        )
                    }
                } else if (tab == "Settings") {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        SettingsScreen(
                            dataManager = dataManager,
                            onLanguageChange = { appLanguage = it },
                            onThemeModeChange = onThemeModeChange,
                            onSignOut = onSignOut
                        )
                    }
                } else if (tab == "Medicines" || tab == "Medicine") {
                    Column(
                        Modifier.fillMaxSize()
                    ) {
                        // Fading Header Gradient extending from Notification Bar through Title and Subheader
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = if (isSystemDark) 0.55f else 0.45f),
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isSystemDark) 0.75f else 0.85f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isSystemDark) 0.45f else 0.60f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isSystemDark) 0.20f else 0.25f),
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.0f)
                                        )
                                    )
                                )
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Column {
                                TopBar(
                                    userProfile = if (isCaregiver && caregiverPatients.isNotEmpty()) activePatientProfile else userProfile,
                                    isCaregiver = isCaregiver,
                                    activePatientName = activePatientNameOnly,
                                    activePatientSubhead = activePatientSubheadText,
                                    activePatientAdherence = activePatientAdherenceScore,
                                    themeMode = currentThemeMode,
                                    onThemeToggle = { cycleTheme() },
                                    onPatientSelectorClick = {
                                        if (isCaregiver) {
                                            showPatientSelectionDialog = true
                                        } else {
                                            val number = userProfile.emergencyContact.trim().ifEmpty { "112" }
                                            val intent = Intent(Intent.ACTION_DIAL).apply { data = "tel:$number".toUri() }
                                            try { context.startActivity(intent) } catch (_: Exception) {}
                                        }
                                    },
                                    onAvatarClick = { tab = "Profile" },
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.medicines_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${medicines.size} active medications currently on schedule",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                        }

                        // Content below header
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp)
                        ) {
                            MedicineListScreen(
                                medicines = medicines,
                                onEdit = { editing = it },
                                onUpdateStock = { id, stock, refillAt ->
                                    val i = medicines.indexOfFirst { m -> m.id == id }
                                    if (i >= 0) {
                                        medicines[i] = medicines[i].copy(stock = stock, refillAt = refillAt)
                                        persistMedicines()
                                    }
                                },
                                onDelete = { id ->
                                    delete(id)
                                },
                                hideTitleHeader = true
                            )
                        }
                    }
                } else if (tab == "Profile") {
                    Box(modifier = Modifier.statusBarsPadding()) {
                        ProfileScreen(
                            profile = userProfile,
                            onSaveProfile = { updateProfile(it) },
                            onBack = { tab = "Home" },
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Deeper Fading Header Gradient extending from Status Bar down through Today's Dose Summary Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = if (isSystemDark) 0.55f else 0.45f),
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isSystemDark) 0.75f else 0.85f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isSystemDark) 0.45f else 0.60f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isSystemDark) 0.25f else 0.35f),
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.0f)
                                        )
                                    )
                                )
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Column {
                                TopBar(
                                    userProfile = userProfile,
                                    isCaregiver = isCaregiver,
                                    activePatientName = activePatientNameOnly,
                                    activePatientSubhead = activePatientSubheadText,
                                    activePatientAdherence = activePatientAdherenceScore,
                                    themeMode = currentThemeMode,
                                    onThemeToggle = { cycleTheme() },
                                    onPatientSelectorClick = {
                                        if (isCaregiver) {
                                            showPatientSelectionDialog = true
                                        } else {
                                            val number = userProfile.emergencyContact.trim().ifEmpty { "112" }
                                            val intent = Intent(Intent.ACTION_DIAL).apply { data = "tel:$number".toUri() }
                                            try { context.startActivity(intent) } catch (_: Exception) {}
                                        }
                                    },
                                    onAvatarClick = { tab = "Profile" },
                                )
                                Spacer(Modifier.height(18.dp))

                                if (tab == "Home" || tab == "Today") {
                                    DateSection(
                                        selectedCalendar = selectedCalendar,
                                        onSelectDate = { selectedCalendar = it },
                                        onOpenCalendar = { showCalendar = true },
                                    )
                                    Spacer(Modifier.height(16.dp))

                                    TodayDoseSummaryCard(
                                        scheduled = scheduledDosesCount,
                                        taken = completedDosesCount,
                                        pending = (scheduledDosesCount - completedDosesCount).coerceAtLeast(0)
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                        }

                        // Content below Dose Summary Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            if (tab == "Home" || tab == "Today") {
                                if (isCaregiver && caregiverPatients.isEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Group,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(28.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Spacer(Modifier.height(12.dp))
                                            Text(
                                                "No Assigned Patients Yet",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                "Enter a patient's unique 6-digit share code (e.g. 347087) to monitor their medication schedule and 7-day adherence.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(Modifier.height(16.dp))
                                            Button(
                                                onClick = { showPatientSelectionDialog = true },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Link Patient via Unique Code")
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.height(8.dp))

                                    val canModifySchedule = remember(isCaregiver, caregiverPatients, selectedPatientIndex) {
                                        if (isCaregiver && caregiverPatients.isNotEmpty()) {
                                            caregiverPatients[selectedPatientIndex.coerceIn(0, caregiverPatients.lastIndex)].canModifySchedule
                                        } else true
                                    }

                                    ScheduleSection(
                                        selectedCalendar = selectedCalendar,
                                        medicines = scheduledMedicines,
                                        canModifySchedule = canModifySchedule,
                                        onToggleSlot = { medId, slotIdx, time24 -> toggle(medId, selectedCalendar, slotIdx, time24) }
                                    )
                                }
                            } else {
                                EmptyView(tab) { tab = "Home" }
                            }
                            Spacer(Modifier.height(40.dp))
                        }
                    }
                }
            }

            if (showCalendar) {
                CalendarDialog(
                    selectedCalendar = selectedCalendar,
                    onSelectDate = {
                        selectedCalendar = it
                        showCalendar = false
                    },
                    onDismiss = { showCalendar = false },
                )
            }

            if (showPatientSelectionDialog && isCaregiver) {
                CaregiverPatientSelectorDialog(
                    dataManager = dataManager,
                    patients = caregiverPatients,
                    selectedIndex = selectedPatientIndex,
                    onSelectPatient = { idx ->
                        selectedPatientIndex = idx
                    },
                    onLinkNewCode = { code, onDone ->
                        FirestoreSyncManager.linkPatientByCode(currentUid, code, context) { response ->
                            onDone()
                            when (response.status) {
                                PatientLinkStatus.SUCCESS -> {
                                    val newP = response.patient
                                    if (newP != null) {
                                        dataManager.addLinkedPatient(newP, currentUid)
                                        FirestoreSyncManager.fetchMedicines(newP.patientUid) { meds ->
                                            dataManager.saveMedicines(meds, newP.patientUid, syncToCloud = false)
                                        }
                                        FirestoreSyncManager.listenToPatientMedicines(newP.patientUid) { meds ->
                                            dataManager.saveMedicines(meds, newP.patientUid, syncToCloud = false)
                                        }
                                        caregiverPatients = dataManager.getCaregiverLinkedPatients(currentUid)
                                        val newIdx = caregiverPatients.indexOfFirst { it.patientUid == newP.patientUid }
                                        if (newIdx >= 0) selectedPatientIndex = newIdx
                                        Toast.makeText(context, response.message, Toast.LENGTH_LONG).show()
                                    }
                                }
                                PatientLinkStatus.ALREADY_LINKED -> {
                                    val existingP = response.patient
                                    if (existingP != null) {
                                        dataManager.addLinkedPatient(existingP, currentUid)
                                        caregiverPatients = dataManager.getCaregiverLinkedPatients(currentUid)
                                        val idx = caregiverPatients.indexOfFirst { it.patientUid == existingP.patientUid }
                                        if (idx >= 0) selectedPatientIndex = idx
                                    }
                                    Toast.makeText(context, response.message, Toast.LENGTH_LONG).show()
                                }
                                else -> {
                                    Toast.makeText(context, response.message, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    onRemovePatient = { patientUid ->
                        dataManager.removeLinkedPatient(patientUid, currentUid)
                        FirestoreSyncManager.unlinkPatient(currentUid, patientUid)
                        caregiverPatients = dataManager.getCaregiverLinkedPatients(currentUid)
                        if (selectedPatientIndex >= caregiverPatients.size) {
                            selectedPatientIndex = maxOf(0, caregiverPatients.size - 1)
                        }
                        Toast.makeText(context, "Patient unlinked successfully.", Toast.LENGTH_SHORT).show()
                    },
                    onTogglePermission = { patientUid, canModify ->
                        dataManager.updateLinkedPatientPermission(patientUid, canModify, currentUid)
                        caregiverPatients = dataManager.getCaregiverLinkedPatients(currentUid)
                        val msg = if (canModify) "Caregiver can now mark doses" else "Dose marking disabled for caregiver"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showPatientSelectionDialog = false }
                )
            }

            if (showHomeFabMenu) {
                AlertDialog(
                    onDismissRequest = { showHomeFabMenu = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = {
                        Text(
                            "Scan Prescription / Label",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Choose how you want to add your medicine:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedCard(
                                onClick = {
                                    showHomeFabMenu = false
                                    editing = emptyDraft(nextId)
                                    nextId += 1
                                    autoScanMode = 1
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.PhotoCamera,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(
                                            "Take Photo",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Use camera to scan physical label",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            OutlinedCard(
                                onClick = {
                                    showHomeFabMenu = false
                                    editing = emptyDraft(nextId)
                                    nextId += 1
                                    autoScanMode = 2
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.PhotoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(
                                            "Choose from Gallery",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Select existing photo from device",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            
                            OutlinedCard(
                                onClick = {
                                    showHomeFabMenu = false
                                    editing = emptyDraft(nextId)
                                    nextId += 1
                                    autoScanMode = 0
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(
                                            "Add medicine manually",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Enter medicine details yourself",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showHomeFabMenu = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }

    reminder?.let { med ->
        ReminderScreen(
            medicine = med,
            onSnooze = { reminder = null },
            onTake = {
                toggle(med.id, Calendar.getInstance())
                reminder = null
            },
        )
    }
    }
}

@Composable
private fun getGreetingMessage(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> stringResource(R.string.greeting_morning)
        in 12..16 -> stringResource(R.string.greeting_afternoon)
        in 17..21 -> stringResource(R.string.greeting_evening)
        else -> stringResource(R.string.greeting_night)
    }
}

@Composable
private fun TopBar(
    userProfile: UserProfile,
    isCaregiver: Boolean = false,
    activePatientName: String = "",
    activePatientSubhead: String = "",
    activePatientAdherence: Int? = null,
    themeMode: String = "light",
    onThemeToggle: () -> Unit = {},
    onPatientSelectorClick: () -> Unit,
    onAvatarClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val greeting = getGreetingMessage()
    val isSystemDark = isSystemInDarkTheme()

    val isDark = if (themeMode == "system") isSystemDark else themeMode == "dark"

    Column(modifier = Modifier.fillMaxWidth()) {
        // Top Header Bar: Greeting/User Info on Left, Action Buttons on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(greeting, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = userProfile.firstName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Surface(
                        color = if (isCaregiver) cs.secondaryContainer else cs.primaryContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = if (isCaregiver) "CAREGIVER" else "PATIENT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isCaregiver) cs.onSecondaryContainer else cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Circular Dynamic Theme Button with Animated Icon (Light <-> Dark)
                FilledTonalIconButton(
                    onClick = onThemeToggle,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = cs.surfaceContainerHigh,
                        contentColor = cs.onSurface,
                    ),
                ) {
                    AnimatedContent(
                        targetState = isDark,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.4f)).togetherWith(
                                fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.4f)
                            )
                        },
                        label = "theme_icon_anim"
                    ) { dark ->
                        Icon(
                            imageVector = if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (dark) "Switch to Light Theme" else "Switch to Dark Theme"
                        )
                    }
                }

                // Emergency Contact / Patient Selector Button
                FilledTonalIconButton(
                    onClick = onPatientSelectorClick,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isCaregiver) cs.primaryContainer else cs.errorContainer,
                        contentColor = if (isCaregiver) cs.onPrimaryContainer else cs.onErrorContainer,
                    ),
                ) {
                    Icon(
                        imageVector = if (isCaregiver) Icons.Outlined.Group else Icons.Outlined.LocalHospital,
                        contentDescription = if (isCaregiver) "Select Assigned Patient" else "Call Ambulance"
                    )
                }

                // Avatar
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(cs.primaryContainer)
                        .clickable { onAvatarClick() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        userProfile.initials,
                        color = cs.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }

        // Expanded Full-Width Horizontal Monitoring Card for Caregivers
        if (isCaregiver && activePatientName.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                onClick = onPatientSelectorClick,
                shape = RoundedCornerShape(16.dp),
                color = cs.primaryContainer,
                border = BorderStroke(1.dp, cs.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(cs.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = cs.primary
                            )
                        }
                        Column {
                            Text(
                                text = "Monitoring: $activePatientName",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onPrimaryContainer
                            )
                            if (activePatientSubhead.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = activePatientSubhead,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (activePatientAdherence != null) {
                        Surface(
                            color = if (activePatientAdherence >= 80) cs.primary else cs.error,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "📈 $activePatientAdherence%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (activePatientAdherence >= 80) cs.onPrimary else cs.onError
                                )
                                Text(
                                    text = "▾",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activePatientAdherence >= 80) cs.onPrimary else cs.onError
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Switch ▾",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )
                    }
                }
            }
        }
    }
}

private fun calculate7DayAdherence(medicines: List<Medicine>): Int {
    if (medicines.isEmpty()) return 100
    var totalDoses = 0
    var takenDoses = 0

    (0..6).forEach { daysAgo ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        val scheduledForDay = medicines.filter { isMedicineScheduledOnDate(it, cal) }
        scheduledForDay.forEach { med ->
            val count = med.dosesPerDay.coerceAtLeast(1)
            val times = med.doseTimes.ifEmpty { listOf(med.time24) }
            for (idx in 0 until count) {
                val t = times.getOrElse(idx) { med.time24 }
                totalDoses++
                if (med.isDoseTaken(cal, idx, t)) {
                    takenDoses++
                }
            }
        }
    }

    return if (totalDoses > 0) ((takenDoses.toFloat() / totalDoses.toFloat()) * 100).toInt() else 100
}

@Composable
private fun CaregiverPatientSelectorDialog(
    dataManager: DataManager,
    patients: List<LinkedPatient>,
    selectedIndex: Int,
    onSelectPatient: (Int) -> Unit,
    onLinkNewCode: (String, () -> Unit) -> Unit,
    onRemovePatient: (String) -> Unit,
    onTogglePermission: (String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    var isLinking by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Group,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Assigned Patients",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Text(
                                text = "${patients.size} patients linked to your account",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = cs.onSurfaceVariant)
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

                if (patients.isEmpty()) {
                    Surface(
                        color = cs.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Group,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = cs.primary
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No Patients Linked Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Enter a patient's unique 6-digit share code below to link their profile and monitor their medication schedule.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    patients.forEachIndexed { idx, p ->
                        val isSelected = idx == selectedIndex
                        val patientMeds = remember(p.patientUid) { dataManager.loadMedicines(p.patientUid) }
                        val adherence = remember(patientMeds) { calculate7DayAdherence(patientMeds) }

                        val initials = remember(p.name) {
                            val parts = p.name.trim().split(" ")
                            if (parts.size >= 2) {
                                "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
                            } else {
                                p.name.take(2).uppercase()
                            }
                        }

                        Card(
                            onClick = {
                                onSelectPatient(idx)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            border = if (isSelected) BorderStroke(2.dp, cs.primary) else BorderStroke(1.dp, cs.outlineVariant),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) cs.primaryContainer else cs.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) cs.primary else cs.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) cs.onPrimary else cs.onSurface
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = p.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface
                                            )
                                            if (isSelected) {
                                                Surface(
                                                    color = cs.primary,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "MONITORING",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = cs.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }

                                        val ageText = if (p.age > 0) "${p.age} yrs" else ""
                                        val genderText = if (p.gender.isNotBlank() && !p.gender.equals("Select...", ignoreCase = true)) p.gender else ""
                                        val condText = p.medicalNotes.trim()
                                        val issueText = if (condText.isNotBlank() && !condText.equals("None", ignoreCase = true) && !condText.equals("Select...", ignoreCase = true) && !condText.startsWith("Linked via code", ignoreCase = true)) condText else ""
                                        val patientSubhead = listOf(ageText, genderText, issueText).filter { it.isNotBlank() }.joinToString(" · ")

                                        if (patientSubhead.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = patientSubhead,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { onRemovePatient(p.patientUid) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Unlink patient",
                                            tint = cs.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (adherence >= 80) cs.primaryContainer else cs.errorContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "📈 $adherence% Adherence Score",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (adherence >= 80) cs.onPrimaryContainer else cs.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }

                                    Surface(
                                        color = cs.surfaceContainerHigh,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, cs.outlineVariant)
                                    ) {
                                        Text(
                                            text = "Code: ${p.shareCode}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                                Spacer(Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (p.canModifySchedule) Icons.Outlined.EditCalendar else Icons.Outlined.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (p.canModifySchedule) cs.primary else cs.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (p.canModifySchedule) "Caregiver can mark doses" else "Dose marking disabled",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = if (p.canModifySchedule) cs.onSurface else cs.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = p.canModifySchedule,
                                        onCheckedChange = { onTogglePermission(p.patientUid, it) }
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

                // Link New Patient Section
                Surface(
                    color = cs.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Link New Patient via 6-Digit Code",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it.uppercase() },
                                placeholder = { Text("e.g. 347087") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (codeInput.isNotBlank()) {
                                        isLinking = true
                                        onLinkNewCode(codeInput.trim()) {
                                            isLinking = false
                                            codeInput = ""
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                enabled = codeInput.isNotBlank() && !isLinking,
                                modifier = Modifier.height(52.dp)
                            ) {
                                if (isLinking) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = cs.onPrimary, strokeWidth = 2.dp)
                                } else {
                                    Text("Link Patient", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSection(
    selectedCalendar: Calendar,
    onSelectDate: (Calendar) -> Unit,
    onOpenCalendar: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val monthDaysForCal = remember(selectedCalendar.get(Calendar.YEAR), selectedCalendar.get(Calendar.MONTH)) {
        getMonthDaysForCalendar(selectedCalendar)
    }

    val todayCal = Calendar.getInstance()
    val isToday = selectedCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            selectedCalendar.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)

    val titleText = if (isToday) "Today" else SimpleDateFormat("EEEE", Locale.getDefault()).format(selectedCalendar.time)
    val subtitleText = if (isToday) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(selectedCalendar.time)
    } else {
        SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(selectedCalendar.time)
    }
    val selectedDay = selectedCalendar.get(Calendar.DAY_OF_MONTH)

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                titleText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
            )
            Text(subtitleText, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isToday) {
                FilledTonalButton(
                    onClick = {
                        onSelectDate(Calendar.getInstance())
                    },
                    colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                        containerColor = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer,
                    )
                ) {
                    Text("Today", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(8.dp))
            }
            
            FilledTonalIconButton(
                onClick = onOpenCalendar,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = cs.surfaceContainerHighest,
                    contentColor = cs.onSurface,
                ),
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = "Open calendar")
            }
        }
    }
    Spacer(Modifier.height(14.dp))

    val listState = rememberLazyListState()
    LaunchedEffect(selectedDay, selectedCalendar.get(Calendar.MONTH), selectedCalendar.get(Calendar.YEAR)) {
        val target = (selectedDay - 1).coerceIn(0, monthDaysForCal.lastIndex)
        listState.animateScrollToItem(target)
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(monthDaysForCal, key = { it.date }) { day ->
            val active = selectedDay == day.date
            val isChipToday = day.date == todayCal.get(Calendar.DAY_OF_MONTH) && 
                              selectedCalendar.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH) &&
                              selectedCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR)
                              
            val backgroundColor = when {
                active -> cs.primary
                isChipToday -> cs.secondaryContainer
                else -> cs.surfaceContainerLow
            }

            val textColor = when {
                active -> cs.onPrimary
                isChipToday -> cs.onSecondaryContainer
                else -> cs.onSurface
            }
            
            val labelColor = when {
                active -> cs.onPrimary.copy(alpha = 0.85f)
                isChipToday -> cs.onSecondaryContainer.copy(alpha = 0.85f)
                else -> cs.onSurfaceVariant
            }

            Column(
                Modifier
                    .width(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(backgroundColor)
                    .clickable {
                        val newCal = selectedCalendar.clone() as Calendar
                        newCal.set(Calendar.DAY_OF_MONTH, day.date)
                        onSelectDate(newCal)
                    }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    day.day,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${day.date}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (isChipToday) {
                                if (active) cs.onPrimary else cs.primary
                            } else {
                                Color.Transparent
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun TodayDoseSummaryCard(scheduled: Int, taken: Int, pending: Int) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.dose_summary_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Scheduled
                DoseStatBox(
                    icon = Icons.Outlined.DateRange,
                    count = scheduled,
                    label = stringResource(R.string.stat_scheduled),
                    bgColor = Color(0xFFE0F2FE),
                    contentColor = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f)
                )

                // 2. Taken
                DoseStatBox(
                    icon = Icons.Default.CheckCircle,
                    count = taken,
                    label = stringResource(R.string.stat_taken),
                    bgColor = Color(0xFFDCFCE7),
                    contentColor = Color(0xFF16A34A),
                    modifier = Modifier.weight(1f)
                )

                // 3. Pending
                DoseStatBox(
                    icon = Icons.Outlined.AccessTime,
                    count = pending,
                    label = stringResource(R.string.stat_pending),
                    bgColor = Color(0xFFE0F2FE),
                    contentColor = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DoseStatBox(
    icon: ImageVector,
    count: Int,
    label: String,
    bgColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF475569)
            )
        }
    }
}

data class ScheduledDoseItem(
    val medicine: Medicine,
    val slotIndex: Int,
    val time24: String,
    val doseLabel: String
)

@Composable
private fun ScheduleSection(
    selectedCalendar: Calendar,
    medicines: List<Medicine>,
    canModifySchedule: Boolean = true,
    onToggleSlot: (medicineId: Int, slotIndex: Int, time24: String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val todayCal = Calendar.getInstance()
    val isToday = selectedCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            selectedCalendar.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
    val monthDayStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(selectedCalendar.time)
    val sectionTitle = if (isToday) "Today's schedule" else "$monthDayStr schedule"

    val sortedDoseItems = remember(medicines, selectedCalendar) {
        val items = mutableListOf<ScheduledDoseItem>()
        medicines.forEach { med ->
            val count = med.dosesPerDay.coerceAtLeast(1)
            val rawTimes = med.doseTimes.ifEmpty { listOf(med.time24) }
            // Sort dose times chronologically for each medicine so earlier times always get Dose 1, Dose 2, etc.
            val sortedTimes = rawTimes.take(count).sorted()

            sortedTimes.forEachIndexed { sortedIdx, t ->
                val label = if (count > 1) "Dose ${sortedIdx + 1} of $count" else "Daily Dose"
                val originalSlotIdx = rawTimes.indexOf(t).coerceAtLeast(0)
                items.add(
                    ScheduledDoseItem(
                        medicine = med,
                        slotIndex = originalSlotIdx,
                        time24 = t,
                        doseLabel = label
                    )
                )
            }
        }
        items.sortedBy { it.time24 }
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(sectionTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
        if (!canModifySchedule) {
            Surface(
                color = cs.surfaceContainerHigh,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(13.dp), tint = cs.onSurfaceVariant)
                    Text("Dose Marking Disabled", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))

    if (sortedDoseItems.isEmpty()) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Outlined.Medication,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "No medicines scheduled for this date",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Tap + below to add a new medicine reminder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    } else {
        sortedDoseItems.forEachIndexed { index, item ->
            val medicine = item.medicine
            val (time, period) = formatTime(item.time24)
            val isTakenToday = medicine.isDoseTaken(selectedCalendar, item.slotIndex, item.time24)
            val isSkippedToday = medicine.isDoseSkipped(selectedCalendar, item.slotIndex, item.time24)
            val isPast = selectedCalendar.get(Calendar.YEAR) < todayCal.get(Calendar.YEAR) ||
                    (selectedCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                     selectedCalendar.get(Calendar.DAY_OF_YEAR) < todayCal.get(Calendar.DAY_OF_YEAR))

            Row(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.width(52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(time, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Text(period, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
                Column(
                    Modifier.width(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(2.dp))
                    val timelineColor = when {
                        isTakenToday -> medicine.color
                        isSkippedToday -> cs.errorContainer
                        isPast -> cs.errorContainer
                        else -> cs.surface
                    }
                    val timelineBorderColor = when {
                        isTakenToday -> medicine.color
                        isSkippedToday -> cs.error
                        isPast -> cs.error
                        else -> medicine.color
                    }
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(timelineColor)
                            .border(2.dp, timelineBorderColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isTakenToday) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        } else if (isSkippedToday || isPast) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(cs.error),
                            )
                        }
                    }
                    if (index < sortedDoseItems.size - 1) {
                        val cardHeight = if (isToday) {
                            if (medicine.stock <= medicine.refillAt) 96.dp else 108.dp
                        } else {
                            74.dp
                        }
                        Box(
                            Modifier
                                .width(2.dp)
                                .height(cardHeight)
                                .background(cs.outlineVariant),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isTakenToday) cs.surfaceContainer else cs.surfaceContainerLowest,
                    ),
                    border = if (isTakenToday) null else BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 14.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(medicine.pale),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Medication, contentDescription = null, tint = medicine.color, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(medicine.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${medicine.quantity} ${medicine.form.noun}" +
                                            if (medicine.mealInstruction.isNotBlank()) " · ${medicine.mealInstruction}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = if (isTakenToday) cs.primaryContainer.copy(alpha = 0.5f) else cs.primaryContainer.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = item.doseLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            TakeButton(
                                taken = isTakenToday,
                                skipped = isSkippedToday,
                                enabled = isToday && canModifySchedule,
                                isPast = isPast
                            ) { onToggleSlot(medicine.id, item.slotIndex, item.time24) }
                        }
                        if (isToday) {
                            if (medicine.stock <= medicine.refillAt) {
                                Spacer(Modifier.height(10.dp))
                                AssistChip(
                                    onClick = { },
                                    label = { Text("Refill soon · ${medicine.stock} left") },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = cs.errorContainer,
                                        labelColor = cs.onErrorContainer,
                                    ),
                                )
                            } else {
                                val initialStock = maxOf(medicine.stock + medicine.takenDates.size * medicine.quantity, medicine.quantity) 
                                val ratio = (medicine.stock.toFloat() / initialStock.toFloat()).coerceIn(0f, 1f)
                                val animatedRatio by animateFloatAsState(ratio, label = "stock_progress")
                                val progressColor = if (ratio <= 0.15f) cs.error else cs.primary
                                
                                Spacer(Modifier.height(14.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    LinearProgressIndicator(
                                        progress = { animatedRatio },
                                        modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                                        color = progressColor,
                                        trackColor = progressColor.copy(alpha = 0.2f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("${medicine.stock} left", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TakeButton(taken: Boolean, skipped: Boolean, enabled: Boolean, isPast: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    if (taken) {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                containerColor = SuccessContainer,
                contentColor = Success,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            Icon(Icons.Filled.Check, contentDescription = "Taken", modifier = Modifier.size(18.dp))
        }
    } else if (skipped) {
        FilledTonalButton(
            onClick = {},
            enabled = false,
            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                disabledContainerColor = cs.errorContainer,
                disabledContentColor = cs.onErrorContainer,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            Text("Skipped", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    } else if (isPast) {
        FilledTonalButton(
            onClick = {},
            enabled = false,
            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                disabledContainerColor = cs.errorContainer,
                disabledContentColor = cs.onErrorContainer,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            Text("Missed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    } else {
        Button(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = 18.dp)) {
            Text(stringResource(R.string.btn_take_dose))
        }
    }
}

@Composable
private fun EmptyView(tab: String, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val icon = when (tab) {
        "Medicine" -> Icons.Outlined.Medication
        else -> Icons.Outlined.Person
    }
    val copy = when (tab) {
        "Medicine" -> "Manage your prescriptions and refill dates."
        else -> "Review your health profile and reminder preferences."
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(cs.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(tab, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(copy, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack) { Text("Back to today") }
    }
}

@Composable
private fun BottomNav(current: String, role: UserRole = UserRole.PATIENT, onSelect: (String) -> Unit) {
    val items = if (role == UserRole.CAREGIVER) {
        listOf(
            Triple("Home", "Patients", Icons.Outlined.Home),
            Triple("Medicines", stringResource(R.string.nav_medicines), Icons.Outlined.Medication),
            Triple("History", "Reports", Icons.Outlined.History),
            Triple("Settings", stringResource(R.string.nav_settings), Icons.Outlined.Settings),
        )
    } else {
        listOf(
            Triple("Home", stringResource(R.string.nav_home), Icons.Outlined.Home),
            Triple("Medicines", stringResource(R.string.nav_medicines), Icons.Outlined.Medication),
            Triple("Med Info", stringResource(R.string.nav_info), Icons.Outlined.AutoAwesome),
            Triple("History", stringResource(R.string.nav_history), Icons.Outlined.History),
            Triple("Settings", stringResource(R.string.nav_settings), Icons.Outlined.Settings),
        )
    }
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        items.forEach { (tabKey, displayLabel, icon) ->
            NavigationBarItem(
                selected = current == tabKey,
                onClick = { onSelect(tabKey) },
                icon = { Icon(icon, contentDescription = displayLabel) },
                label = { Text(displayLabel) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}



@Composable
private fun CalendarDialog(
    selectedCalendar: Calendar,
    onSelectDate: (Calendar) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var displayedCalendar by remember(selectedCalendar) {
        mutableStateOf(selectedCalendar.clone() as Calendar)
    }

    val monthYearTitle = remember(displayedCalendar) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayedCalendar.time)
    }

    val calFirst = (displayedCalendar.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    val leading = calFirst.get(Calendar.DAY_OF_WEEK) - 1
    val maxDays = displayedCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = List(leading) { 0 } + (1..maxDays).toList()

    val isSelectedMonth = displayedCalendar.get(Calendar.YEAR) == selectedCalendar.get(Calendar.YEAR) &&
            displayedCalendar.get(Calendar.MONTH) == selectedCalendar.get(Calendar.MONTH)

    val todayCal = Calendar.getInstance()
    val isCurrentMonth = displayedCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            displayedCalendar.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        val newCal = displayedCalendar.clone() as Calendar
                        newCal.add(Calendar.MONTH, -1)
                        displayedCalendar = newCal
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
                }
                Text(
                    text = monthYearTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(
                    onClick = {
                        val newCal = displayedCalendar.clone() as Calendar
                        newCal.add(Calendar.MONTH, 1)
                        displayedCalendar = newCal
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
                }
            }
        },
        text = {
            Column {
                Row(Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            d,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        for (i in 0 until 7) {
                            val d = week.getOrElse(i) { 0 }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (d > 0) {
                                    val active = d == selectedCalendar.get(Calendar.DAY_OF_MONTH) && isSelectedMonth
                                    val isDayToday = d == todayCal.get(Calendar.DAY_OF_MONTH) && isCurrentMonth
                                    Box(
                                        Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (active) cs.primary else Color.Transparent)
                                            .clickable {
                                                val chosenCal = displayedCalendar.clone() as Calendar
                                                chosenCal.set(Calendar.DAY_OF_MONTH, d)
                                                onSelectDate(chosenCal)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "$d",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (active) cs.onPrimary else cs.onSurface,
                                            fontWeight = if (isDayToday) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}
