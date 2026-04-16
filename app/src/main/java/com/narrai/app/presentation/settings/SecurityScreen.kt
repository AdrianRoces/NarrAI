package com.narrai.app.presentation.settings

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavController
import com.narrai.app.data.local.prefs.NarraiSecurityManager
import com.narrai.app.data.local.prefs.PinManager
import com.narrai.app.presentation.auth.DialogNumberPad
import com.narrai.app.ui.theme.*
import kotlinx.coroutines.delay

// ─── Security Screen ───────────────────────────────────────────────────────
@Composable
fun SecurityScreen(navController: NavController) {
    val context = LocalContext.current
    val securityManager = remember { NarraiSecurityManager(context) }
    val pinManager      = remember { PinManager(context) }

    var appLockEnabled             by remember { mutableStateOf(securityManager.isAppLockEnabled()) }
    var fingerprintEnabled         by remember { mutableStateOf(securityManager.isFingerprintEnabled()) }

    // Dialog Triggers
    var showSecurityQuestionScreen by remember { mutableStateOf(false) }
    var showPinGateForQuestion     by remember { mutableStateOf(false) }
    var showPinGateForDisable      by remember { mutableStateOf(false) }
    var showPinGateForChange       by remember { mutableStateOf(false) }

    var showManagePinDialog        by remember { mutableStateOf(false) }
    var isChangingPin              by remember { mutableStateOf(false) }

    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
    val hasBiometrics = remember {
        BiometricManager.from(context).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    // ── PIN gates for various secure actions ─────────────
    if (showPinGateForQuestion) {
        PinVerificationDialog(
            pinManager = pinManager,
            onSuccess  = {
                showPinGateForQuestion = false
                showSecurityQuestionScreen = true
            },
            onDismiss  = { showPinGateForQuestion = false }
        )
    }

    if (showPinGateForDisable) {
        PinVerificationDialog(
            pinManager = pinManager,
            onSuccess  = {
                showPinGateForDisable = false
                appLockEnabled = false
                securityManager.setAppLockEnabled(false)
                fingerprintEnabled = false
                securityManager.setFingerprintEnabled(false)
            },
            onDismiss  = { showPinGateForDisable = false }
        )
    }

    if (showPinGateForChange) {
        PinVerificationDialog(
            pinManager = pinManager,
            onSuccess  = {
                showPinGateForChange = false
                isChangingPin = true
                showManagePinDialog = true
            },
            onDismiss  = { showPinGateForChange = false }
        )
    }

    // ── Unified PIN Setup/Change Dialog ─────────────
    if (showManagePinDialog) {
        ManagePinDialog(
            pinManager = pinManager,
            isChanging = isChangingPin,
            onSuccess  = {
                showManagePinDialog = false
                if (!isChangingPin) {
                    // It was an initial setup for the lock
                    appLockEnabled = true
                    securityManager.setAppLockEnabled(true)
                }
            },
            onDismiss  = { showManagePinDialog = false }
        )
    }

    if (showSecurityQuestionScreen) {
        SetSecurityQuestionScreen(
            securityManager = securityManager,
            onBack          = { showSecurityQuestionScreen = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // ── Top Bar ────────────────────────────────────────────────────
        Box(
            modifier         = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter            = painterResource(id = com.narrai.app.R.drawable.narraiword),
                contentDescription = "NarrAI Word Logo",
                modifier           = Modifier.width(75.dp).height(27.dp),
                contentScale       = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector        = Icons.Outlined.ArrowBackIosNew,
                    contentDescription = "Back",
                    tint               = TextDark,
                    modifier           = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                "Security",
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize   = 22.sp,
                color      = TextDark
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        LockStatusCard(isLocked = appLockEnabled)

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "App Lock",
            fontFamily = Inter,
            fontWeight = FontWeight.SemiBold,
            fontSize   = 15.sp,
            color      = PrimaryBlue,
            modifier   = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        SecurityToggleRow(
            icon     = Icons.Outlined.Lock,
            label    = "Diary Lock",
            subtitle = if (appLockEnabled) "App is locked when inactive" else "App stays open when inactive",
            checked  = appLockEnabled,
            onCheckedChange = { enabled ->
                if (enabled) {
                    if (!pinManager.hasPin()) {
                        isChangingPin = false
                        showManagePinDialog = true
                    } else {
                        appLockEnabled = true
                        securityManager.setAppLockEnabled(true)
                    }
                } else {
                    if (pinManager.hasPin()) {
                        showPinGateForDisable = true
                    } else {
                        appLockEnabled = false
                        securityManager.setAppLockEnabled(false)
                        fingerprintEnabled = false
                        securityManager.setFingerprintEnabled(false)
                    }
                }
            }
        )

        // Explicitly show "Set Passcode" vs "Change Passcode" for clarity
        if (!pinManager.hasPin()) {
            SecurityActionRow(
                icon     = Icons.Outlined.Lock,
                label    = "Set Passcode",
                subtitle = "Create a 4-digit PIN",
                onClick  = {
                    isChangingPin = false
                    showManagePinDialog = true
                }
            )
        } else {
            SecurityActionRow(
                icon     = Icons.Outlined.LockReset,
                label    = "Change Passcode",
                subtitle = "Update your 4-digit PIN",
                onClick  = { showPinGateForChange = true }
            )
        }

        // ── Security Question — PIN gated ─────────────────────────────
        SecurityActionRow(
            icon     = Icons.Outlined.HelpOutline,
            label    = "Set Security Question",
            subtitle = if (securityManager.hasSecurityQuestion())
                "Security question is set  •  PIN required to change"
            else
                "Used in case you forgot your passcode",
            onClick  = {
                if (pinManager.hasPin()) {
                    showPinGateForQuestion = true
                } else {
                    showSecurityQuestionScreen = true
                }
            }
        )

        SecurityToggleRow(
            icon     = Icons.Outlined.Fingerprint,
            label    = "Fingerprint",
            subtitle = when {
                !hasBiometrics     -> "No fingerprint enrolled on this device"
                !appLockEnabled    -> "Enable Diary Lock first"
                fingerprintEnabled -> "Fingerprint unlock is active"
                else               -> "Use fingerprint to unlock the app"
            },
            checked  = fingerprintEnabled,
            enabled  = hasBiometrics && appLockEnabled,
            onCheckedChange = { enabled ->
                if (hasBiometrics && appLockEnabled) {
                    if (enabled) {
                        val activity = context as FragmentActivity
                        val executor = ContextCompat.getMainExecutor(context)
                        val biometricPrompt = BiometricPrompt(
                            activity, executor,
                            object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                    fingerprintEnabled = true
                                    securityManager.setFingerprintEnabled(true)
                                }
                                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {}
                                override fun onAuthenticationFailed() {}
                            }
                        )
                        biometricPrompt.authenticate(
                            BiometricPrompt.PromptInfo.Builder()
                                .setTitle("Enable Fingerprint")
                                .setSubtitle("Confirm your fingerprint to enable")
                                .setNegativeButtonText("Cancel")
                                .build()
                        )
                    } else {
                        fingerprintEnabled = false
                        securityManager.setFingerprintEnabled(false)
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// ── PIN Visuals specifically for Settings Dialogs ──────────────────────────
@Composable
private fun SettingsPinDots(filled: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { index ->
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (index < filled) PrimaryBlue else Color(0xFFD0D0D0))
            )
        }
    }
}

// ── Unified PIN Setup/Change Dialog ───────────────────────────────────────
@Composable
private fun ManagePinDialog(
    pinManager: PinManager,
    isChanging: Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var newPin       by remember { mutableStateOf("") }
    var confirmPin   by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Color.White,
        shape            = RoundedCornerShape(24.dp),
        modifier         = Modifier.widthIn(max = 320.dp),
        title = {
            Text(
                text = if (isConfirming) "Confirm PIN" else if (isChanging) "Enter New PIN" else "Create a PIN",
                fontFamily = Inter, fontWeight = FontWeight.Bold,
                fontSize = 18.sp, color = TextDark,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isConfirming) "Enter your PIN again to confirm"
                    else "Enter a 4-digit PIN to secure your journal",
                    fontFamily = Inter, fontSize = 13.sp,
                    color = TextGray, textAlign = TextAlign.Center
                )
                if (errorMessage.isNotEmpty()) {
                    Text(errorMessage, fontFamily = Inter, fontSize = 13.sp,
                        color = Color.Red, textAlign = TextAlign.Center)
                }
                SettingsPinDots(if (isConfirming) confirmPin.length else newPin.length)
                DialogNumberPad { key ->
                    errorMessage = ""
                    if (isConfirming) {
                        when (key) {
                            "⌫" -> if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                            else -> if (confirmPin.length < 4) {
                                confirmPin += key
                                if (confirmPin.length == 4) {
                                    if (confirmPin == newPin) {
                                        pinManager.savePin(newPin)
                                        onSuccess()
                                    } else {
                                        errorMessage = "PINs don't match. Try again."
                                        confirmPin = ""
                                        isConfirming = false
                                        newPin = ""
                                    }
                                }
                            }
                        }
                    } else {
                        when (key) {
                            "⌫" -> if (newPin.isNotEmpty()) newPin = newPin.dropLast(1)
                            else -> if (newPin.length < 4) {
                                newPin += key
                                if (newPin.length == 4) isConfirming = true
                            }
                        }
                    }
                }
            }
        },
        confirmButton  = {},
        dismissButton  = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = Inter, color = PrimaryBlue)
            }
        }
    )
}

