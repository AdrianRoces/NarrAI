package com.narrai.app.presentation.auth

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.narrai.app.R
import com.narrai.app.Screen
import com.narrai.app.data.local.prefs.AppLockManager
import com.narrai.app.data.local.prefs.NarraiSecurityManager
import com.narrai.app.data.local.prefs.PinManager
import com.narrai.app.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun PinEntryScreen(
    navController: NavController,
    pinManager: PinManager,
    securityManager: NarraiSecurityManager,
    @Suppress("UNUSED_PARAMETER") onSuccessDestination: String = Screen.Dashboard.route
) {
    val context = LocalContext.current
    val hasPin  = remember { pinManager.hasPin() }

    if (hasPin) {
        EnterPinScreen(
            navController        = navController,
            pinManager           = pinManager,
            securityManager      = securityManager,
            context              = context,
            onSuccessDestination = onSuccessDestination
        )
    } else {
        SetupPinScreen(
            navController   = navController,
            pinManager      = pinManager,
            securityManager = securityManager
        )
    }
}

@Composable
private fun PinScreenLogo() {
    Box(
        modifier         = Modifier.fillMaxWidth().padding(top = 52.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter            = painterResource(id = R.drawable.narraiword),
            contentDescription = "NarrAI",
            modifier           = Modifier.width(90.dp).height(34.dp),
            contentScale       = ContentScale.Fit
        )
    }
}

@Composable
private fun PinDots(filled: Int) {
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

@Composable
fun NumberPad(onKeyPress: (String) -> Unit) {
    val buttons = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("",  "0", "⌫")
    )
    buttons.forEach { row ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            row.forEach { key ->
                if (key.isEmpty()) {
                    Spacer(modifier = Modifier.size(70.dp))
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEFEFEF))
                            .clickable { onKeyPress(key) }
                    ) {
                        Text(key, fontFamily = Inter, fontSize = 20.sp,
                            fontWeight = FontWeight.Medium, color = TextDark)
                    }
                }
            }
        }
    }
}

