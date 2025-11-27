package com.example.roadrescue

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.roadrescue.model.Booking
import com.example.roadrescue.model.LocationData
import com.example.roadrescue.model.Notification
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import java.util.*

class EmergencyServicesActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var tvLocation: TextView
    private lateinit var btnCallHelp: Button

    private var currentLatitude: Double = 0.0
    private var currentLongitude: Double = 0.0
    private var currentAddress: String = ""

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 1001
        private const val CALL_PERMISSION_REQUEST = 1002
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emergency_services)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        initializeViews()
        setupClickListeners()
        checkLocationPermission()
    }

    private fun initializeViews() {
        tvLocation = findViewById(R.id.tvLocation)
        btnCallHelp = findViewById(R.id.callHelpButton)
        setupEmergencyContacts()
    }
    
    private fun setupEmergencyContacts() {
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.contactsRecyclerView)
        
        val emergencyContacts = listOf(
            EmergencyContact("Police", "100", "🚔"),
            EmergencyContact("Ambulance", "102", "🚑"),
            EmergencyContact("Fire Brigade", "101", "🚒"),
            EmergencyContact("Women Helpline", "1091", "👮‍♀️"),
            EmergencyContact("Child Helpline", "1098", "👶"),
            EmergencyContact("Road Accident", "1073", "🚗")
        )
        
        recyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        recyclerView.adapter = EmergencyContactsAdapter(emergencyContacts) { contact ->
            makeEmergencyCall(contact.number, contact.name)
        }
    }
    
    data class EmergencyContact(val name: String, val number: String, val icon: String)
    
    private inner class EmergencyContactsAdapter(
        private val contacts: List<EmergencyContact>,
        private val onCallClick: (EmergencyContact) -> Unit
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<EmergencyContactsAdapter.ViewHolder>() {
        
        inner class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val tvIcon: android.widget.TextView = view.findViewById(android.R.id.icon)
            val tvName: android.widget.TextView = view.findViewById(android.R.id.text1)
            val tvNumber: android.widget.TextView = view.findViewById(android.R.id.text2)
            val btnCall: android.widget.Button = view.findViewById(android.R.id.button1)
        }
        
        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(android.R.layout.activity_list_item, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val contact = contacts[position]
            holder.tvIcon.text = contact.icon
            holder.tvName.text = contact.name
            holder.tvNumber.text = contact.number
            holder.btnCall.text = "Call"
            holder.btnCall.setOnClickListener { onCallClick(contact) }
        }
        
        override fun getItemCount() = contacts.size
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        // Main emergency button
        btnCallHelp.setOnClickListener {
            showEmergencyOptions()
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
        } else {
            getCurrentLocation()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    getCurrentLocation()
                }
            }
            CALL_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted, user can try calling again
                }
            }
        }
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    currentLatitude = it.latitude
                    currentLongitude = it.longitude
                    getAddressFromLocation(it.latitude, it.longitude)
                }
            }
        }
    }

    private fun getAddressFromLocation(latitude: Double, longitude: Double) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                currentAddress = buildString {
                    if (!address.getAddressLine(0).isNullOrEmpty()) {
                        append(address.getAddressLine(0))
                    }
                }
                tvLocation.text = "📍 $currentAddress"
            }
        } catch (e: Exception) {
            tvLocation.text = "📍 $latitude, $longitude"
            currentAddress = "$latitude, $longitude"
        }
    }

    private fun showEmergencyOptions() {
        val options = arrayOf(
            "🚔 Call Police (100)",
            "🚑 Call Ambulance (102)",
            "🚒 Call Fire (101)",
            "🚗 Request Roadside Help",
            "📍 Share My Location"
        )

        AlertDialog.Builder(this)
            .setTitle("Emergency Services")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> makeEmergencyCall("100", "Police")
                    1 -> makeEmergencyCall("102", "Ambulance")
                    2 -> makeEmergencyCall("101", "Fire")
                    3 -> requestEmergencyRoadsideHelp()
                    4 -> shareLocation()
                }
            }
            .show()
    }

    private fun makeEmergencyCall(number: String, service: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
            != PackageManager.PERMISSION_GRANTED) {
            // Use dial intent instead (doesn't require permission)
            val intent = Intent(Intent.ACTION_DIAL)
            intent.data = Uri.parse("tel:$number")
            startActivity(intent)
        } else {
            val intent = Intent(Intent.ACTION_CALL)
            intent.data = Uri.parse("tel:$number")
            startActivity(intent)
        }

        // Log emergency call
        logEmergencyAction("Called $service ($number)")
    }

    private fun requestEmergencyRoadsideHelp() {
        val userId = FirebaseUtils.currentUserId
        if (userId == null) {
            Toast.makeText(this, "Please login to request help", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Emergency Roadside Help")
            .setMessage("This will create an urgent service request at your current location. Continue?")
            .setPositiveButton("Yes, I Need Help") { _, _ ->
                createEmergencyBooking()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createEmergencyBooking() {
        val userId = FirebaseUtils.currentUserId ?: return

        DatabaseHelper.getUser(userId) { user ->
            val booking = Booking(
                userId = userId,
                userName = user?.fullName ?: "",
                userPhone = user?.phone ?: "",
                serviceType = "Emergency Services",
                serviceDescription = "URGENT: Emergency roadside assistance needed",
                serviceLocation = currentAddress,
                status = "pending",
                amount = 0.0, // Emergency - price determined later
                paymentStatus = "pending",
                userLocation = LocationData(
                    latitude = currentLatitude,
                    longitude = currentLongitude,
                    address = currentAddress,
                    timestamp = System.currentTimeMillis()
                ),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )

            val bookingId = FirebaseUtils.bookingsRef.push().key ?: System.currentTimeMillis().toString()
            val bookingWithId = booking.copy(bookingId = bookingId)

            FirebaseUtils.bookingsRef.child(bookingId).setValue(bookingWithId)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        // Create notification
                        val notification = Notification(
                            userId = userId,
                            title = "Emergency Request Sent",
                            message = "Your emergency request has been sent. Help is on the way!",
                            type = "booking",
                            createdAt = System.currentTimeMillis()
                        )
                        DatabaseHelper.createNotification(notification) { _, _ -> }

                        Toast.makeText(this, "Emergency request sent! Help is on the way.", Toast.LENGTH_LONG).show()

                        // Navigate to tracking
                        val intent = Intent(this, LiveTrackingActivity::class.java)
                        intent.putExtra("BOOKING_ID", bookingId)
                        intent.putExtra("SERVICE_TYPE", "Emergency Services")
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this, "Failed to send request. Please try calling emergency services.", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }

    private fun shareLocation() {
        if (currentLatitude == 0.0 && currentLongitude == 0.0) {
            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show()
            return
        }

        val locationUrl = "https://maps.google.com/?q=$currentLatitude,$currentLongitude"
        val shareText = "🆘 EMERGENCY! I need help!\n\nMy location: $currentAddress\n\n$locationUrl"

        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, shareText)
        startActivity(Intent.createChooser(intent, "Share Location"))

        logEmergencyAction("Shared location")
    }

    private fun logEmergencyAction(action: String) {
        val userId = FirebaseUtils.currentUserId ?: return

        val logData = hashMapOf(
            "userId" to userId,
            "action" to action,
            "location" to currentAddress,
            "latitude" to currentLatitude,
            "longitude" to currentLongitude,
            "timestamp" to System.currentTimeMillis()
        )

        FirebaseUtils.database.reference.child("emergency_logs").push().setValue(logData)
    }
}
