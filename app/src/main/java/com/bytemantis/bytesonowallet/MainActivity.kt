package com.bytemantis.bytesonowallet

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkMode by remember { mutableStateOf(false) }
            var portfolioMultiplier by remember { mutableStateOf(1.0) }
            var isUsdSelected by remember { mutableStateOf(false) }

            MaterialTheme(colorScheme = if (isDarkMode) darkColorScheme() else lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    BytesonowalletNavigation(
                        isDarkMode,
                        portfolioMultiplier,
                        isUsdSelected,
                        { isDarkMode = it },
                        { portfolioMultiplier = it },
                        { isUsdSelected = it }
                    )
                }
            }
        }
    }
}

// Utility for currency formatting
fun formatCurrency(amount: Double, isUsd: Boolean): String {
    val rate = 83.5 // INR to USD conversion rate
    return if (isUsd) {
        "$ ${String.format("%,.2f", amount / rate)}"
    } else {
        "₹ ${String.format("%,.0f", amount)}"
    }
}

@Composable
fun BytesonowalletNavigation(
    isDarkMode: Boolean,
    multiplier: Double,
    isUsd: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    onMultiplierChange: (Double) -> Unit,
    onCurrencyToggle: (Boolean) -> Unit
) {
    var currentScreen by remember { mutableStateOf("login") }
    var selectedToken by remember { mutableStateOf<Token?>(null) }

    // Support for physical phone back button
    BackHandler(enabled = currentScreen != "login") {
        currentScreen = if (currentScreen == "details" || currentScreen == "market" || currentScreen == "settings" || currentScreen == "profile") "dashboard" else "login"
    }

    when (currentScreen) {
        "login" -> LoginScreen { currentScreen = "dashboard" }
        "dashboard" -> DashboardScreen(
            multiplier = multiplier,
            isUsd = isUsd,
            onTokenClick = { token -> selectedToken = token; currentScreen = "details" },
            onMarketClick = { currentScreen = "market" },
            onSettingsClick = { currentScreen = "settings" },
            onExit = { currentScreen = "login" }
        )
        "details" -> TokenDetailScreen(selectedToken, multiplier, isUsd) { currentScreen = "dashboard" }
        "market" -> MarketScreen(isUsd) { currentScreen = "dashboard" }
        "settings" -> SettingsScreen(isDarkMode, isUsd, onThemeToggle, onCurrencyToggle, onMultiplierChange, { currentScreen = "profile" }, { currentScreen = "dashboard" })
        "profile" -> ProfileScreen { currentScreen = "settings" }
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
            label = { Text("Enter Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        if (showError) Text("Incorrect Password", color = MaterialTheme.colorScheme.error)
        Button(onClick = { if (password == "bytemantis") onLoginSuccess() else showError = true },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) { Text("UNLOCK") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(multiplier: Double, isUsd: Boolean, onTokenClick: (Token) -> Unit, onMarketClick: () -> Unit, onSettingsClick: () -> Unit, onExit: () -> Unit) {
    var isBalanceVisible by remember { mutableStateOf(false) }
    var tickingTotal by remember { mutableStateOf(640000.0 * multiplier) }

    LaunchedEffect(multiplier) {
        while (true) {
            delay(500)
            tickingTotal = (640000.0 * multiplier) + Random.nextInt(-400, 400)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Bytesonowallet") }, actions = {
                IconButton(onClick = onSettingsClick) { Icon(Icons.Default.Settings, null) }
                IconButton(onClick = onExit) { Icon(Icons.Default.ExitToApp, null) }
            })
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Card(Modifier.fillMaxWidth().padding(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(24.dp)) {
                    Text("Total Assets (${if(isUsd) "USD" else "INR"})", color = MaterialTheme.colorScheme.onPrimaryContainer.copy(0.7f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val display = if (isBalanceVisible) formatCurrency(tickingTotal, isUsd) else if (isUsd) "$ ******" else "₹ ******"
                        Text(display, fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
                        IconButton(onClick = { isBalanceVisible = !isBalanceVisible }) {
                            Icon(if (isBalanceVisible) Icons.Default.PlayArrow else Icons.Default.MoreVert, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                items(WalletRepo.myAssets) { token ->
                    AssetRow(token, multiplier, isUsd) { onTokenClick(token) }
                }
            }
            Button(onClick = onMarketClick, Modifier.fillMaxWidth().padding(16.dp)) { Text("Global Marketplace (NFT)") }
        }
    }
}

@Composable
fun AssetRow(token: Token, multiplier: Double, isUsd: Boolean, onClick: () -> Unit) {
    var livePrice by remember { mutableStateOf(token.currentPrice * multiplier) }
    LaunchedEffect(multiplier) {
        while (true) {
            delay(600)
            livePrice = (token.currentPrice * multiplier) + Random.nextDouble(-10.0, 10.0)
        }
    }
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onClick() }) {
        Row(Modifier.padding(16.dp).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column {
                Text(token.name, fontWeight = FontWeight.Bold)
                Text("${token.quantity} ${token.symbol}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatCurrency(livePrice * token.quantity, isUsd), color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TokenDetailScreen(token: Token?, multiplier: Double, isUsd: Boolean, onBack: () -> Unit) {
    if (token == null) return
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text(token.name, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(16.dp))

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(16.dp)) {
                Text("WALLET BALANCE", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Available: ${token.quantity} ${token.symbol}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Divider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.2f))
                Text("Initial Cost: ${formatCurrency(token.initialTotalCost, isUsd)}", color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text("Timestamp: ${token.buyTimestamp}", color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("CURRENT WORTH", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatCurrency(token.currentTotalValue * multiplier, isUsd), fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFF2E7D32))
    }
}

@Composable
fun MarketScreen(isUsd: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var showPopup by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text("Global Marketplace (NFT)", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        LazyColumn {
            items(WalletRepo.marketNames) { name ->
                FluctuatingRow(name, isUsd) { showPopup = true }
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
    if (showPopup) {
        AlertDialog(onDismissRequest = { showPopup = false }, title = { Text("Connect Uniswap") }, text = { Text("Trade this NFT on Uniswap?") },
            confirmButton = { Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://app.uniswap.org"))); showPopup = false }) { Text("YES") } },
            dismissButton = { TextButton(onClick = { showPopup = false }) { Text("NO") } }
        )
    }
}

@Composable
fun FluctuatingRow(name: String, isUsd: Boolean, onClick: () -> Unit) {
    var priceInInr by remember { mutableStateOf(Random.nextDouble(500.0, 5000.0)) }
    LaunchedEffect(Unit) { while (true) { delay(500); priceInInr += Random.nextDouble(-8.0, 8.0) } }
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column { Text("$name (NFT)", fontWeight = FontWeight.Bold); Icon(Icons.Default.Refresh, null, tint = Color.Gray, modifier = Modifier.size(14.dp)) }
        Text(formatCurrency(priceInInr, isUsd), fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
    }
}

@Composable
fun SettingsScreen(isDark: Boolean, isUsd: Boolean, onDark: (Boolean) -> Unit, onUsd: (Boolean) -> Unit, onMult: (Double) -> Unit, onProfile: () -> Unit, onBack: () -> Unit) {
    var showSecretDialog by remember { mutableStateOf(false) }
    var tempMult by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        ListItem(headlineContent = { Text("Profile") }, modifier = Modifier.clickable { onProfile() }, leadingContent = { Icon(Icons.Default.Person, null) })
        ListItem(headlineContent = { Text("Dark Mode") }, trailingContent = { Switch(checked = isDark, onCheckedChange = onDark) })
        ListItem(headlineContent = { Text("Currency (USD $)") }, trailingContent = { Switch(checked = isUsd, onCheckedChange = onUsd) })
        ListItem(headlineContent = { Text("KYC Update") }, modifier = Modifier.clickable { })

        Spacer(Modifier.weight(1f))
        Text("Version 1.0.4-build", modifier = Modifier.align(Alignment.CenterHorizontally).clickable { showSecretDialog = true }, fontSize = 10.sp, color = Color.Gray)
    }

    if (showSecretDialog) {
        AlertDialog(onDismissRequest = { showSecretDialog = false }, title = { Text("Admin Overrides") },
            text = { Column { Text("Enter Multiplier:"); OutlinedTextField(value = tempMult, onValueChange = { tempMult = it }) } },
            confirmButton = { Button(onClick = { tempMult.toDoubleOrNull()?.let { onMult(it) }; showSecretDialog = false }) { Text("APPLY") } }
        )
    }
}

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
        Text("My Profile", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text("Name", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        Text("Manoj Sethumadhavan Nair", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))
        Text("Country", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        Text("India", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Email: Verified", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
            IconButton(onClick = {}) { Icon(Icons.Default.Send, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Status: Verified", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
            Icon(Icons.Default.Check, null, tint = Color(0xFF2E7D32), modifier = Modifier.padding(start = 8.dp))
        }
    }
}