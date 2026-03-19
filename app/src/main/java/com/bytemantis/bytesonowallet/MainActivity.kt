package com.bytemantis.bytesonowallet

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
            // Standard States
            var isDarkMode by remember { mutableStateOf(prefs.getBoolean("dark_mode", false)) }
            var portfolioMultiplier by remember { mutableStateOf(prefs.getFloat("multiplier", 1.0f).toDouble()) }
            var isUsdSelected by remember { mutableStateOf(prefs.getBoolean("is_usd", false)) }
            var authType by remember { mutableStateOf(prefs.getInt("auth_type", 0)) }
            var isAuthenticated by remember { mutableStateOf(false) }

            // New Secret Edit States
            var tokenEditMode by remember { mutableStateOf(prefs.getBoolean("edit_mode", false)) }

            // Save Helpers
            val saveTheme = { v: Boolean -> isDarkMode = v; prefs.edit().putBoolean("dark_mode", v).apply() }
            val saveMultiplier = { v: Double -> portfolioMultiplier = v; prefs.edit().putFloat("multiplier", v.toFloat()).apply() }
            val saveCurrency = { v: Boolean -> isUsdSelected = v; prefs.edit().putBoolean("is_usd", v).apply() }
            val saveAuthType = { type: Int -> authType = type; prefs.edit().putInt("auth_type", type).apply() }
            val saveEditMode = { v: Boolean -> tokenEditMode = v; prefs.edit().putBoolean("edit_mode", v).apply() }

            // Lock Duration Engine
            val getLockDuration: (String) -> String = { symbol -> prefs.getString("lock_$symbol", "2 Years") ?: "2 Years" }
            val saveLockDuration: (String, String) -> Unit = { symbol, duration -> prefs.edit().putString("lock_$symbol", duration).apply() }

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
                            isDarkMode, portfolioMultiplier, isUsdSelected, authType, tokenEditMode,
                            saveTheme, saveMultiplier, saveCurrency, saveAuthType, saveEditMode,
                            getLockDuration, saveLockDuration
                        )
                    }
                }
            }
        }
    }
}