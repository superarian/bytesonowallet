package com.bytemantis.bytesonowallet

data class Token(
    val name: String,
    val symbol: String,
    val quantity: Double,
    val currentPrice: Double,
    val price4YearsAgo: Double,
    val buyTimestamp: String
) {
    val currentTotalValue: Double = quantity * currentPrice
    val initialTotalCost: Double = quantity * price4YearsAgo
}

object WalletRepo {
    val myAssets = listOf(
        Token("Helipadrig", "HLP", 10.0, 25000.0, 1500.0, "March 12, 2022 | 10:30 AM"),
        Token("Kryptopig", "KPG", 5.0, 20000.0, 2000.0, "April 05, 2022 | 02:15 PM"),
        Token("Starproto", "STP", 100.0, 1200.0, 80.0, "May 18, 2022 | 09:45 AM"),
        Token("Webbytes", "WBY", 20.0, 4500.0, 350.0, "June 21, 2022 | 11:20 PM"),
        Token("Monosolar", "MSL", 400.0, 200.0, 12.5, "August 09, 2022 | 04:05 PM")
    )

    val marketNames = listOf(
        "Velotrix", "Glixium", "Aetheron", "Nebulon", "Quantix",
        "Zenithor", "Cryoshell", "Luminoid", "Fluxcoin", "Vortexia",
        "Oryxian", "Syncore", "Ionix", "Pulsarite", "Titanode"
    )
}