// ── PIN verification dialog ───────────────────────────────────────────────
@Composable
private fun PinVerificationDialog(
    pinManager: PinManager,
    onSuccess:  () -> Unit,
    onDismiss:  () -> Unit
) {
    var pin          by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Color.White,
        shape            = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier            = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint               = PrimaryBlue,
                    modifier           = Modifier.size(32.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Verify your PIN",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Bold,
                    fontSize   = 18.sp,
                    color      = TextDark,
                    textAlign  = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier            = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Enter your PIN to verify your identity",
                    fontFamily = Inter,
                    fontSize   = 13.sp,
                    color      = TextDark.copy(alpha = 0.6f),
                    textAlign  = TextAlign.Center
                )

                if (errorMessage.isNotEmpty()) {
                    Text(
                        errorMessage,
                        fontFamily = Inter,
                        fontSize   = 13.sp,
                        color      = Color.Red,
                        textAlign  = TextAlign.Center
                    )
                }

                // PIN dots
                SettingsPinDots(pin.length)

                // Compact number pad
                DialogNumberPad { key ->
                    errorMessage = ""
                    when (key) {
                        "⌫" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                        else -> if (pin.length < 4) {
                            pin += key
                            if (pin.length == 4) {
                                if (pin == pinManager.getPin()) {
                                    onSuccess()
                                } else {
                                    errorMessage = "Incorrect PIN. Try again."
                                    pin          = ""
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton  = {},
        dismissButton  = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel", fontFamily = Inter, color = TextDark.copy(alpha = 0.6f))
            }
        }
    )
}

// ── Lock Status Visual Card ────────────────────────────────────────────────
@Composable
private fun LockStatusCard(isLocked: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .background(
                color = if (isLocked) Color(0xFFEDF5FF) else Color(0xFFF5F5F5),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector        = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
            contentDescription = null,
            tint               = if (isLocked) PrimaryBlue else TextGray,
            modifier           = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text       = if (isLocked) "Diary lock activated" else "Diary lock disabled",
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize   = 15.sp,
            color      = if (isLocked) PrimaryBlue else TextGray
        )
    }
}

// ── Toggle Row ────────────────────────────────────────────────────────────
@Composable
private fun SecurityToggleRow(
    icon: ImageVector,
    label: String,
    subtitle: String = "",
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = if (enabled) TextDark else TextGray, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp,
                color = if (enabled) TextDark else TextGray)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, fontFamily = Inter, fontSize = 13.sp, color = TextGray)
            }
        }
        Switch(
            checked         = checked,
            onCheckedChange = null,
            enabled         = enabled,
            colors          = SwitchDefaults.colors(
                checkedThumbColor   = Color.White,
                checkedTrackColor   = PrimaryBlue,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCCCCCC)
            )
        )
    }
}

