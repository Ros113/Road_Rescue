package com.example.roadrescue.model

data class Transaction(
    val transactionId: String = "",
    val userId: String = "",
    val type: String = "", // credit, debit
    val amount: Double = 0.0,
    val description: String = "",
    val paymentMethod: String = "",
    val status: String = "completed", // pending, completed, failed
    val createdAt: Long = System.currentTimeMillis()
)