@Composable
fun SetupPinScreen(
    navController: NavController,
    pinManager: PinManager,
    securityManager: NarraiSecurityManager
) {
    var pin          by remember { mutableStateOf("") }
    var confirmPin   by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize().background(White)) {
        Column(
            modifier            = Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PinScreenLogo()
            Spacer(Modifier.height(32.dp))
            Text(
                text          = if (isConfirming) "CONFIRM PIN" else "SET YOUR PIN",
                fontFamily    = Inter, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                letterSpacing = 4.sp, color = TextDark
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text       = if (isConfirming) "Enter your PIN again to confirm"
                else "Create a 4-digit PIN to secure your journal",
                fontFamily = Inter, fontSize = 13.sp,
                color      = TextGray, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            if (errorMessage.isNotEmpty()) {
                Text(errorMessage, fontFamily = Inter, fontSize = 13.sp,
                    color = Color.Red, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(24.dp))
            PinDots(if (isConfirming) confirmPin.length else pin.length)
            Spacer(Modifier.height(48.dp))
            NumberPad { key ->
                errorMessage = ""
                if (isConfirming) {
                    when (key) {
                        "⌫" -> if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                        else -> if (confirmPin.length < 4) {
                            confirmPin += key
                            if (confirmPin.length == 4) {
                                if (confirmPin == pin) {
                                    pinManager.savePin(pin)
                                    securityManager.setAppLockEnabled(true) // Enable app lock seamlessly

                                    if (navController.previousBackStackEntry != null) {
                                        navController.popBackStack()
                                    } else {
                                        navController.navigate(Screen.Dashboard.route) {
                                            popUpTo(Screen.Pin.route) { inclusive = true }
                                        }
                                    }
                                } else {
                                    errorMessage = "PINs don't match. Try again."
                                    confirmPin   = ""
                                }
                            }
                        }
                    }
                } else {
                    when (key) {
                        "⌫" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                        else -> if (pin.length < 4) {
                            pin += key
                            if (pin.length == 4) isConfirming = true
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnterPinScreen(
    navController: NavController,
    pinManager: PinManager,
    securityManager: NarraiSecurityManager,
    context: Context,
    onSuccessDestination: String
) {
    var pin              by remember { mutableStateOf("") }
    var errorMessage     by remember { mutableStateOf("") }
    var showForgotDialog by remember { mutableStateOf(false) }
    val activity         = context as FragmentActivity
    val appLockManager   = remember { AppLockManager(context) }

    // Fallback to weak authenticators if strong ones (like 3D face unlock/ultrasonic) aren't available on the user's phone.
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    // Block hardware back button to prevent users bypassing the lock screen
    BackHandler {
        activity.finishAffinity()
    }

    fun navigateToDestination() {
        // We must clear the lock state BEFORE navigating away from the PIN screen
        appLockManager.clearLock()

        if (navController.previousBackStackEntry != null) {
            // Active session lock: The Pin screen was pushed OVER another screen.
            // Popping the Pin screen beautifully restores the exact screen underneath.
            navController.popBackStack(Screen.Pin.route, inclusive = true)
        } else {
            // Cold start / Fresh app launch:
            // We force a return to the Dashboard to prevent jumping into old, potentially
            // invalid states restored by Android's Auto Backup feature.
            navController.navigate(onSuccessDestination) {
                popUpTo(Screen.Pin.route) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun launchBiometric() {
        val executor = ContextCompat.getMainExecutor(context)
        BiometricPrompt(
            activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    navigateToDestination()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {}
                override fun onAuthenticationFailed() {}
            }
        ).authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("NarrAI")
                .setSubtitle("Verify your identity")
                .setDescription("Use your fingerprint to access your journal")
                .setNegativeButtonText("Use PIN instead")
                .build()
        )
    }

    LaunchedEffect(Unit) {
        delay(300)
        if (securityManager.isFingerprintEnabled() &&
            BiometricManager.from(context).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
        ) {
            launchBiometric()
        }
    }

    if (showForgotDialog) {
        ForgotPinDialog(
            securityManager = securityManager,
            pinManager      = pinManager,
            onSuccess       = { showForgotDialog = false; navigateToDestination() },
            onDismiss       = { showForgotDialog = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(White)) {
        Column(
            modifier            = Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PinScreenLogo()
            Spacer(Modifier.height(32.dp))
            Text(
                text          = "ENTER PIN",
                fontFamily    = Inter, fontWeight = FontWeight.Bold,
                fontSize      = 18.sp, letterSpacing = 4.sp, color = TextDark
            )
            Spacer(Modifier.height(8.dp))
            if (errorMessage.isNotEmpty()) {
                Text(errorMessage, fontFamily = Inter, fontSize = 13.sp,
                    color = Color.Red, textAlign = TextAlign.Center)
            } else {
                Spacer(Modifier.height(18.dp))
            }
            Spacer(Modifier.height(12.dp))
            PinDots(pin.length)
            Spacer(Modifier.height(48.dp))
            NumberPad { key ->
                errorMessage = ""
                when (key) {
                    "⌫" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                    else -> if (pin.length < 4) {
                        pin += key
                        if (pin.length == 4) {
                            if (pin == pinManager.getPin()) {
                                navigateToDestination()
                            } else {
                                errorMessage = "Incorrect PIN. Try again."
                                pin          = ""
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            if (securityManager.hasSecurityQuestion()) {
                Text("Forgot PIN?", fontFamily = Inter, fontSize = 14.sp, color = PrimaryBlue,
                    modifier = Modifier.clickable { showForgotDialog = true })
            }
            Spacer(Modifier.height(12.dp))
            if (securityManager.isFingerprintEnabled() &&
                BiometricManager.from(context).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
            ) {
                TextButton(onClick = { launchBiometric() }) {
                    Text("Use Fingerprint Instead", fontFamily = Inter,
                        fontSize = 14.sp, color = PrimaryBlue)
                }
            }
        }
    }
}

@Composable
private fun ForgotPinDialog(
    securityManager: NarraiSecurityManager,
    pinManager: PinManager,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val question        = securityManager.getSecurityQuestion()
    var answer          by remember { mutableStateOf("") }
    var answerVisible   by remember { mutableStateOf(false) }
    var errorMessage    by remember { mutableStateOf("") }
    var showResetScreen by remember { mutableStateOf(false) }
    var isError         by remember { mutableStateOf(false) }

    if (showResetScreen) {
        ResetPinDialog(pinManager = pinManager, onSuccess = onSuccess, onDismiss = onDismiss)
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Color.White,
        shape            = RoundedCornerShape(24.dp),
        modifier         = Modifier.widthIn(max = 340.dp),
        title = {
            Text("Forgot PIN?", fontFamily = Inter, fontWeight = FontWeight.Bold,
                fontSize = 18.sp, color = TextDark,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(question, fontFamily = Inter, fontWeight = FontWeight.Medium,
                    fontSize = 15.sp, color = TextDark)
                OutlinedTextField(
                    value         = answer,
                    onValueChange = { answer = it; errorMessage = ""; isError = false },
                    modifier      = Modifier.fillMaxWidth(),
                    placeholder   = {
                        Text("Your answer", fontFamily = Inter, fontSize = 14.sp, color = TextGray)
                    },
                    singleLine           = true,
                    isError              = isError,
                    visualTransformation = if (answerVisible) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { answerVisible = !answerVisible }) {
                            Icon(
                                if (answerVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                null, tint = TextGray
                            )
                        }
                    },
                    shape  = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = if (isError) Color.Red else PrimaryBlue,
                        unfocusedBorderColor = if (isError) Color.Red else Color(0xFFCCCCCC),
                        focusedTextColor     = TextDark,
                        unfocusedTextColor   = TextDark,
                        errorBorderColor     = Color.Red,
                        errorTextColor       = Color.Red
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Inter, fontSize = 14.sp)
                )
                if (errorMessage.isNotEmpty()) {
                    Text(errorMessage, fontFamily = Inter, fontSize = 13.sp, color = Color.Red)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (answer.trim().lowercase() == securityManager.getSecurityAnswer()) {
                        showResetScreen = true
                    } else {
                        errorMessage = "Incorrect answer. Try again."; isError = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF384A47)),
                shape  = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirm", fontFamily = Inter, color = Color.White,
                    modifier = Modifier.padding(vertical = 4.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel", fontFamily = Inter, color = PrimaryBlue)
            }
        }
    )
}

@Composable
private fun ResetPinDialog(
    pinManager: PinManager,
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
                text = if (isConfirming) "Confirm New PIN" else "Set New PIN",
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
                    text = if (isConfirming) "Enter your new PIN again to confirm"
                    else "Enter a new 4-digit PIN",
                    fontFamily = Inter, fontSize = 13.sp,
                    color = TextGray, textAlign = TextAlign.Center
                )
                if (errorMessage.isNotEmpty()) {
                    Text(errorMessage, fontFamily = Inter, fontSize = 13.sp,
                        color = Color.Red, textAlign = TextAlign.Center)
                }
                PinDots(if (isConfirming) confirmPin.length else newPin.length)
                DialogNumberPad { key ->
                    errorMessage = ""
                    if (isConfirming) {
                        when (key) {
                            "⌫" -> if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                            else -> if (confirmPin.length < 4) {
                                confirmPin += key
                                if (confirmPin.length == 4) {
                                    if (confirmPin == newPin) {
                                        pinManager.savePin(newPin); onSuccess()
                                    } else {
                                        errorMessage = "PINs don't match. Try again."
                                        confirmPin = ""; isConfirming = false; newPin = ""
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

@Composable
fun DialogNumberPad(onKeyPress: (String) -> Unit) {
    val buttons = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("",  "0", "⌫")
    )
    buttons.forEach { row ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            row.forEach { key ->
                if (key.isEmpty()) {
                    Spacer(modifier = Modifier.size(50.dp))
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEFEFEF))
                            .clickable { onKeyPress(key) }
                    ) {
                        Text(key, fontFamily = Inter, fontSize = 18.sp,
                            fontWeight = FontWeight.Medium, color = TextDark)
                    }
                }
            }
        }
    }
}