// ── Action Row ────────────────────────────────────────────────────────────
@Composable
private fun SecurityActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String = "",
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = TextDark, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = TextDark)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, fontFamily = Inter, fontSize = 13.sp, color = TextGray)
            }
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = TextGray, modifier = Modifier.size(20.dp))
    }
}

// ─── Set Security Question Screen ─────────────────────────────────────────
@Composable
fun SetSecurityQuestionScreen(
    securityManager: NarraiSecurityManager,
    onBack: () -> Unit
) {
    val questions = listOf(
        "What is your favorite color?",
        "What is your mother's maiden name?",
        "What was your first pet's name?",
        "What city were you born in?",
        "What is the name of your primary school?",
        "What is your favorite movie?",
        "What was the make of your first car?"
    )

    var selectedQuestion by remember {
        mutableStateOf(
            if (securityManager.hasSecurityQuestion()) securityManager.getSecurityQuestion()
            else questions.first()
        )
    }
    var answer        by remember { mutableStateOf("") }
    var answerVisible by remember { mutableStateOf(false) }
    var expanded      by remember { mutableStateOf(false) }
    var showSuccess   by remember { mutableStateOf(false) }
    var errorMessage  by remember { mutableStateOf("") }

    if (showSuccess) {
        LaunchedEffect(Unit) {
            delay(1200)
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
    ) {
        Box(
            modifier         = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter            = painterResource(id = com.narrai.app.R.drawable.narraiword),
                contentDescription = "NarrAI Word Logo",
                modifier           = Modifier.width(75.dp).height(27.dp),
                contentScale       = ContentScale.Fit
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBackIosNew, "Back", tint = TextDark, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(4.dp))
            Text("Set Security Question", fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = TextDark)
        }

        Spacer(Modifier.height(32.dp))

        Column(
            modifier            = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Please set a security question",
                fontFamily = Inter,
                fontSize   = 15.sp,
                color      = TextGray
            )

            Spacer(Modifier.height(24.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick  = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = TextDark),
                    border   = ButtonDefaults.outlinedButtonBorder
                ) {
                    Text(selectedQuestion, fontFamily = Inter, fontSize = 14.sp, color = TextDark, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.ArrowDropDown, null, tint = TextGray)
                }

                DropdownMenu(
                    expanded          = expanded,
                    onDismissRequest  = { expanded = false },
                    modifier          = Modifier.background(Color.White)
                ) {
                    questions.forEach { question ->
                        DropdownMenuItem(
                            text    = { Text(question, fontFamily = Inter, fontSize = 13.sp, color = TextDark) },
                            onClick = { selectedQuestion = question; expanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value         = answer,
                onValueChange = { answer = it; errorMessage = "" },
                modifier      = Modifier.fillMaxWidth(),
                placeholder   = { Text("Your answer", fontFamily = Inter, fontSize = 14.sp, color = TextGray) },
                singleLine    = true,
                visualTransformation = if (answerVisible) VisualTransformation.None
                else PasswordVisualTransformation(),
                trailingIcon  = {
                    IconButton(onClick = { answerVisible = !answerVisible }) {
                        Icon(
                            if (answerVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            null,
                            tint = TextGray
                        )
                    }
                },
                shape  = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = PrimaryBlue,
                    unfocusedBorderColor = Color(0xFFCCCCCC),
                    focusedTextColor     = TextDark,
                    unfocusedTextColor   = TextDark
                ),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Inter, fontSize = 14.sp)
            )

            if (errorMessage.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(errorMessage, fontFamily = Inter, fontSize = 13.sp, color = Color.Red)
            }

            Spacer(Modifier.height(24.dp))

            if (showSuccess) {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                    Text("Security question saved!", fontFamily = Inter, fontSize = 14.sp, color = Color(0xFF4CAF50), fontWeight = FontWeight.Medium)
                }
            } else {
                Button(
                    onClick  = {
                        if (answer.trim().isEmpty()) {
                            errorMessage = "Please enter an answer."
                        } else {
                            securityManager.saveSecurityQuestion(selectedQuestion, answer.trim())
                            showSuccess = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Color(0xFF384A47))
                ) {
                    Text("Confirm", fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = Color.White)
                }
            }
        }
    }
}