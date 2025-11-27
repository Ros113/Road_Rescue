package com.example.roadrescue.utils

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference

object FirebaseUtils {
    // Firebase instances
    val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    val database: FirebaseDatabase get() = FirebaseDatabase.getInstance()
    val storage: FirebaseStorage get() = FirebaseStorage.getInstance()

    // Database references
    val usersRef: DatabaseReference get() = database.reference.child("users")
    val bookingsRef: DatabaseReference get() = database.reference.child("bookings")
    val vehiclesRef: DatabaseReference get() = database.reference.child("vehicles")
    val transactionsRef: DatabaseReference get() = database.reference.child("transactions")
    val notificationsRef: DatabaseReference get() = database.reference.child("notifications")
    val serviceProvidersRef: DatabaseReference get() = database.reference.child("service_providers")
    val walletsRef: DatabaseReference get() = database.reference.child("wallets")
    val supportTicketsRef: DatabaseReference get() = database.reference.child("support_tickets")
    val feedbackRef: DatabaseReference get() = database.reference.child("feedback")

    // Storage references
    val profileImagesRef: StorageReference get() = storage.reference.child("profile_images")
    val vehicleImagesRef: StorageReference get() = storage.reference.child("vehicle_images")
    val feedbackImagesRef: StorageReference get() = storage.reference.child("feedback_images")

    // Current user ID
    val currentUserId: String? get() = auth.currentUser?.uid

    // Check if user is logged in
    val isUserLoggedIn: Boolean get() = auth.currentUser != null
}