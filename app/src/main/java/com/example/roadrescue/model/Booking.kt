package com.example.roadrescue.model

data class LocationData(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val address: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class Booking(
    val bookingId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val serviceType: String = "",
    val serviceDescription: String = "",
    val serviceProviderId: String = "",
    val serviceProviderName: String = "",
    val serviceProviderPhone: String = "",
    val vehicleMake: String = "",
    val vehicleModel: String = "",
    val vehicleType: String = "",
    val licensePlate: String = "",
    val vehicleImageUrl: String = "",
    val serviceLocation: String = "",
    val notes: String = "",
    val date: String = "",
    val time: String = "",
    val amount: Double = 0.0,
    val paymentStatus: String = "pending",
    val paymentMethod: String = "",
    val paymentId: String = "",
    val razorpayOrderId: String = "",
    val status: String = "pending", // pending, accepted, in_progress, completed, cancelled
    val etaMinutes: Int = 0,
    val distanceMeters: Double = 0.0,
    val trackingEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val userLocation: LocationData = LocationData(),
    val providerLocation: LocationData = LocationData()
)