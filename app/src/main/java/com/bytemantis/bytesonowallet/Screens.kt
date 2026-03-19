package com.bytemantis.bytesonowallet

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay
import kotlin.random.Random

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

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("Bytesonowallet", fontSize = 34.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(40.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it; showError = false },
            label = { Text("Secondary PIN") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        if (showError) Text("Access Denied", color = MaterialTheme.colorScheme.error)
        Button(onClick = { if (password == "bytemantis") onLoginSuccess() else showError = true },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) { Text("ENTER") }
    }
}

// --- ROUTER / NAVIGATION ---
@Composable
fun BytesonowalletNavigation(
    isDarkMode: Boolean, multiplier: Double, isUsd: Boolean, authType: Int, tokenEditMode: Boolean,
    onThemeToggle: (Boolean) -> Unit, onMultiplierChange: (Double) -> Unit,
    onCurrencyToggle: (Boolean) -> Unit, onAuthToggle: (Int) -> Unit, onEditModeToggle: (Boolean) -> Unit,
    getLockDuration: (String) -> String, saveLockDuration: (String, String) -> Unit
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
        "details" -> TokenDetailScreen(
            selectedToken, multiplier, isUsd, tokenEditMode,
            getLockDuration, saveLockDuration, onBack = { currentScreen = "dashboard" }
        )
        "market" -> MarketScreen(isUsd) { currentScreen = "dashboard" }
        "settings" -> SettingsScreen(
            isDarkMode, isUsd, authType, tokenEditMode,
            onThemeToggle, onCurrencyToggle, onAuthToggle, onMultiplierChange, onEditModeToggle,
            onProfile = { currentScreen = "profile" }, onBack = { currentScreen = "dashboard" }
        )
        "profile" -> ProfileScreen { currentScreen = "settings" }
    }
}

