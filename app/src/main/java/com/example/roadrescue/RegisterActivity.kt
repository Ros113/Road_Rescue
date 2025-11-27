package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.util.Patterns
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.roadrescue.model.User
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class RegisterActivity : AppCompatActivity() {

    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPhone: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText

    private lateinit var tilFullName: TextInputLayout
    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilPhone: TextInputLayout
    private lateinit var tilPassword: TextInputLayout
    private lateinit var tilConfirmPassword: TextInputLayout

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseUtils.auth

        initializeViews()
        setupClickListeners()
    }

    private fun initializeViews() {
        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPhone = findViewById(R.id.etPhone)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)

        tilFullName = findViewById(R.id.tilFullName)
        tilEmail = findViewById(R.id.tilEmail)
        tilPhone = findViewById(R.id.tilPhone)
        tilPassword = findViewById(R.id.tilPassword)
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword)

        val btnCreateAccount = findViewById<MaterialButton>(R.id.btnCreateAccount)
        val tvAlreadyAccount = findViewById<TextView>(R.id.tvAlreadyAccount)

        btnCreateAccount.setOnClickListener {
            if (validateRegistrationForm()) {
                registerUser()
            }
        }

        tvAlreadyAccount.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun setupClickListeners() {
        setupClearErrorOnFocus(etFullName, tilFullName)
        setupClearErrorOnFocus(etEmail, tilEmail)
        setupClearErrorOnFocus(etPhone, tilPhone)
        setupClearErrorOnFocus(etPassword, tilPassword)
        setupClearErrorOnFocus(etConfirmPassword, tilConfirmPassword)
    }

    private fun setupClearErrorOnFocus(editText: TextInputEditText, textInputLayout: TextInputLayout) {
        editText.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                textInputLayout.error = null
                textInputLayout.isErrorEnabled = false
            }
        }
    }

    private fun validateRegistrationForm(): Boolean {
        var isValid = true

        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val confirmPassword = etConfirmPassword.text.toString().trim()

        // Validate Full Name
        if (TextUtils.isEmpty(fullName)) {
            tilFullName.error = "Full name is required"
            isValid = false
        } else if (fullName.length < 2) {
            tilFullName.error = "Full name must be at least 2 characters"
            isValid = false
        } else {
            tilFullName.error = null
            tilFullName.isErrorEnabled = false
        }

        // Validate Email
        if (TextUtils.isEmpty(email)) {
            tilEmail.error = "Email is required"
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.error = "Please enter a valid email address"
            isValid = false
        } else {
            tilEmail.error = null
            tilEmail.isErrorEnabled = false
        }

        // Validate Phone
        if (TextUtils.isEmpty(phone)) {
            tilPhone.error = "Phone number is required"
            isValid = false
        } else if (!isValidIndianPhone(phone)) {
            tilPhone.error = "Please enter a valid 10-digit phone number"
            isValid = false
        } else {
            tilPhone.error = null
            tilPhone.isErrorEnabled = false
        }

        // Validate Password
        if (TextUtils.isEmpty(password)) {
            tilPassword.error = "Password is required"
            isValid = false
        } else if (password.length < 6) {
            tilPassword.error = "Password must be at least 6 characters"
            isValid = false
        } else if (!isValidPassword(password)) {
            tilPassword.error = "Password must contain at least one letter and one number"
            isValid = false
        } else {
            tilPassword.error = null
            tilPassword.isErrorEnabled = false
        }

        // Validate Confirm Password
        if (TextUtils.isEmpty(confirmPassword)) {
            tilConfirmPassword.error = "Please confirm your password"
            isValid = false
        } else if (password != confirmPassword) {
            tilConfirmPassword.error = "Passwords do not match"
            isValid = false
        } else {
            tilConfirmPassword.error = null
            tilConfirmPassword.isErrorEnabled = false
        }

        return isValid
    }

    private fun isValidIndianPhone(phone: String): Boolean {
        val phonePattern = "^[6-9]\\d{9}$"
        return phone.matches(phonePattern.toRegex())
    }

    private fun isValidPassword(password: String): Boolean {
        val letterPattern = ".*[A-Za-z].*"
        val digitPattern = ".*\\d.*"
        return password.matches(letterPattern.toRegex()) && password.matches(digitPattern.toRegex())
    }

    private fun registerUser() {
        val fullName = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val password = etPassword.text.toString().trim()

        showLoading(true)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        // Update user profile
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(fullName)
                            .build()

                        user.updateProfile(profileUpdates)
                            .addOnCompleteListener { profileTask ->
                                if (profileTask.isSuccessful) {
                                    // Save user to database
                                    saveUserToDatabase(user.uid, fullName, email, phone)
                                } else {
                                    showLoading(false)
                                    Toast.makeText(this, "Failed to update profile", Toast.LENGTH_SHORT).show()
                                }
                            }
                    }
                } else {
                    showLoading(false)
                    val errorMessage = task.exception?.message ?: "Registration failed"
                    Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun saveUserToDatabase(userId: String, fullName: String, email: String, phone: String) {
        val user = User(
            userId = userId,
            fullName = fullName,
            email = email,
            phone = phone,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        FirebaseUtils.usersRef.child(userId).setValue(user)
            .addOnCompleteListener { task ->
                showLoading(false)
                if (task.isSuccessful) {
                    Toast.makeText(this, "Registration successful!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this, "Failed to save user data", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun showLoading(show: Boolean) {
        val btnCreateAccount = findViewById<MaterialButton>(R.id.btnCreateAccount)
        btnCreateAccount.isEnabled = !show
        btnCreateAccount.text = if (show) "Creating Account..." else "Create Account"
    }
}