package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.util.Log
import android.util.Patterns
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var etEmail: TextInputEditText
    private lateinit var tilEmail: TextInputLayout
    private lateinit var btnSendOTP: Button
    
    private val TAG = "ForgotPassword"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        try {
            initializeViews()
            setupClickListeners()
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing: ${e.message}", e)
            Toast.makeText(this, "Error loading screen", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initializeViews() {
        etEmail = findViewById(R.id.etEmail)
        tilEmail = findViewById(R.id.tilEmail)
        btnSendOTP = findViewById(R.id.btnSendOTP)
    }

    private fun setupClickListeners() {
        findViewById<TextView>(R.id.tvBackToLogin).setOnClickListener {
            onBackPressed()
        }

        btnSendOTP.setOnClickListener {
            if (validateEmail()) {
                sendPasswordResetEmail()
            }
        }

        etEmail.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                tilEmail.error = null
                tilEmail.isErrorEnabled = false
            }
        }
    }

    private fun validateEmail(): Boolean {
        val email = etEmail.text.toString().trim()

        return when {
            TextUtils.isEmpty(email) -> {
                tilEmail.error = "Email is required"
                false
            }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                tilEmail.error = "Please enter a valid email address"
                false
            }
            else -> {
                tilEmail.error = null
                tilEmail.isErrorEnabled = false
                true
            }
        }
    }

    private fun sendPasswordResetEmail() {
        val email = etEmail.text.toString().trim()
        showLoading(true)

        // Firebase automatically sends password reset email
        FirebaseUtils.auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                showLoading(false)
                if (task.isSuccessful) {
                    Log.d(TAG, "Password reset email sent successfully to: $email")
                    
                    // Show success message
                    Toast.makeText(
                        this,
                        "✅ Password reset link sent to your email!\n\nCheck your inbox and spam folder.",
                        Toast.LENGTH_LONG
                    ).show()
                    
                    // Optional: Navigate to OTP verification if you want to add that flow
                    // navigateToOtpVerification(email)
                    
                    finish()
                } else {
                    val errorMessage = when (task.exception?.message) {
                        "There is no user record corresponding to this identifier. The user may have been deleted." -> 
                            "No account found with this email address"
                        "The email address is badly formatted." -> 
                            "Invalid email format"
                        else -> 
                            task.exception?.message ?: "Failed to send reset email"
                    }
                    Log.e(TAG, "Failed to send reset email: $errorMessage")
                    Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
                }
            }
    }
    
    // Optional: If you want to add OTP verification flow
    private fun navigateToOtpVerification(email: String) {
        val intent = Intent(this, OtpVerificationActivity::class.java)
        intent.putExtra("EMAIL", email)
        intent.putExtra("TYPE", "PASSWORD_RESET")
        startActivity(intent)
    }

    private fun showLoading(show: Boolean) {
        btnSendOTP.isEnabled = !show
        btnSendOTP.text = if (show) "Sending..." else "Send Reset Link"
    }
}
