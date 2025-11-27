package com.example.roadrescue.model

data class Notification(
    val notificationId: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "", // booking, payment, system
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)