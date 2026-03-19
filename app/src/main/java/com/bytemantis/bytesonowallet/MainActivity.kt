package com.bytemantis.bytesonowallet

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

// --- GLOBAL UTILITY ---
fun formatCurrency(amount: Double, isUsd: Boolean): String {
    val rate = 83.5
    return if (isUsd) "$ ${String.format("%,.2f", amount / rate)}" else "₹ ${String.format("%,.0f", amount)}"
}

// --- MAIN ENGINE ---
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("wallet_prefs", Context.MODE_PRIVATE)

        setContent {
            var isDarkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
            var portfolioMultiplier by remember { mutableStateOf(prefs.getFloat("multiplier", 1.0f).toDouble()) }
            var isUsdSelected by remember { mutableStateOf(prefs.getBoolean("is_usd", false)) }
            var authType by remember { mutableStateOf(prefs.getInt("auth_type", 0)) }
            var isAuthenticated by remember { mutableStateOf(false) }

            val saveTheme = { v: Boolean -> isDarkMode = v; prefs.edit().putBoolean("dark_mode", v).apply() }
            val saveMultiplier = { v: Double -> portfolioMultiplier = v; prefs.edit().putFloat("multiplier", v.toFloat()).apply() }
            val saveCurrency = { v: Boolean -> isUsdSelected = v; prefs.edit().putBoolean("is_usd", v).apply() }
            val saveAuthType = { type: Int -> authType = type; prefs.edit().putInt("auth_type", type).apply() }

            MaterialTheme(colorScheme = if (isDarkMode) darkColorScheme() else lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (!isAuthenticated) {
                        if (authType == 0) {
                            BiometricAuthScreen(onSuccess = { isAuthenticated = true })
                        } else {
                            LoginScreen(onLoginSuccess = { isAuthenticated = true })
                        }
                    } else {
                        BytesonowalletNavigation(
                            isDarkMode, portfolioMultiplier, isUsdSelected, authType,
                            saveTheme, saveMultiplier, saveCurrency, saveAuthType
                        )
                    }
                }
            }
        }
    }
}

// --- BIOMETRIC SECURITY ---
@Composable
fun BiometricAuthScreen(onSuccess: () -> Unit) {
    val context = LocalContext.current as FragmentActivity
    val executor = ContextCompat.getMainExecutor(context)
    val biometricPrompt = BiometricPrompt(context, executor, object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            super.onAuthenticationSucceeded(result)
            onSuccess()
        }
    })
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Security Required").setSubtitle("Confirm identity to open wallet").setNegativeButtonText("Cancel").build()

    LaunchedEffect(Unit) { biometricPrompt.authenticate(promptInfo) }

    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(Icons.Default.Lock, null, Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(24.dp))
        Text("Wallet Encrypted", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Button(onClick = { biometricPrompt.authenticate(promptInfo) }, Modifier.padding(top = 20.dp)) { Text("Unlock with Biometrics") }
    }
}

// --- ROUTER / NAVIGATION ---
@Composable
fun BytesonowalletNavigation(
    isDarkMode: Boolean, multiplier: Double, isUsd: Boolean, authType: Int,
    onThemeToggle: (Boolean) -> Unit, onMultiplierChange: (Double) -> Unit,
    onCurrencyToggle: (Boolean) -> Unit, onAuthToggle: (Int) -> Unit
) {
    var currentScreen by remember { mutableStateOf("dashboard") }
    var selectedToken by remember { mutableStateOf<Token?>(null) }

    BackHandler(enabled = currentScreen != "dashboard") { currentScreen = "dashboard" }

    when (currentScreen) {
        "dashboard" -> DashboardScreen(
            multiplier = multiplier, isUsd = isUsd,
            onTokenClick = { token -> selectedToken = token; currentScreen = "details" },
            onMarketClick = { currentScreen = "market" },
            onSettingsClick = { currentScreen = "settings" }
        )
        "details" -> TokenDetailScreen(selectedToken, multiplier, isUsd) { currentScreen = "dashboard" }
        "market" -> MarketScreen(isUsd) { currentScreen = "dashboard" }
        "settings" -> SettingsScreen(
            isDarkMode, isUsd, authType, onThemeToggle, onCurrencyToggle, onAuthToggle,
            onMultiplierChange, onProfile = { currentScreen = "profile" }, onBack = { currentScreen = "dashboard" }
        )
        "profile" -> ProfileScreen { currentScreen = "settings" }
    }
}