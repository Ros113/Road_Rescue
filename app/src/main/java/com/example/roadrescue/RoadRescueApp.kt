package com.example.roadrescue

import android.app.Application
import com.example.roadrescue.utils.CloudinaryHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.firebase.messaging.FirebaseMessaging
import com.razorpay.Checkout

class RoadRescueApp : Application() {

    override fun onCreate() {
        super.onCreate()
        
        try {
            // Initialize Razorpay
            Checkout.preload(applicationContext)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        try {
            // Initialize Cloudinary
            CloudinaryHelper.init(applicationContext)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        try {
            // Subscribe to FCM topic
            FirebaseMessaging.getInstance().subscribeToTopic("road_rescue")
            refreshFcmToken()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun refreshFcmToken() {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) return@addOnCompleteListener
                val token = task.result ?: return@addOnCompleteListener
                FirebaseUtils.currentUserId?.let { userId ->
                    FirebaseUtils.usersRef.child(userId)
                        .child("fcmToken")
                        .setValue(token)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

