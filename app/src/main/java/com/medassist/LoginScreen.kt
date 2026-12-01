@file:Suppress("DEPRECATION")

package com.medassist

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

@Composable
fun LoginScreen(
    onLoginSuccess: (UserRole) -> Unit
) {
    val context = LocalContext.current
    val auth = remember {
        try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }
    }

    var selectedRole by remember { mutableStateOf(UserRole.PATIENT) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSignUp by remember { mutableStateOf(false) }
    var phoneLoginMode by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    val backgroundColor = Color(0xFF0F172A) // Dark navy
    val primaryCyan = Color(0xFF38BDF8) // Bright cyan
    val surfaceColor = Color(0xFF1E293B)
    val cardBgColor = Color(0xFF182234)
    val textColor = Color.White
    val hintColor = Color(0xFF94A3B8)

    // Google Sign In client setup
    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken("867199273366-phcr33buige0hmml8pj1vphfb99poil4.apps.googleusercontent.com")
        .requestEmail()
        .build()
    val googleClient = GoogleSignIn.getClient(context, gso)

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.result
                val credential = GoogleAuthProvider.getCredential(account?.idToken, null)
                if (auth == null) {
                    Toast.makeText(context, "Firebase configuration missing (google-services.json)", Toast.LENGTH_SHORT).show()
                    return@rememberLauncherForActivityResult
                }
                isLoading = true
                auth.signInWithCredential(credential)
                    .addOnCompleteListener { task ->
                        isLoading = false
                        if (task.isSuccessful) {
                            auth.currentUser?.let { AuthManager.saveAccount(context, it) }
                            Toast.makeText(context, "Google Sign-In Successful", Toast.LENGTH_SHORT).show()
                            onLoginSuccess(selectedRole)
                        } else {
                            Toast.makeText(context, "Auth Failed: ${task.exception?.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    }
            } catch (e: Exception) {
                isLoading = false
                val code = (e as? com.google.android.gms.common.api.ApiException)?.statusCode ?: -1
                Toast.makeText(context, "Google Sign-In Error: ${e.localizedMessage} (Code: $code)", Toast.LENGTH_LONG).show()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = backgroundColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Main Branding Title
            Text(
                text = "MedAssist Portal",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = primaryCyan,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Smart Medication & Caregiver Monitoring System",
                fontSize = 13.sp,
                color = hintColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Floating Sliding Card Window
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Sliding Portal Tabs at top of Card
                    SlidingPortalTabRow(
                        selectedRole = selectedRole,
                        onRoleSelected = { selectedRole = it },
                        primaryCyan = primaryCyan,
                        surfaceColor = surfaceColor,
                        hintColor = hintColor
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Dynamic Subtitle Header based on selected portal
                    Text(
                        text = if (isSignUp) {
                            if (selectedRole == UserRole.PATIENT) "Patient Sign Up" else "Caregiver Sign Up"
                        } else {
                            if (selectedRole == UserRole.PATIENT) "Patient Login" else "Caregiver Login"
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (selectedRole == UserRole.PATIENT) {
                            "Access my prescriptions, schedule, and reminders"
                        } else {
                            "Monitor patient adherence, schedule & receive alerts"
                        },
                        fontSize = 12.sp,
                        color = hintColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (!phoneLoginMode) {
                        // Email Field
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address", color = hintColor) },
                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = hintColor) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCyan,
                                unfocusedBorderColor = surfaceColor,
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                cursorColor = primaryCyan,
                                focusedContainerColor = surfaceColor,
                                unfocusedContainerColor = surfaceColor
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Password Field
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password", color = hintColor) },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = hintColor) },
                            trailingIcon = {
                                val icon = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(icon, contentDescription = null, tint = hintColor)
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCyan,
                                unfocusedBorderColor = surfaceColor,
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                cursorColor = primaryCyan,
                                focusedContainerColor = surfaceColor,
                                unfocusedContainerColor = surfaceColor
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!isSignUp) {
                            // Forgot Password
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                TextButton(onClick = {
                                    val cleanEmail = email.trim()
                                    if (cleanEmail.isBlank()) {
                                        Toast.makeText(context, "Enter your email first", Toast.LENGTH_SHORT).show()
                                    } else if (auth == null) {
                                        Toast.makeText(context, "Firebase configuration missing (google-services.json)", Toast.LENGTH_SHORT).show()
                                    } else {
                                        auth.sendPasswordResetEmail(cleanEmail)
                                            .addOnCompleteListener { task ->
                                                if (task.isSuccessful) {
                                                    Toast.makeText(context, "Password reset email sent", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "Error: ${task.exception?.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                    }
                                }) {
                                    Text("Forgot?", color = primaryCyan, fontSize = 13.sp)
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    } else {
                        // Phone Login Field
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it },
                            label = { Text("Phone Number (+1...)", color = hintColor) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryCyan,
                                unfocusedBorderColor = surfaceColor,
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                cursorColor = primaryCyan,
                                focusedContainerColor = surfaceColor,
                                unfocusedContainerColor = surfaceColor
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Login / Sign Up Primary Button
                    Button(
                        onClick = {
                            if (phoneLoginMode) {
                                Toast.makeText(context, "Phone auth requires Firebase console configuration", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val cleanEmail = email.trim()
                            val cleanPassword = password.trim()
                            if (cleanEmail.isBlank() || cleanPassword.isBlank()) {
                                Toast.makeText(context, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (auth == null) {
                                Toast.makeText(context, "Firebase configuration missing (google-services.json)", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isLoading = true
                            if (isSignUp) {
                                auth.createUserWithEmailAndPassword(cleanEmail, cleanPassword)
                                    .addOnCompleteListener { task ->
                                        isLoading = false
                                        if (task.isSuccessful) {
                                            auth.currentUser?.let { AuthManager.saveAccount(context, it) }
                                            Toast.makeText(context, "${selectedRole.label} Account Created Successfully", Toast.LENGTH_SHORT).show()
                                            onLoginSuccess(selectedRole)
                                        } else {
                                            Toast.makeText(context, "Sign Up Failed: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                            } else {
                                auth.signInWithEmailAndPassword(cleanEmail, cleanPassword)
                                    .addOnCompleteListener { task ->
                                        isLoading = false
                                        if (task.isSuccessful) {
                                            auth.currentUser?.let { AuthManager.saveAccount(context, it) }
                                            Toast.makeText(context, "Signed in as ${selectedRole.label}", Toast.LENGTH_SHORT).show()
                                            onLoginSuccess(selectedRole)
                                        } else {
                                            Toast.makeText(context, "Login Failed: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryCyan)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(22.dp))
                        } else {
                            Text(
                                text = if (isSignUp) "Sign Up as ${selectedRole.label}" else "Login to ${selectedRole.label} Portal",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Use Phone Login / Email Login Toggle Button
                    OutlinedButton(
                        onClick = { phoneLoginMode = !phoneLoginMode },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryCyan),
                        border = BorderStroke(1.dp, surfaceColor)
                    ) {
                        Text(
                            text = if (phoneLoginMode) "Use Email Login" else "Use Phone Login",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = primaryCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // OR Divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = surfaceColor)
                        Text(
                            text = "  or  ",
                            color = hintColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = surfaceColor)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Google Sign In Button
                    OutlinedButton(
                        onClick = {
                            googleClient.signOut().addOnCompleteListener {
                                val signInIntent = googleClient.signInIntent
                                googleLauncher.launch(signInIntent)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = surfaceColor,
                            contentColor = textColor
                        ),
                        border = BorderStroke(1.dp, Color.Transparent)
                    ) {
                        Text(
                            text = "Continue with Google",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Don't have an account? Sign Up / Login Toggle
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSignUp) "Already have an account? " else "Don't have an account? ",
                            color = hintColor,
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { isSignUp = !isSignUp }) {
                            Text(
                                text = if (isSignUp) "Sign In" else "Create account",
                                color = primaryCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SlidingPortalTabRow(
    selectedRole: UserRole,
    onRoleSelected: (UserRole) -> Unit,
    primaryCyan: Color,
    surfaceColor: Color,
    hintColor: Color
) {
    val isPatient = selectedRole == UserRole.PATIENT

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tab 1: Patient Portal
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onRoleSelected(UserRole.PATIENT) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Medication,
                        contentDescription = null,
                        tint = if (isPatient) primaryCyan else hintColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Patient Portal",
                        fontSize = 15.sp,
                        fontWeight = if (isPatient) FontWeight.Bold else FontWeight.Medium,
                        color = if (isPatient) primaryCyan else hintColor
                    )
                }
            }

            // Tab 2: Caregiver Portal
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onRoleSelected(UserRole.CAREGIVER) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = if (!isPatient) primaryCyan else hintColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Support Portal",
                        fontSize = 15.sp,
                        fontWeight = if (!isPatient) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isPatient) primaryCyan else hintColor
                    )
                }
            }
        }

        // Animated Indicator Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(surfaceColor)
        ) {
            val align = if (isPatient) Alignment.CenterStart else Alignment.CenterEnd
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(3.dp)
                    .align(align)
                    .background(primaryCyan, shape = RoundedCornerShape(2.dp))
            )
        }
    }
}
