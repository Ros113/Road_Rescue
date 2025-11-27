package com.example.roadrescue.model

data class User(
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val profileImage: String = "",
    val fcmToken: String = "",
    val userType: String = "customer", // customer, provider, admin
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)