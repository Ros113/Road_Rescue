package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import com.bumptech.glide.Glide
import com.example.roadrescue.model.User
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class ProfileSettingsActivity : AppCompatActivity() {

    private lateinit var ivProfilePic: ImageView
    private lateinit var tvUserName: TextView
    private lateinit var tvUserEmail: TextView
    private lateinit var btnSignOut: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile_settings)

        initializeViews()
        loadUserData()
        setupClickListeners()
    }

    private fun initializeViews() {
        ivProfilePic = findViewById(R.id.ivProfilePic)
        tvUserName = findViewById(R.id.tvUserName)
        tvUserEmail = findViewById(R.id.tvUserEmail)
        btnSignOut = findViewById(R.id.btnSignOut)
    }

    private fun loadUserData() {
        val currentUserId = FirebaseUtils.currentUserId
        if (currentUserId != null) {
            DatabaseHelper.getUser(currentUserId) { user ->
                user?.let {
                    updateUI(it)
                }
            }
        }
    }

    private fun updateUI(user: User) {
        tvUserName.text = user.fullName.ifEmpty { "User" }
        tvUserEmail.text = user.email

        // Load profile image
        if (user.profileImage.isNotEmpty()) {
            Glide.with(this)
                .load(user.profileImage)
                .placeholder(R.drawable.ic_profile)
                .into(ivProfilePic)
        }
    }

    private fun setupClickListeners() {
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        btnSignOut.setOnClickListener {
            signOut()
        }

        // Setup all section click listeners
        setupSectionClicks()
    }

    private fun setupSectionClicks() {
        findViewById<android.widget.LinearLayout>(R.id.editProfileSection).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        findViewById<android.widget.LinearLayout>(R.id.myVehiclesSection).setOnClickListener {
            startActivity(Intent(this, MyVehicleActivity::class.java))
        }

        findViewById<android.widget.LinearLayout>(R.id.paymentMethodsSection).setOnClickListener {
            startActivity(Intent(this, WalletActivity::class.java))
        }

        findViewById<android.widget.LinearLayout>(R.id.helpFaqSection).setOnClickListener {
            startActivity(Intent(this, HelpFaqActivity::class.java))
        }

        findViewById<android.widget.LinearLayout>(R.id.contactSupportSection).setOnClickListener {
            startActivity(Intent(this, ContactSupportActivity::class.java))
        }

        findViewById<android.widget.LinearLayout>(R.id.termsPrivacySection).setOnClickListener {
            startActivity(Intent(this, TermsPrivacyActivity::class.java))
        }

        findViewById<android.widget.LinearLayout>(R.id.aboutSection).setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        // Setup switches
        setupSwitches()
    }

    private fun setupSwitches() {
        val notificationSwitch = findViewById<SwitchCompat>(R.id.notificationsSwitch)
        val locationSwitch = findViewById<SwitchCompat>(R.id.locationSwitch)
        val darkModeSwitch = findViewById<SwitchCompat>(R.id.darkModeSwitch)

        notificationSwitch.setOnCheckedChangeListener { _, isChecked ->
            Snackbar.make(notificationSwitch, if (isChecked) "Notifications On" else "Notifications Off", Snackbar.LENGTH_SHORT).show()
        }

        locationSwitch.setOnCheckedChangeListener { _, isChecked ->
            Snackbar.make(locationSwitch, if (isChecked) "Location On" else "Location Off", Snackbar.LENGTH_SHORT).show()
        }

        darkModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            Snackbar.make(darkModeSwitch, if (isChecked) "Dark Mode On" else "Dark Mode Off", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun signOut() {
        FirebaseAuth.getInstance().signOut()
        Snackbar.make(btnSignOut, "Signed out successfully", Snackbar.LENGTH_SHORT).show()

        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        loadUserData()
    }
}