// --- MAIN SCREENS ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(multiplier: Double, isUsd: Boolean, onTokenClick: (Token) -> Unit, onMarketClick: () -> Unit, onSettingsClick: () -> Unit) {
    var isBalanceVisible by remember { mutableStateOf(false) }
    var tickingTotal by remember { mutableStateOf(640000.0 * multiplier) }
    LaunchedEffect(multiplier) { while (true) { delay(500); tickingTotal = (640000.0 * multiplier) + Random.nextInt(-400, 400) } }

    Scaffold(topBar = { TopAppBar(title = { Text("Bytesonowallet") }, actions = { IconButton(onClick = onSettingsClick) { Icon(Icons.Default.Settings, null) } }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Card(Modifier.fillMaxWidth().padding(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(24.dp)) {
                    Text("Portfolio Value (${if(isUsd) "USD" else "INR"})", color = MaterialTheme.colorScheme.onPrimaryContainer.copy(0.7f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val display = if (isBalanceVisible) formatCurrency(tickingTotal, isUsd) else if (isUsd) "$ ******" else "₹ ******"
                        Text(display, fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
                        IconButton(onClick = { isBalanceVisible = !isBalanceVisible }) { Icon(if (isBalanceVisible) Icons.Default.PlayArrow else Icons.Default.MoreVert, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                    }
                }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) { items(WalletRepo.myAssets) { AssetRow(it, multiplier, isUsd) { onTokenClick(it) } } }
            Button(onClick = onMarketClick, Modifier.fillMaxWidth().padding(16.dp)) { Text("Global Marketplace") }
        }
    }
}

@Composable
fun AssetRow(token: Token, multiplier: Double, isUsd: Boolean, onClick: () -> Unit) {
    var livePrice by remember { mutableStateOf(token.currentPrice * multiplier) }
    LaunchedEffect(multiplier) { while (true) { delay(600); livePrice = (token.currentPrice * multiplier) + Random.nextDouble(-10.0, 10.0) } }
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onClick() }) {
        Row(Modifier.padding(16.dp).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column { Text(token.name, fontWeight = FontWeight.Bold); Text("${token.quantity} ${token.symbol}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(formatCurrency(livePrice * token.quantity, isUsd), color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TokenDetailScreen(
    token: Token?, multiplier: Double, isUsd: Boolean, isEditMode: Boolean,
    getLockDuration: (String) -> String, saveLockDuration: (String, String) -> Unit, onBack: () -> Unit
) {
    if (token == null) return

    var currentLock by remember(token.symbol) { mutableStateOf(getLockDuration(token.symbol)) }
    var editInput by remember(token.symbol) { mutableStateOf(currentLock) }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text(token.name, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(16.dp))

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(16.dp)) {
                Text("TOKEN DETAILS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Balance: ${token.quantity} ${token.symbol}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Divider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.2f))
                Text("Initial Buy: ${formatCurrency(token.initialTotalCost, isUsd)}", color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text("Recorded: ${token.buyTimestamp}", color = MaterialTheme.colorScheme.onSecondaryContainer)

                Divider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.2f))

                // --- NEW LOCKING LOGIC ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, null, tint = Color.Red, modifier = Modifier.size(16.dp))
                    Text(" Status: LOCKED", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                if (isEditMode) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editInput,
                        onValueChange = { editInput = it },
                        label = { Text("Edit Unlock Time") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            currentLock = editInput
                            saveLockDuration(token.symbol, editInput)
                        },
                        modifier = Modifier.padding(top = 8.dp)
                    ) { Text("Save Duration") }
                } else {
                    Text("Time to unlock/sell: $currentLock", color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("CURRENT WORTH", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatCurrency(token.currentTotalValue * multiplier, isUsd), fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFF2E7D32))
    }
}

@Composable
fun SettingsScreen(
    isDark: Boolean, isUsd: Boolean, authType: Int, tokenEditMode: Boolean,
    onDark: (Boolean) -> Unit, onUsd: (Boolean) -> Unit, onAuth: (Int) -> Unit,
    onMult: (Double) -> Unit, onEditModeToggle: (Boolean) -> Unit,
    onProfile: () -> Unit, onBack: () -> Unit
) {
    var showSecretDialog by remember { mutableStateOf(false) }
    var tempMult by remember { mutableStateOf("") }

    var currentPhase by remember { mutableStateOf(1) }
    var clicksInCurrentPhase by remember { mutableStateOf(0) }
    var lastClickTime by remember { mutableStateOf(0L) }

    val handleSecretClick = {
        val currentTime = System.currentTimeMillis()
        val timeSinceLast = currentTime - lastClickTime
        lastClickTime = currentTime

        when (currentPhase) {
            1 -> { clicksInCurrentPhase = 1; currentPhase = 2 }
            2 -> {
                if (clicksInCurrentPhase == 1) {
                    if (timeSinceLast in 500..2000) clicksInCurrentPhase = 2 else { clicksInCurrentPhase = 1; currentPhase = 2 }
                } else if (clicksInCurrentPhase == 2) {
                    if (timeSinceLast < 400) { clicksInCurrentPhase = 3; currentPhase = 3 } else { clicksInCurrentPhase = 1; currentPhase = 2 }
                } else if (clicksInCurrentPhase == 3) {
                    clicksInCurrentPhase = 1; currentPhase = 2
                }
            }
            3 -> {
                if (clicksInCurrentPhase == 3) {
                    if (timeSinceLast in 500..2000) clicksInCurrentPhase = 4 else { clicksInCurrentPhase = 1; currentPhase = 2 }
                } else if (clicksInCurrentPhase == 4) {
                    if (timeSinceLast < 400) clicksInCurrentPhase = 5 else { clicksInCurrentPhase = 1; currentPhase = 2 }
                } else if (clicksInCurrentPhase == 5) {
                    if (timeSinceLast < 400) { showSecretDialog = true; clicksInCurrentPhase = 0; currentPhase = 1 }
                    else { clicksInCurrentPhase = 1; currentPhase = 2 }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold)

        ListItem(headlineContent = { Text("Profile") }, modifier = Modifier.clickable { onProfile() }, leadingContent = { Icon(Icons.Default.Person, null) })
        ListItem(headlineContent = { Text("App Theme") }, trailingContent = { Switch(checked = isDark, onCheckedChange = onDark) })
        ListItem(headlineContent = { Text("Primary Currency (USD $)") }, trailingContent = { Switch(checked = isUsd, onCheckedChange = onUsd) })

        Divider(Modifier.padding(vertical = 8.dp))
        Text("Security Method", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp))
        ListItem(headlineContent = { Text("Fingerprint / Biometric") }, trailingContent = { RadioButton(selected = authType == 0, onClick = { onAuth(0) }) }, modifier = Modifier.clickable { onAuth(0) })
        ListItem(headlineContent = { Text("Secure PIN") }, trailingContent = { RadioButton(selected = authType == 1, onClick = { onAuth(1) }) }, modifier = Modifier.clickable { onAuth(1) })

        Spacer(Modifier.weight(1f))
        Text("Version 1.0.4-build", modifier = Modifier.align(Alignment.CenterHorizontally).alpha(0.05f).clickable { handleSecretClick() }.padding(16.dp), fontSize = 12.sp)
    }

    if (showSecretDialog) {
        AlertDialog(onDismissRequest = { showSecretDialog = false },
            title = { Text("Admin Overrides") },
            text = {
                Column {
                    OutlinedTextField(value = tempMult, onValueChange = { tempMult = it }, label = { Text("Global Multiplier") })
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Token Edit Mode", fontWeight = FontWeight.Bold)
                        Switch(
                            checked = tokenEditMode,
                            onCheckedChange = onEditModeToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF2E7D32), // Green when ON
                                uncheckedThumbColor = Color.Red,       // Red when OFF
                                uncheckedTrackColor = Color.Red.copy(alpha = 0.3f)
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    tempMult.toDoubleOrNull()?.let { onMult(it) }
                    showSecretDialog = false
                }) { Text("APPLY") }
            }
        )
    }
}

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text("Identity", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("Account Holder", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        Text("Manoj Sethumadhavan Nair", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))
        Text("Region", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        Text("India (Verified)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Email: Verified", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
            IconButton(onClick = {}) { Icon(Icons.Default.Send, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Auth Status: Active", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
            Icon(Icons.Default.Check, null, tint = Color(0xFF2E7D32), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
fun MarketScreen(isUsd: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var showPopup by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text("Live Market (NFT)", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        LazyColumn {
            items(WalletRepo.marketNames) { name ->
                FluctuatingRow(name, isUsd) { showPopup = true }
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
    if (showPopup) {
        AlertDialog(onDismissRequest = { showPopup = false }, title = { Text("Uniswap External") }, text = { Text("Open Uniswap trade portal?") },
            confirmButton = { Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://app.uniswap.org"))); showPopup = false }) { Text("PROCEED") } },
            dismissButton = { TextButton(onClick = { showPopup = false }) { Text("CANCEL") } }
        )
    }
}

@Composable
fun FluctuatingRow(name: String, isUsd: Boolean, onClick: () -> Unit) {
    var priceInInr by remember { mutableStateOf(Random.nextDouble(500.0, 5000.0)) }
    LaunchedEffect(Unit) { while (true) { delay(500); priceInInr += Random.nextDouble(-8.0, 8.0) } }
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontWeight = FontWeight.Bold)
                Icon(Icons.Default.Refresh, null, tint = Color.Gray, modifier = Modifier.size(14.dp).padding(start = 4.dp))
            }
            Text("NFT Asset", fontSize = 10.sp, color = Color.Gray)
        }
        Text(formatCurrency(priceInInr, isUsd), fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
    }
}