package com.medassist

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import kotlinx.coroutines.delay
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}
private val prettyFormat = SimpleDateFormat("MMM d, yyyy", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}

private fun dateToMillis(iso: String): Long = try {
    isoFormat.parse(iso)?.time ?: 0L
} catch (e: Exception) {
    0L
}

private fun millisToIso(millis: Long): String = isoFormat.format(Date(millis))

private fun prettyDate(iso: String): String = try {
    isoFormat.parse(iso)?.let { prettyFormat.format(it) } ?: iso
} catch (e: Exception) {
    iso
}

private fun formatTime12(time24: String): String {
    val parts = time24.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val amPm = if (hour >= 12) "PM" else "AM"
    val h12 = if (hour % 12 == 0) 12 else hour % 12
    return "%d:%02d %s".format(h12, minute, amPm)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedicineFormScreen(
    draft: Medicine,
    isNew: Boolean,
    nextId: Int = 100,
    autoScanMode: Int = 0,
    onSave: (Medicine) -> Unit,
    onSaveMultiple: ((List<Medicine>) -> Unit)? = null,
    onDelete: (Int) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler {
        onCancel()
    }

    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var isScanning by remember { mutableStateOf(false) }

    var form by remember(draft.id) { mutableStateOf(draft) }
    var selectedForm by remember(draft.id) { mutableStateOf<MedForm?>(if (isNew && draft.name.isEmpty()) MedForm.Pill else draft.form) }
    var mealInstructionChoice by remember(draft.id) { mutableStateOf(if (isNew && draft.name.isEmpty()) "" else draft.mealInstruction) }
    var quantityStr by remember(draft.id) { mutableStateOf(draft.quantity.toString()) }
    var stockStr by remember(draft.id) { mutableStateOf(if (isNew && draft.name.isEmpty()) "" else draft.stock.toString()) }
    var refillAtStr by remember(draft.id) { mutableStateOf(draft.refillAt.toString()) }
    var dosesPerDay by remember(draft.id) { mutableIntStateOf(draft.dosesPerDay.coerceIn(1, 4)) }
    var doseTimesState by remember(draft.id) {
        mutableStateOf(
            if (draft.doseTimes.isNotEmpty()) draft.doseTimes
            else listOf(draft.time24)
        )
    }
    var editingDoseIndex by remember { mutableIntStateOf(0) }

    fun updateDosesPerDay(newCount: Int) {
        dosesPerDay = newCount
        val presets = when (newCount) {
            1 -> listOf("08:00")
            2 -> listOf("08:00", "20:00")
            3 -> listOf("08:00", "14:00", "20:00")
            4 -> listOf("08:00", "12:00", "16:00", "20:00")
            else -> listOf("08:00")
        }
        val currentList = doseTimesState.toMutableList()
        if (currentList.size < newCount) {
            for (i in currentList.size until newCount) {
                currentList.add(presets.getOrElse(i) { "12:00" })
            }
        } else if (currentList.size > newCount) {
            while (currentList.size > newCount) {
                currentList.removeAt(currentList.lastIndex)
            }
        }
        doseTimesState = currentList
    }
    var nameError by remember { mutableStateOf(false) }
    var stockError by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showScanOptionDialog by remember { mutableStateOf(false) }

    val currentDoseTimeStr = remember(editingDoseIndex, doseTimesState, showTimePicker) {
        doseTimesState.getOrElse(editingDoseIndex) { draft.time24 }
    }
    val initialTimeParts = remember(currentDoseTimeStr) { currentDoseTimeStr.split(":") }
    val timePickerState = rememberTimePickerState(
        initialHour = initialTimeParts.getOrNull(0)?.toIntOrNull() ?: 8,
        initialMinute = initialTimeParts.getOrNull(1)?.toIntOrNull() ?: 0,
        is24Hour = false,
    )

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = dateToMillis(draft.startDate)
    )


    var showScanWarningDialog by remember { mutableStateOf(false) }
    var showCandidateSelectionDialog by remember { mutableStateOf(false) }
    var showBatchEditDialog by remember { mutableStateOf(false) }
    var batchEditingItemIndex by remember { mutableIntStateOf(-1) }
    var batchEditingDoseIndex by remember { mutableIntStateOf(-1) }
    var showBatchTimePicker by remember { mutableStateOf(false) }
    var scannedCandidates by remember { mutableStateOf<List<ScannedMedicineCandidate>>(emptyList()) }
    var selectedCandidateIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var tempPhotoUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    val tempPhotoUri = tempPhotoUriStr?.let { Uri.parse(it) }

    fun selectCandidate(candidate: ScannedMedicineCandidate) {
        val stockToUse = if (candidate.calculatedStock in 1..365 && candidate.calculatedStock != 30) candidate.calculatedStock else (candidate.dosesPerDay.coerceAtLeast(1) * candidate.quantity * candidate.durationDays)
        form = form.copy(
            name = candidate.name.ifEmpty { form.name },
            form = candidate.form,
            strength = candidate.strength.ifBlank { form.strength },
            mealInstruction = candidate.mealInstruction,
            frequency = candidate.frequency,
            time24 = candidate.suggestedTime24,
            reason = candidate.instructions.ifEmpty { form.reason },
            quantity = candidate.quantity,
            dosesPerDay = candidate.dosesPerDay.coerceAtLeast(1),
            doseTimes = if (candidate.doseTimes.isNotEmpty()) candidate.doseTimes else listOf(candidate.suggestedTime24),
            stock = stockToUse,
            refillAt = if (stockToUse > 0) maxOf(2, (stockToUse * 0.2f).toInt()) else 5
        )
        dosesPerDay = candidate.dosesPerDay.coerceAtLeast(1)
        doseTimesState = if (candidate.doseTimes.isNotEmpty()) candidate.doseTimes else listOf(candidate.suggestedTime24)
        selectedForm = candidate.form
        mealInstructionChoice = candidate.mealInstruction
        quantityStr = candidate.quantity.toString()
        stockStr = if (stockToUse > 0) stockToUse.toString() else ""
        stockStr = stockToUse.toString()
        refillAtStr = maxOf(2, (stockToUse * 0.2f).toInt()).toString()
        nameError = false
        showCandidateSelectionDialog = false
    }

    fun saveSelectedCandidates() {
        val selectedCandidates = scannedCandidates.filterIndexed { index, _ -> index in selectedCandidateIndices }
        if (selectedCandidates.isEmpty()) return

        if (selectedCandidates.size == 1) {
            selectCandidate(selectedCandidates.first())
        } else {
            val medicineList = selectedCandidates.mapIndexed { index, candidate ->
                val stockToUse = if (candidate.calculatedStock in 1..365) candidate.calculatedStock else (candidate.dosesPerDay.coerceAtLeast(1) * candidate.quantity * candidate.durationDays.coerceAtLeast(1))
                draft.copy(
                    id = nextId + index,
                    name = candidate.name,
                    form = candidate.form,
                    strength = candidate.strength,
                    mealInstruction = candidate.mealInstruction,
                    frequency = candidate.frequency,
                    time24 = candidate.suggestedTime24,
                    reason = candidate.instructions,
                    quantity = candidate.quantity,
                    dosesPerDay = candidate.dosesPerDay.coerceAtLeast(1),
                    doseTimes = if (candidate.doseTimes.isNotEmpty()) candidate.doseTimes else listOf(candidate.suggestedTime24),
                    stock = stockToUse,
                    refillAt = maxOf(2, (stockToUse * 0.2f).toInt()),
                )
            }
            showCandidateSelectionDialog = false
            if (onSaveMultiple != null) {
                onSaveMultiple(medicineList)
            } else {
                selectCandidate(selectedCandidates.first())
            }
        }
    }

    var scanErrorMessage by remember { mutableStateOf("No prescribed medicines were detected. Please scan a doctor's prescription.") }

    fun processOcrUri(uri: Uri) {
        isScanning = true
        scope.launch {
            try {
                val classificationResult = OcrTextRecognizer.recognizeTextFromUri(context, uri)
                isScanning = false

                if (classificationResult != null && classificationResult.isPrescription && classificationResult.medications.isNotEmpty()) {
                    if (classificationResult.medications.size > 1) {
                        scannedCandidates = classificationResult.medications
                        selectedCandidateIndices = classificationResult.medications.indices.toSet()
                        showCandidateSelectionDialog = true
                    } else if (classificationResult.medications.size == 1) {
                        selectCandidate(classificationResult.medications.first())
                    }
                } else {
                    scanErrorMessage = classificationResult?.userDisplayMessage?.ifEmpty {
                        "This image does not appear to be a medical prescription. Please upload a valid doctor's prescription."
                    } ?: "No prescribed medicines were detected. Please scan a doctor's prescription."
                    showScanWarningDialog = true
                }
            } catch (e: Exception) {
                isScanning = false
                scanErrorMessage = "We could not verify this image as a prescription. Please upload a clearer image or enter medicine information manually."
                showScanWarningDialog = true
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processOcrUri(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val currentUri = tempPhotoUri
        if (success && currentUri != null) {
            processOcrUri(currentUri)
        }
    }

    fun launchPhotoPicker() {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No gallery app found on this device", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open gallery: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCamera() {
        try {
            val tempFile = File.createTempFile("ocr_scan_", ".jpg", context.cacheDir).apply {
                createNewFile()
                deleteOnExit()
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
            tempPhotoUriStr = uri.toString()
            takePictureLauncher.launch(uri)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No camera application found on this device", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open camera: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(context, "Camera permission is required to take a photo", Toast.LENGTH_SHORT).show()
        }
    }

    fun onTakeCameraPhoto() {
        try {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No camera application found on this device", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Could not request camera: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(autoScanMode) {
        if (autoScanMode == 1) {
            delay(150)
            onTakeCameraPhoto()
        } else if (autoScanMode == 2) {
            delay(150)
            launchPhotoPicker()
        } else if (autoScanMode == 3) {
            delay(150)
            showScanOptionDialog = true
        }
    }

    fun submitSave() {
        var hasError = false
        if (form.name.isBlank()) {
            nameError = true
            hasError = true
        }
        if (stockStr.isBlank()) {
            stockError = true
            hasError = true
        }

        if (!hasError) {
            val q = quantityStr.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val s = stockStr.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val r = refillAtStr.toIntOrNull()?.coerceAtLeast(0) ?: 2
            onSave(
                form.copy(
                    name = form.name.trim(),
                    form = selectedForm ?: MedForm.Pill,
                    mealInstruction = mealInstructionChoice,
                    quantity = q,
                    stock = s,
                    refillAt = r,
                    dosesPerDay = dosesPerDay,
                    doseTimes = doseTimesState,
                    time24 = doseTimesState.firstOrNull() ?: "08:00"
                )
            )
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = cs.surface) {
        Scaffold(
            containerColor = cs.surface,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (isNew) "Add New Medicine" else "Edit Prescription",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel")
                        }
                    },
                    actions = {
                        if (!isNew) {
                            IconButton(onClick = { onDelete(form.id) }) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete medicine",
                                    tint = cs.error,
                                )
                            }
                        }
                    },
                )
            },
        ) { inner ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // AI OCR Scan Action Hero Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showScanOptionDialog = true },
                    colors = CardDefaults.cardColors(containerColor = cs.primaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.DocumentScanner,
                                    contentDescription = null,
                                    tint = cs.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column {
                                Text(
                                    "Scan Prescription Label",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                )
                                Text(
                                    "Auto-fill details using camera/OCR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = cs.primary
                            )
                        } else {
                            Surface(
                                color = cs.primary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    "Scan",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Section 1: Basic Information Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Basic Details",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )

                        OutlinedTextField(
                            value = form.name,
                            onValueChange = {
                                form = form.copy(name = it)
                                if (it.isNotBlank()) nameError = false
                            },
                            label = { Text("Medicine Name *") },
                            placeholder = { Text("e.g. Dolo 650mg") },
                            isError = nameError,
                            supportingText = { if (nameError) Text("Name is required") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // 3-Column Card Grid for Form Factors
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Form Factor", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            val formEntries = MedForm.entries
                            val rows = formEntries.chunked(3)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { mf ->
                                            val isSelected = selectedForm == mf
                                            val icon = getMedFormIcon(mf)

                                            Surface(
                                                onClick = {
                                                    selectedForm = if (isSelected) null else mf
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh,
                                                contentColor = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                                border = if (isSelected) BorderStroke(1.5.dp, cs.primary) else null
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = mf.label,
                                                        tint = if (isSelected) cs.primary else cs.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Text(
                                                        text = mf.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Dosing & Schedule Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Dosing & Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )

                        OutlinedTextField(
                            value = form.reason,
                            onValueChange = { form = form.copy(reason = it) },
                            label = { Text("Dosage Notes") },
                            placeholder = { Text("e.g. 1 tablet twice daily") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Meal Timing", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val mealOptions = listOf("Before food", "After food", "With food")
                                mealOptions.forEach { option ->
                                    val isSelected = mealInstructionChoice.equals(option, ignoreCase = true)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            mealInstructionChoice = if (isSelected) "" else option
                                        },
                                        label = { Text(option, fontWeight = FontWeight.Medium) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Frequency", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FrequencyType.entries.forEach { t ->
                                    FilterChip(
                                        selected = form.frequency.type == t,
                                        onClick = {
                                            form = form.copy(frequency = form.frequency.copy(type = t))
                                        },
                                        label = { Text(t.short, fontWeight = FontWeight.Medium) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Doses Per Day", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    1 to "1x Daily (Once)",
                                    2 to "2x Daily (Twice)",
                                    3 to "3x Daily (Thrice)",
                                    4 to "4x Daily (4 Times)"
                                ).forEach { (count, label) ->
                                    FilterChip(
                                        selected = dosesPerDay == count,
                                        onClick = { updateDosesPerDay(count) },
                                        label = { Text(label, fontWeight = FontWeight.Medium) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Dose Timings", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            val doseRows = (0 until dosesPerDay).chunked(2)
                            doseRows.forEach { rowIndices ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowIndices.forEach { idx ->
                                        val timeVal = doseTimesState.getOrElse(idx) { "08:00" }
                                        PickerField(
                                            label = "Dose ${idx + 1} Time",
                                            value = formatTime12(timeVal),
                                            icon = { Icon(Icons.Outlined.Schedule, contentDescription = null, tint = cs.primary) },
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                editingDoseIndex = idx
                                                showTimePicker = true
                                            }
                                        )
                                    }
                                    repeat(2 - rowIndices.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PickerField(
                                label = "Start Date",
                                value = prettyDate(form.startDate),
                                icon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = cs.primary) },
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { showDatePicker = true },
                            )
                        }
                    }
                }

                // Section 3: Inventory & Stock Tracking Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Inventory & Refill Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = quantityStr,
                                onValueChange = { quantityStr = it },
                                label = { Text("Qty/Dose") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )

                            OutlinedTextField(
                                value = stockStr,
                                onValueChange = {
                                    stockStr = it
                                    if (it.isNotBlank()) stockError = false
                                },
                                label = { Text("Pills Left *") },
                                isError = stockError,
                                supportingText = { if (stockError) Text("Required") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )

                            OutlinedTextField(
                                value = refillAtStr,
                                onValueChange = { refillAtStr = it },
                                label = { Text("Alert Level") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        val q = quantityStr.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        val s = stockStr.toIntOrNull()?.coerceAtLeast(0) ?: 0
                        val dailyTotal = q * dosesPerDay
                        val supplyDays = if (dailyTotal > 0) s / dailyTotal else 0

                        val exhaustionDatePretty = remember(form.startDate, supplyDays) {
                            val sdfIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                            val sdfPretty = SimpleDateFormat("MMM d, yyyy", Locale.US)
                            val cal = Calendar.getInstance().apply {
                                try {
                                    val parsed = sdfIso.parse(form.startDate)
                                    if (parsed != null) time = parsed
                                } catch (_: Exception) {}
                                add(Calendar.DAY_OF_YEAR, supplyDays)
                            }
                            sdfPretty.format(cal.time)
                        }

                        Surface(
                            color = cs.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Schedule Duration: $supplyDays days of supply remaining",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (supplyDays > 0) {
                                            "Medication schedule automatically ends on $exhaustionDatePretty when stock runs out."
                                        } else {
                                            "Please enter remaining stock to calculate schedule duration."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        val isLowStock = s <= (refillAtStr.toIntOrNull() ?: form.refillAt)
                        Surface(
                            color = if (isLowStock) cs.errorContainer.copy(alpha = 0.6f) else cs.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Warning,
                                    contentDescription = null,
                                    tint = if (isLowStock) cs.error else cs.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isLowStock) {
                                        "Low Stock Warning — Refill needed soon!"
                                    } else {
                                        "Refill notification triggers when remaining count drops to ${refillAtStr.ifEmpty { "0" }}."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isLowStock) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isLowStock) cs.onErrorContainer else cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Sticky Action Button
                Button(
                    onClick = { submitSave() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isNew) "Save Medicine" else "Save Changes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                TextButton(onClick = {
                    val selectedTime24 = "%02d:%02d".format(timePickerState.hour, timePickerState.minute)
                    val currentList = doseTimesState.toMutableList()
                    if (editingDoseIndex in currentList.indices) {
                        currentList[editingDoseIndex] = selectedTime24
                    } else {
                        currentList.add(selectedTime24)
                    }
                    doseTimesState = currentList
                    form = form.copy(time24 = doseTimesState.firstOrNull() ?: selectedTime24)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = timePickerState)
                }
            },
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { form = form.copy(startDate = millisToIso(it)) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showScanOptionDialog) {
        AlertDialog(
            onDismissRequest = { showScanOptionDialog = false },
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
                        "Choose how you want to scan your medicine label:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedCard(
                        onClick = {
                            showScanOptionDialog = false
                            onTakeCameraPhoto()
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
                            showScanOptionDialog = false
                            launchPhotoPicker()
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
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showScanOptionDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showScanWarningDialog) {
        AlertDialog(
            onDismissRequest = { showScanWarningDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    "Prescription Scan Notice",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    scanErrorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showScanWarningDialog = false
                        showScanOptionDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Try Again")
                }
            },
            dismissButton = {
                TextButton(onClick = { showScanWarningDialog = false }) {
                    Text("Enter Manually")
                }
            }
        )
    }

    if (showCandidateSelectionDialog) {
        AlertDialog(
            onDismissRequest = { showCandidateSelectionDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Select Medicines (${selectedCandidateIndices.size}/${scannedCandidates.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Check medicines to add, or tap Edit All:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Common Pencil Button for Editing All Scanned Medicines at Once
                    FilledTonalButton(
                        onClick = { showBatchEditDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Edit All Medicines",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Edit All", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    selectedCandidateIndices = if (selectedCandidateIndices.size == scannedCandidates.size) {
                                        emptySet()
                                    } else {
                                        scannedCandidates.indices.toSet()
                                    }
                                }
                            ) {
                                Text(if (selectedCandidateIndices.size == scannedCandidates.size) "Deselect All" else "Select All")
                            }
                        }

                        scannedCandidates.forEachIndexed { index, candidate ->
                            val isChecked = index in selectedCandidateIndices
                            OutlinedCard(
                                onClick = {
                                    selectedCandidateIndices = if (isChecked) {
                                        selectedCandidateIndices - index
                                    } else {
                                        selectedCandidateIndices + index
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                border = if (isChecked) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else CardDefaults.outlinedCardBorder()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selectedCandidateIndices = if (checked) {
                                                selectedCandidateIndices + index
                                            } else {
                                                selectedCandidateIndices - index
                                            }
                                        }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(
                                                if (candidate.isDatabaseVerified) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = MaterialTheme.shapes.medium
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            candidate.form.label.take(1),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (candidate.isDatabaseVerified) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                candidate.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (candidate.isDatabaseVerified) {
                                                Text(
                                                    "✓ Verified (${candidate.apiSource})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            "${candidate.form.label} · ${candidate.strength} · ${candidate.mealInstruction} · ${candidate.instructions}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = {
                                val searchQuery = scannedCandidates.firstOrNull()?.name ?: "prescription medicine"
                                uriHandler.openUri("https://www.google.com/search?q=" + Uri.encode(searchQuery))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Search Online for Medicine Info")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { saveSelectedCandidates() },
                    enabled = selectedCandidateIndices.isNotEmpty()
                ) {
                    Text("Add Selected (${selectedCandidateIndices.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCandidateSelectionDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBatchEditDialog) {
        var editableCandidates by remember(scannedCandidates) {
            mutableStateOf(scannedCandidates.map { it.copy() })
        }

        AlertDialog(
            onDismissRequest = { showBatchEditDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        "Edit All Scanned Medicines",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        editableCandidates.forEachIndexed { idx, candidate ->
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "Medicine #${idx + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    // 1. Basic Details
                                    OutlinedTextField(
                                        value = candidate.name,
                                        onValueChange = { newName ->
                                            editableCandidates = editableCandidates.toMutableList().apply {
                                                this[idx] = this[idx].copy(name = newName)
                                            }
                                        },
                                        label = { Text("Medicine Name *") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = candidate.strength,
                                            onValueChange = { newStr ->
                                                editableCandidates = editableCandidates.toMutableList().apply {
                                                    this[idx] = this[idx].copy(strength = newStr)
                                                }
                                            },
                                            label = { Text("Strength") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )

                                        OutlinedTextField(
                                            value = candidate.instructions,
                                            onValueChange = { newInst ->
                                                val parsed = PrescriptionNlpProcessor.extractSchedule(newInst)
                                                editableCandidates = editableCandidates.toMutableList().apply {
                                                    this[idx] = this[idx].copy(
                                                        instructions = newInst,
                                                        dosesPerDay = parsed.dosesPerDay,
                                                        doseTimes = parsed.doseTimes,
                                                        suggestedTime24 = parsed.time24
                                                    )
                                                }
                                            },
                                            label = { Text("Dosage Notes") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                    }

                                    // Form Factor Chips
                                    Text("Form Factor", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(MedForm.Pill, MedForm.Syrup, MedForm.Drops, MedForm.Inhaler, MedForm.Injection, MedForm.Powder, MedForm.Ointment).forEach { f ->
                                            val isSel = candidate.form == f
                                            FilterChip(
                                                selected = isSel,
                                                onClick = {
                                                    editableCandidates = editableCandidates.toMutableList().apply {
                                                        this[idx] = this[idx].copy(form = f)
                                                    }
                                                },
                                                label = { Text(f.label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }

                                    // Meal Timing Chips
                                    Text("Meal Timing", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Before food", "After food", "With food").forEach { mOpt ->
                                            val isSel = candidate.mealInstruction.equals(mOpt, ignoreCase = true)
                                            FilterChip(
                                                selected = isSel,
                                                onClick = {
                                                    editableCandidates = editableCandidates.toMutableList().apply {
                                                        this[idx] = this[idx].copy(mealInstruction = if (isSel) "" else mOpt)
                                                    }
                                                },
                                                label = { Text(mOpt, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }

                                    // Doses Per Day Chips
                                    Text("Doses Per Day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            1 to "1x Daily (Once)",
                                            2 to "2x Daily (Twice)",
                                            3 to "3x Daily (Thrice)",
                                            4 to "4x Daily (4 Times)"
                                        ).forEach { (count, label) ->
                                            val isSel = candidate.dosesPerDay == count
                                            FilterChip(
                                                selected = isSel,
                                                onClick = {
                                                    val defaultTimes = when (count) {
                                                        1 -> listOf("08:00")
                                                        2 -> listOf("08:00", "20:00")
                                                        3 -> listOf("08:00", "14:00", "20:00")
                                                        else -> listOf("08:00", "12:00", "16:00", "20:00")
                                                    }
                                                    editableCandidates = editableCandidates.toMutableList().apply {
                                                        this[idx] = this[idx].copy(
                                                            dosesPerDay = count,
                                                            doseTimes = defaultTimes,
                                                            suggestedTime24 = defaultTimes.first(),
                                                            calculatedStock = count * candidate.quantity * candidate.durationDays
                                                        )
                                                    }
                                                },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }

                                    // Dose Timings Row
                                    Text("Dose Timings (Tap to edit time)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        candidate.doseTimes.forEachIndexed { slotIdx, time24 ->
                                            Surface(
                                                onClick = {
                                                    batchEditingItemIndex = idx
                                                    batchEditingDoseIndex = slotIdx
                                                    showBatchTimePicker = true
                                                },
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = formatTime12(time24),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Icon(
                                                        Icons.Outlined.Edit,
                                                        contentDescription = "Edit time",
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Inventory & Refill Alerts
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = candidate.quantity.toString(),
                                            onValueChange = { newQ ->
                                                val qInt = newQ.toIntOrNull() ?: 1
                                                editableCandidates = editableCandidates.toMutableList().apply {
                                                    this[idx] = this[idx].copy(quantity = qInt)
                                                }
                                            },
                                            label = { Text("Qty/Dose") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )

                                        val stockDisplayVal = if (candidate.calculatedStock in 1..365 && candidate.calculatedStock != 30) candidate.calculatedStock.toString() else ""
                                        OutlinedTextField(
                                            value = stockDisplayVal,
                                            onValueChange = { newS ->
                                                val sInt = newS.toIntOrNull() ?: 0
                                                editableCandidates = editableCandidates.toMutableList().apply {
                                                    this[idx] = this[idx].copy(calculatedStock = sInt)
                                                }
                                            },
                                            label = { Text("Pills Left *") },
                                            placeholder = { Text("Enter count...") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scannedCandidates = editableCandidates
                        showBatchEditDialog = false
                    }
                ) {
                    Text("Apply All Edits")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchEditDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBatchTimePicker && batchEditingItemIndex in scannedCandidates.indices) {
        val currentItem = scannedCandidates.getOrNull(batchEditingItemIndex)
        val currentTimeStr = currentItem?.doseTimes?.getOrElse(batchEditingDoseIndex) { "08:00" } ?: "08:00"
        val timeParts = currentTimeStr.split(":")
        val batchTimePickerState = rememberTimePickerState(
            initialHour = timeParts.getOrNull(0)?.toIntOrNull() ?: 8,
            initialMinute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = false,
        )

        AlertDialog(
            onDismissRequest = { showBatchTimePicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
            confirmButton = {
                TextButton(onClick = {
                    val selectedTime24 = "%02d:%02d".format(batchTimePickerState.hour, batchTimePickerState.minute)
                    scannedCandidates = scannedCandidates.toMutableList().apply {
                        if (batchEditingItemIndex in indices) {
                            val target = this[batchEditingItemIndex]
                            val updatedTimes = target.doseTimes.toMutableList()
                            if (batchEditingDoseIndex in updatedTimes.indices) {
                                updatedTimes[batchEditingDoseIndex] = selectedTime24
                            }
                            this[batchEditingItemIndex] = target.copy(
                                doseTimes = updatedTimes,
                                suggestedTime24 = updatedTimes.firstOrNull() ?: selectedTime24
                            )
                        }
                    }
                    showBatchTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showBatchTimePicker = false }) { Text("Cancel") } },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = batchTimePickerState)
                }
            },
        )
    }
}

private fun getMedFormIcon(form: MedForm): ImageVector = when (form) {
    MedForm.Pill -> Icons.Outlined.Medication
    MedForm.Syrup -> Icons.Outlined.WaterDrop
    MedForm.Drops -> Icons.Outlined.Opacity
    MedForm.Inhaler -> Icons.Outlined.Air
    MedForm.Injection -> Icons.Outlined.Vaccines
    MedForm.Powder -> Icons.Outlined.Science
    MedForm.Ointment -> Icons.Outlined.Healing
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        OutlinedCard(onClick = onClick, shape = MaterialTheme.shapes.medium) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(value, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                Box(contentAlignment = Alignment.Center) { icon() }
            }
        }
    }
}
