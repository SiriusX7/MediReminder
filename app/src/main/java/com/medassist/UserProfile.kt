package com.medassist

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

enum class UserRole(val label: String) {
    PATIENT("Patient"),
    CAREGIVER("Caregiver / Supervisor")
}

data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val age: Int = 25,
    val gender: String = "Select...",
    val bloodGroup: String = "Select...",
    val medicalConditions: String = "",
    val emergencyContact: String = "",
    val role: UserRole = UserRole.PATIENT,
    val caregiverPhone: String = "",
    val caregiverEmail: String = "",
    val linkingCode: String = "",
) {
    val name: String
        get() = "$firstName $lastName".trim()

    val initials: String
        get() {
            val f = firstName.trim().take(1).uppercase()
            val l = lastName.trim().take(1).uppercase()
            return when {
                f.isNotEmpty() && l.isNotEmpty() -> "$f$l"
                f.isNotEmpty() -> f
                l.isNotEmpty() -> l
                else -> "U"
            }
        }
}

@Composable
fun ProfileScreen(
    profile: UserProfile,
    onSaveProfile: (UserProfile) -> Unit,
    onBack: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var firstName by remember(profile) { mutableStateOf(profile.firstName) }
    var lastName by remember(profile) { mutableStateOf(profile.lastName) }
    var ageStr by remember(profile) { mutableStateOf(profile.age.toString()) }
    var gender by remember(profile) { mutableStateOf(profile.gender) }
    var bloodGroup by remember(profile) { mutableStateOf(profile.bloodGroup) }
    var conditions by remember(profile) { mutableStateOf(profile.medicalConditions) }
    var contact by remember(profile) { mutableStateOf(profile.emergencyContact) }
    var caregiverPhoneStr by remember(profile) { mutableStateOf(profile.caregiverPhone) }

    var isEditing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Back Navigation Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to home",
                    tint = cs.onSurface,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Profile Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = cs.onSurface,
            )
        }

        // Header Card with Avatar
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(cs.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = profile.initials,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = if (profile.role == UserRole.CAREGIVER) cs.secondaryContainer else cs.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = profile.role.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (profile.role == UserRole.CAREGIVER) cs.onSecondaryContainer else cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${profile.age} years old · ${profile.gender}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        if (profile.role == UserRole.PATIENT) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.primaryContainer.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Caregiver Linking Code",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.primary
                    )
                    Text(
                        "Share this code with your caregiver or supervisor so they can monitor your medicine schedule.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    val shareCode = profile.linkingCode.ifBlank { "347087" }
                    Surface(
                        color = cs.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = shareCode,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = cs.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Details Section
        Text(
            text = "Personal Information",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = cs.onSurface,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
        )

        if (!isEditing) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ProfileDetailRow(icon = Icons.Outlined.Person, label = "Full Name", value = profile.name)
                    ProfileDetailRow(icon = Icons.Outlined.Badge, label = "Age & Gender", value = "${profile.age} yrs · ${profile.gender}")
                    ProfileDetailRow(icon = Icons.Outlined.Bloodtype, label = "Blood Group", value = profile.bloodGroup)
                    ProfileDetailRow(icon = Icons.Outlined.WarningAmber, label = "Medical Conditions", value = profile.medicalConditions)
                    ProfileDetailRow(icon = Icons.Outlined.Call, label = "Emergency Contact", value = profile.emergencyContact)
                    if (profile.caregiverPhone.isNotBlank()) {
                        ProfileDetailRow(icon = Icons.Outlined.Call, label = "Caregiver Mobile Number", value = profile.caregiverPhone)
                    }
                }
            }

            Button(
                onClick = { isEditing = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Edit Profile Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        } else {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it },
                            label = { Text("First Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            label = { Text("Last Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = ageStr,
                            onValueChange = { ageStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        ProfileDropdownField(
                            label = "Gender",
                            selectedValue = gender,
                            options = listOf("Male", "Female", "Other"),
                            onValueChange = { gender = it },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    ProfileDropdownField(
                        label = "Blood Group",
                        selectedValue = bloodGroup,
                        options = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"),
                        onValueChange = { bloodGroup = it },
                    )

                    OutlinedTextField(
                        value = conditions,
                        onValueChange = { conditions = it },
                        label = { Text("Medical Conditions / Notes") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = contact,
                        onValueChange = { contact = it },
                        label = { Text("Emergency Contact Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = caregiverPhoneStr,
                        onValueChange = { caregiverPhoneStr = it },
                        label = { Text("Caregiver Mobile Number (for SMS alerts)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            if (gender == "Select..." || gender.isBlank()) {
                                Toast.makeText(context, "Please select a valid Gender", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (bloodGroup == "Select..." || bloodGroup.isBlank()) {
                                Toast.makeText(context, "Please select a valid Blood Group", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val parsedAge = ageStr.toIntOrNull() ?: profile.age
                            val generatedCode = profile.linkingCode.ifBlank { (100000..999999).random().toString() }
                            val updated = UserProfile(
                                firstName = firstName.trim().ifEmpty { profile.firstName },
                                lastName = lastName.trim().ifEmpty { profile.lastName },
                                age = parsedAge,
                                gender = gender,
                                bloodGroup = bloodGroup,
                                medicalConditions = conditions.trim().ifEmpty { "None" },
                                emergencyContact = contact.trim(),
                                role = profile.role,
                                caregiverPhone = caregiverPhoneStr.trim(),
                                caregiverEmail = profile.caregiverEmail,
                                linkingCode = generatedCode,
                            )
                            onSaveProfile(updated)
                            isEditing = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Profile Changes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val fullOptions = remember(options) {
        listOf("Select...") + options.filter { it != "Select..." }
    }
    val cs = MaterialTheme.colorScheme

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedValue.ifBlank { "Select..." },
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(cs.surfaceContainerHigh)
        ) {
            fullOptions.forEach { option ->
                val isPseudo = option == "Select..."
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            fontWeight = if (isPseudo) FontWeight.Normal else FontWeight.Medium,
                            color = if (isPseudo) cs.onSurfaceVariant.copy(alpha = 0.6f) else cs.onSurface
                        )
                    },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    },
                    modifier = Modifier.background(cs.surfaceContainerHigh)
                )
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(cs.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                text = value.ifBlank { "Not set" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
        }
    }
}
