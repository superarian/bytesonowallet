package com.bytemantis.bytesonowallet

/**
 * Data Model for a Token.
 * DEFINED HERE ONLY. Do not define this in MainActivity.
 */
data class Token(
    val name: String,
    val symbol: String,
    val quantity: Double,
    val currentPrice: Double,
    val price4YearsAgo: Double,
    val buyDate: String = "March 10, 2022"
) {
    val currentTotalValue: Double = quantity * currentPrice
    val initialTotalCost: Double = quantity * price4YearsAgo
}

object WalletRepo {
    val myAssets = listOf(
        Token("Helipadrig", "HLP", 10.0, 25000.0, 1500.0),
        Token("Kryptopig", "KPG", 5.0, 20000.0, 2000.0),
        Token("Starproto", "STP", 100.0, 1200.0, 80.0),
        Token("Webbytes", "WBY", 20.0, 4500.0, 350.0),
        Token("Monosolar", "MSL", 400.0, 200.0, 12.5)
    )

    val marketTokens = listOf(
        "Velotrix", "Glixium", "Aetheron", "Nebulon", "Quantix",
        "Zenithor", "Cryoshell", "Luminoid", "Fluxcoin", "Vortexia",
        "Oryxian", "Syncore", "Ionix", "Pulsarite", "Titanode"
    ).map { name ->
        Token(name, name.take(3).uppercase(), 0.0, (500..5910).random().toDouble(), 0.0)
    }
}