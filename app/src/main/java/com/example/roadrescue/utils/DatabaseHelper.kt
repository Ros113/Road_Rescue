package com.example.roadrescue.utils

import android.util.Log
import com.example.roadrescue.model.Booking
import com.example.roadrescue.model.LocationData
import com.example.roadrescue.model.Notification
import com.example.roadrescue.model.Transaction as TransactionModel
import com.example.roadrescue.model.User
import com.example.roadrescue.model.Vehicle
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.Transaction as FirebaseTransaction

object DatabaseHelper {

    // User operations
    fun saveUser(user: User, onComplete: (Boolean, String?) -> Unit) {
        FirebaseUtils.usersRef.child(user.userId).setValue(user)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    fun getUser(userId: String, onComplete: (User?) -> Unit) {
        FirebaseUtils.usersRef.child(userId).addListenerForSingleValueEvent(
            object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val user = snapshot.getValue(User::class.java)
                    onComplete(user)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("DatabaseHelper", "Error getting user: ${error.message}")
                    onComplete(null)
                }
            }
        )
    }

    fun updateUser(userId: String, updates: Map<String, Any?>, onComplete: (Boolean, String?) -> Unit) {
        val safeUpdates = updates
            .filterValues { it != null }
            .mapValues { it.value as Any }

        FirebaseUtils.usersRef.child(userId).updateChildren(safeUpdates)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    // Booking operations
    fun createBooking(booking: Booking, onComplete: (Boolean, String?) -> Unit) {
        val bookingId = FirebaseUtils.bookingsRef.push().key ?: System.currentTimeMillis().toString()
        val bookingWithId = booking.copy(bookingId = bookingId)

        FirebaseUtils.bookingsRef.child(bookingId).setValue(bookingWithId)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    fun getUserBookings(userId: String, onComplete: (List<Booking>) -> Unit) {
        FirebaseUtils.bookingsRef.orderByChild("userId").equalTo(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val bookings = mutableListOf<Booking>()
                    for (child in snapshot.children) {
                        val booking = child.getValue(Booking::class.java)
                        booking?.let { bookings.add(it) }
                    }
                    // Sort by creation time (newest first)
                    bookings.sortByDescending { it.createdAt }
                    onComplete(bookings)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("DatabaseHelper", "Error getting bookings: ${error.message}")
                    onComplete(emptyList())
                }
            })
    }

    fun listenToBooking(bookingId: String, onUpdate: (Booking?) -> Unit): FirebaseListenerHandle {
        val reference = FirebaseUtils.bookingsRef.child(bookingId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onUpdate(snapshot.getValue(Booking::class.java))
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("DatabaseHelper", "Booking listener cancelled: ${error.message}")
                onUpdate(null)
            }
        }
        reference.addValueEventListener(listener)
        return FirebaseListenerHandle(reference, listener)
    }

    fun removeListener(handle: FirebaseListenerHandle) {
        handle.reference.removeEventListener(handle.listener)
    }

    fun updateBookingPayment(
        bookingId: String,
        paymentStatus: String,
        paymentId: String,
        paymentMethod: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val updates = mapOf(
            "paymentStatus" to paymentStatus,
            "paymentId" to paymentId,
            "paymentMethod" to paymentMethod,
            "status" to if (paymentStatus == "paid") "confirmed" else "pending",
            "updatedAt" to System.currentTimeMillis()
        )
        FirebaseUtils.bookingsRef.child(bookingId).updateChildren(updates)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    // Vehicle operations
    fun saveVehicle(vehicle: Vehicle, onComplete: (Boolean, String?) -> Unit) {
        val vehicleId = FirebaseUtils.vehiclesRef.push().key ?: System.currentTimeMillis().toString()
        val vehicleWithId = vehicle.copy(vehicleId = vehicleId)

        FirebaseUtils.vehiclesRef.child(vehicleId).setValue(vehicleWithId)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    fun getUserVehicles(userId: String, onComplete: (List<Vehicle>) -> Unit) {
        FirebaseUtils.vehiclesRef.orderByChild("userId").equalTo(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val vehicles = snapshot.children.mapNotNull { it.getValue(Vehicle::class.java) }
                    onComplete(vehicles)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("DatabaseHelper", "Error getting vehicles: ${error.message}")
                    onComplete(emptyList())
                }
            })
    }

    fun deleteVehicle(vehicleId: String, onComplete: (Boolean, String?) -> Unit) {
        FirebaseUtils.vehiclesRef.child(vehicleId).removeValue()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    // Transaction operations
    fun createTransaction(transaction: TransactionModel, onComplete: (Boolean, String?) -> Unit) {
        val transactionId = FirebaseUtils.transactionsRef.push().key ?: System.currentTimeMillis().toString()
        val transactionWithId = transaction.copy(transactionId = transactionId)

        FirebaseUtils.transactionsRef.child(transactionId).setValue(transactionWithId)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    // Notification operations
    fun createNotification(notification: Notification, onComplete: (Boolean, String?) -> Unit) {
        val notificationId = FirebaseUtils.notificationsRef.push().key ?: System.currentTimeMillis().toString()
        val notificationWithId = notification.copy(notificationId = notificationId)

        FirebaseUtils.notificationsRef.child(notificationId).setValue(notificationWithId)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    fun getNotifications(userId: String, onComplete: (List<Notification>) -> Unit) {
        FirebaseUtils.notificationsRef.orderByChild("userId").equalTo(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val notifications = snapshot.children.mapNotNull { it.getValue(Notification::class.java) }
                        .sortedByDescending { it.createdAt }
                    onComplete(notifications)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("DatabaseHelper", "Error getting notifications: ${error.message}")
                    onComplete(emptyList())
                }
            })
    }

    fun markNotificationRead(notificationId: String, onComplete: (Boolean, String?) -> Unit) {
        FirebaseUtils.notificationsRef.child(notificationId).child("isRead").setValue(true)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    // Update booking status
    fun updateBookingStatus(bookingId: String, status: String, onComplete: (Boolean, String?) -> Unit) {
        val updates = mapOf(
            "status" to status,
            "updatedAt" to System.currentTimeMillis()
        )

        FirebaseUtils.bookingsRef.child(bookingId).updateChildren(updates)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    fun updateLiveLocation(
        bookingId: String,
        locationData: LocationData,
        isProvider: Boolean,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val childKey = if (isProvider) "providerLocation" else "userLocation"
        FirebaseUtils.bookingsRef.child(bookingId).child(childKey).setValue(locationData)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onComplete(true, null)
                } else {
                    onComplete(false, task.exception?.message)
                }
            }
    }

    fun updateWalletBalance(userId: String, delta: Double, onComplete: (Boolean, String?) -> Unit) {
        FirebaseUtils.walletsRef.child(userId).child("balance")
            .runTransaction(object : FirebaseTransaction.Handler {
                override fun doTransaction(currentData: com.google.firebase.database.MutableData): FirebaseTransaction.Result {
                    val currentBalance = currentData.getValue(Double::class.java) ?: 0.0
                    currentData.value = currentBalance + delta
                    return FirebaseTransaction.success(currentData)
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    currentData: DataSnapshot?
                ) {
                    if (error != null) {
                        onComplete(false, error.message)
                    } else {
                        onComplete(true, null)
                    }
                }
            })
    }

    fun getWalletBalance(userId: String, onComplete: (Double) -> Unit) {
        FirebaseUtils.walletsRef.child(userId).child("balance")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    onComplete(snapshot.getValue(Double::class.java) ?: 0.0)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("DatabaseHelper", "Error getting wallet balance: ${error.message}")
                    onComplete(0.0)
                }
            })
    }
}

data class FirebaseListenerHandle(
    val reference: DatabaseReference,
    val listener: ValueEventListener
)