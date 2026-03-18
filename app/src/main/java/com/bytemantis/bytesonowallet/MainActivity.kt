package com.bytemantis.bytesonowallet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF8F9FA)) {
                    BytesonowalletNavigation()
                }
            }
        }
    }
}

@Composable
fun BytesonowalletNavigation() {
    var currentScreen by remember { mutableStateOf("login") }
    var selectedToken by remember { mutableStateOf<Token?>(null) }

    when (currentScreen) {
        "login" -> LoginScreen { currentScreen = "dashboard" }
        "dashboard" -> DashboardScreen(
            onTokenClick = { token ->
                selectedToken = token
                currentScreen = "details"
            },
            onMarketClick = { currentScreen = "market" },
            onExit = { currentScreen = "login" }
        )
        "details" -> TokenDetailScreen(selectedToken) { currentScreen = "dashboard" }
        "market" -> MarketScreen { currentScreen = "dashboard" }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    var password by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Bytesonowallet", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color(0xFF6200EE))
        Spacer(Modifier.height(40.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Enter Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = onLoginSuccess,
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 16.dp),
            enabled = password.isNotEmpty()
        ) {
            Text("UNLOCK")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onTokenClick: (Token) -> Unit, onMarketClick: () -> Unit, onExit: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bytesonowallet", fontWeight = FontWeight.Bold) },
                actions = { IconButton(onClick = onExit) { Icon(Icons.Default.ExitToApp, "Exit") } }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20))
            ) {
                Column(Modifier.padding(24.dp)) {
                    Text("Total Portfolio Value", color = Color.White.copy(alpha = 0.8f))
                    Text("₹6,40,000", fontSize = 38.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }

            Text("My Assets", Modifier.padding(16.dp), fontWeight = FontWeight.Bold)

            LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                items(WalletRepo.myAssets) { token ->
                    Card(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { onTokenClick(token) }
                    ) {
                        Row(Modifier.padding(20.dp).fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column {
                                Text(token.name, fontWeight = FontWeight.Bold)
                                Text("${token.quantity} ${token.symbol}", color = Color.Gray)
                            }
                            Text("₹${String.format("%,.0f", token.currentTotalValue)}", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(16.dp)) {
                Button(onClick = onMarketClick, Modifier.weight(1f)) { Text("Buy / Sell") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)) {
                    Text("Stake")
                }
            }
        }
    }
}

@Composable
fun TokenDetailScreen(token: Token?, onBack: () -> Unit) {
    if (token == null) return
    Column(Modifier.fillMaxSize().background(Color.White)) {
        IconButton(onClick = onBack, Modifier.padding(16.dp)) { Icon(Icons.Default.ArrowBack, "Back") }
        Column(Modifier.padding(24.dp)) {
            Text(token.name, fontSize = 32.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(40.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F3F4))) {
                Column(Modifier.padding(16.dp)) {
                    Text("HISTORY (4 YEARS AGO)", fontWeight = FontWeight.Bold, color = Color(0xFF1A73E8))
                    Text("Price at Buy: ₹${token.price4YearsAgo}")
                    Text("Invested: ₹${String.format("%,.0f", token.initialTotalCost)}", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("CURRENT VALUE: ₹${String.format("%,.0f", token.currentTotalValue)}", fontSize = 24.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun MarketScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFFF1F3F4))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Marketplace", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            items(WalletRepo.marketTokens) { token ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(token.name, fontWeight = FontWeight.Bold)
                        Text("₹${String.format("%,.2f", token.currentPrice)}")
                    }
                }
            }
        }
    }
}