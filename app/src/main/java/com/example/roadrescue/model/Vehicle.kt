package com.example.roadrescue.model

data class Vehicle(
    val vehicleId: String = "",
    val userId: String = "",
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val licensePlate: String = "",
    val color: String = "",
    val type: String = "Car",
    val imageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)