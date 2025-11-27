package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    
    private val TAG = "SplashActivity"
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        
        Log.d(TAG, "SplashActivity started")

        Handler(Looper.getMainLooper()).postDelayed({
            try {
                Log.d(TAG, "Navigating to OnboardingActivity")
                val intent = Intent(this, OnboardingActivity::class.java)
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                Log.e(TAG, "Error navigating: ${e.message}", e)
                e.printStackTrace()
            }
        }, 2000)
    }
}