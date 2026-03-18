package com.bytemantis.bytesonowallet

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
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
            MaterialTheme(colorScheme = if (isDarkMode) darkColorScheme() else lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BytesonowalletNavigation(isDarkMode) { isDarkMode = it }
                }
            }
        }
    }
}

@Composable
fun BytesonowalletNavigation(isDarkMode: Boolean, onThemeToggle: (Boolean) -> Unit) {
    var currentScreen by remember { mutableStateOf("login") }
    var selectedToken by remember { mutableStateOf<Token?>(null) }

    when (currentScreen) {
        "login" -> LoginScreen { currentScreen = "dashboard" }
        "dashboard" -> DashboardScreen(
            onTokenClick = { token -> selectedToken = token; currentScreen = "details" },
            onMarketClick = { currentScreen = "market" },
            onSettingsClick = { currentScreen = "settings" },
            onExit = { currentScreen = "login" }
        )
        "details" -> TokenDetailScreen(selectedToken) { currentScreen = "dashboard" }
        "market" -> MarketScreen { currentScreen = "dashboard" }
        "settings" -> SettingsScreen(isDarkMode, onThemeToggle) { currentScreen = "dashboard" }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(24.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text("Bytesonowallet", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color(0xFF6200EE))
        Spacer(Modifier.height(40.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it; showError = false },
            label = { Text("Enter Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        if (showError) Text("Incorrect Password", color = Color.Red, fontSize = 12.sp)
        Button(onClick = { if (password == "bytemantis") onLoginSuccess() else showError = true },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) { Text("UNLOCK") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onTokenClick: (Token) -> Unit, onMarketClick: () -> Unit, onSettingsClick: () -> Unit, onExit: () -> Unit) {
    var showBuySellOptions by remember { mutableStateOf(false) }
    var showUniswapMessage by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Bytesonowallet") }, actions = {
                IconButton(onClick = onSettingsClick) { Icon(Icons.Default.Settings, "Settings") }
                IconButton(onClick = onExit) { Icon(Icons.Default.ExitToApp, "Exit") }
            })
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Card(Modifier.fillMaxWidth().padding(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20))) {
                Column(Modifier.padding(24.dp)) {
                    Text("Total Assets", color = Color.White.copy(0.8f))
                    Text("₹6,40,000", fontSize = 38.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                items(WalletRepo.myAssets) { token ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { onTokenClick(token) }) {
                        Row(Modifier.padding(20.dp).fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(token.name, fontWeight = FontWeight.Bold)
                            Text("₹${String.format("%,.0f", token.currentTotalValue)}", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(16.dp)) {
                Button(onClick = { showBuySellOptions = true }, Modifier.weight(1f)) { Text("Buy / Sell Assets") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onMarketClick, Modifier.weight(1f)) { Text("Global Market") }
            }
        }
    }

    if (showBuySellOptions) {
        AlertDialog(onDismissRequest = { showBuySellOptions = false },
            title = { Text("Select Action") },
            text = { Text("What would you like to do with your current assets?") },
            confirmButton = { Button(onClick = { showUniswapMessage = true; showBuySellOptions = false }) { Text("SELL") } },
            dismissButton = { Button(onClick = { showUniswapMessage = true; showBuySellOptions = false }) { Text("BUY MORE") } }
        )
    }

    if (showUniswapMessage) {
        AlertDialog(onDismissRequest = { showUniswapMessage = false },
            title = { Text("Connection Required") },
            text = { Text("Please connect to Uniswap to proceed with this trade.") },
            confirmButton = { TextButton(onClick = { showUniswapMessage = false }) { Text("OK") } }
        )
    }
}

@Composable
fun MarketScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var showUniswapPopup by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
        Text("Global Marketplace", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))

        LazyColumn {
            items(WalletRepo.marketNames) { name ->
                FluctuatingTokenRow(name) { showUniswapPopup = true }
                Divider()
            }
        }
    }

    if (showUniswapPopup) {
        AlertDialog(onDismissRequest = { showUniswapPopup = false },
            title = { Text("Connect to Uniswap") },
            text = { Text("Do you want to connect to Uniswap to trade this token?") },
            confirmButton = {
                Button(onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://app.uniswap.org"))
                    context.startActivity(intent)
                    showUniswapPopup = false
                }) { Text("YES") }
            },
            dismissButton = { TextButton(onClick = { showUniswapPopup = false }) { Text("NO") } }
        )
    }
}

@Composable
fun FluctuatingTokenRow(name: String, onClick: () -> Unit) {
    // This is the core engine for price fluctuation
    var basePrice by remember { mutableStateOf(Random.nextDouble(500.0, 5910.0)) }
    var currentDisplayPrice by remember { mutableStateOf(basePrice) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(500) // Half a second update
            val fluctuation = Random.nextDouble(-2.0, 2.0) // Small change
            currentDisplayPrice = basePrice + fluctuation
            // Occasionally shift the base slightly to simulate a trend
            if (Random.nextInt(10) > 8) basePrice = currentDisplayPrice
        }
    }

    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(16.dp), Arrangement.SpaceBetween) {
        Text(name, fontWeight = FontWeight.SemiBold)
        Text(
            text = "₹${String.format("%.2f", currentDisplayPrice)}",
            color = if (currentDisplayPrice >= basePrice) Color(0xFF2E7D32) else Color.Red,
            fontWeight = FontWeight.Bold
        )
    }
}

// (TokenDetailScreen and SettingsScreen remain the same as previous step)
@Composable
fun TokenDetailScreen(token: Token?, onBack: () -> Unit) {
    if (token == null) return
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
        Text(token.name, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F0FE))) {
            Column(Modifier.padding(16.dp)) {
                Text("HISTORICAL PURCHASE", fontWeight = FontWeight.Bold, color = Color.Blue)
                Text("Timestamp: ${token.buyTimestamp}")
                Text("Price then: ₹${token.price4YearsAgo}")
                Text("Initial Cost: ₹${String.format("%,.0f", token.initialTotalCost)}", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("CURRENT VALUE: ₹${String.format("%,.0f", token.currentTotalValue)}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFF2E7D32))
    }
}

@Composable
fun SettingsScreen(isDarkMode: Boolean, onThemeToggle: (Boolean) -> Unit, onBack: () -> Unit) {
    var showKYCLoading by remember { mutableStateOf(false) }
    var showConnectPopup by remember { mutableStateOf(false) }
    LaunchedEffect(showKYCLoading) { if (showKYCLoading) { delay(3000); showKYCLoading = false } }

    if (showKYCLoading) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(); Text("Updating KYC...", Modifier.padding(top = 16.dp)); Text("Try after sometime.", color = Color.Gray)
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            ListItem(headlineContent = { Text("Dark Mode") }, trailingContent = { Switch(checked = isDarkMode, onCheckedChange = onThemeToggle) })
            ListItem(headlineContent = { Text("KYC Update") }, modifier = Modifier.clickable { showKYCLoading = true })
            ListItem(headlineContent = { Text("Connect Wallet") }, modifier = Modifier.clickable { showConnectPopup = true })
        }
    }
    if (showConnectPopup) {
        AlertDialog(onDismissRequest = { showConnectPopup = false },
            title = { Text("VPN Required") },
            text = { Text("Please connect to the Proton VPN first.") },
            confirmButton = { Button(onClick = { showConnectPopup = false }) { Text("OK") } }
        )
    }
}