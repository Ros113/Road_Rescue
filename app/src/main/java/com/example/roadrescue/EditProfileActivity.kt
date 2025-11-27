package com.example.roadrescue

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.roadrescue.model.User
import com.example.roadrescue.utils.CloudinaryHelper
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.textfield.TextInputEditText

class EditProfileActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnSave: ImageButton
    private lateinit var ivProfilePic: ImageView
    private lateinit var editName: TextInputEditText
    private lateinit var editEmail: TextInputEditText
    private lateinit var editPhone: TextInputEditText
    private lateinit var editAddress: TextInputEditText
    private lateinit var btnSaveProfile: Button

    private var selectedImageUri: Uri? = null
    private var currentUser: User? = null

    companion object {
        private const val PICK_IMAGE_REQUEST = 1001
        private const val STORAGE_PERMISSION_REQUEST = 1002
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        initViews()
        loadUserData()
        setListeners()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        btnSave = findViewById(R.id.btnSave)
        ivProfilePic = findViewById(R.id.ivProfilePic)
        editName = findViewById(R.id.editName)
        editEmail = findViewById(R.id.editEmail)
        editPhone = findViewById(R.id.editPhone)
        editAddress = findViewById(R.id.editAddress)
        btnSaveProfile = findViewById(R.id.btnSaveProfile)
    }

    private fun loadUserData() {
        val userId = FirebaseUtils.currentUserId ?: return

        DatabaseHelper.getUser(userId) { user ->
            user?.let {
                currentUser = it
                editName.setText(it.fullName)
                editEmail.setText(it.email)
                editPhone.setText(it.phone)
                editAddress.setText(it.address)

                if (it.profileImage.isNotEmpty()) {
                    Glide.with(this)
                        .load(it.profileImage)
                        .placeholder(R.drawable.ic_profile)
                        .into(ivProfilePic)
                }
            }
        }
    }

    private fun setListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveProfileChanges()
        }

        btnSaveProfile.setOnClickListener {
            saveProfileChanges()
        }

        ivProfilePic.setOnClickListener {
            checkPermissionAndPickImage()
        }
    }

    private fun checkPermissionAndPickImage() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                STORAGE_PERMISSION_REQUEST
            )
        } else {
            pickImage()
        }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        startActivityForResult(intent, PICK_IMAGE_REQUEST)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == STORAGE_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                pickImage()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            selectedImageUri = data?.data
            ivProfilePic.setImageURI(selectedImageUri)
        }
    }

    private fun saveProfileChanges() {
        val name = editName.text.toString().trim()
        val email = editEmail.text.toString().trim()
        val phone = editPhone.text.toString().trim()
        val address = editAddress.text.toString().trim()

        if (name.isEmpty()) {
            editName.error = "Name is required"
            return
        }

        if (phone.isEmpty()) {
            editPhone.error = "Phone is required"
            return
        }

        showLoading(true)

        if (selectedImageUri != null) {
            uploadImageAndSaveProfile(name, email, phone, address)
        } else {
            saveProfile(name, email, phone, address, currentUser?.profileImage ?: "")
        }
    }

    private fun uploadImageAndSaveProfile(name: String, email: String, phone: String, address: String) {
        val userId = FirebaseUtils.currentUserId ?: return

        selectedImageUri?.let { uri ->
            // Using Cloudinary instead of Firebase Storage
            CloudinaryHelper.uploadProfileImage(
                context = this,
                imageUri = uri,
                userId = userId,
                onSuccess = { imageUrl ->
                    saveProfile(name, email, phone, address, imageUrl)
                },
                onError = { error ->
                    showLoading(false)
                    Toast.makeText(this, "Failed to upload image: $error", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun saveProfile(name: String, email: String, phone: String, address: String, imageUrl: String) {
        val userId = FirebaseUtils.currentUserId ?: return

        val updates = mapOf(
            "fullName" to name,
            "email" to email,
            "phone" to phone,
            "address" to address,
            "profileImage" to imageUrl,
            "updatedAt" to System.currentTimeMillis()
        )

        DatabaseHelper.updateUser(userId, updates) { success, error ->
            showLoading(false)
            if (success) {
                Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Failed to update profile: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showLoading(show: Boolean) {
        btnSaveProfile.isEnabled = !show
        btnSave.isEnabled = !show
        btnSaveProfile.text = if (show) "Saving..." else "Save Profile"
    }
}
