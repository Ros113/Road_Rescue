package com.example.roadrescue

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import com.example.roadrescue.services.LiveLocationService
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseListenerHandle
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton

class LiveTrackingActivity : AppCompatActivity(), OnMapReadyCallback {

    private var googleMap: GoogleMap? = null
    private var userMarker: Marker? = null
    private var providerMarker: Marker? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var bookingId: String = ""
    private var serviceType: String = ""
    private var providerPhone: String = ""
    private var providerName: String = ""

    private var bookingListenerHandle: FirebaseListenerHandle? = null

    private var tvProviderName: TextView? = null
    private var tvEta: TextView? = null
    private var tvStatus: TextView? = null

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_live_tracking)

        bookingId = intent.getStringExtra("BOOKING_ID") ?: ""
        serviceType = intent.getStringExtra("SERVICE_TYPE") ?: "Service"

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        initializeViews()
        setupMap()
        setupClickListeners()
        checkLocationPermission()
    }

    private fun initializeViews() {
        // Views are optional in this layout - using static display
        tvProviderName = null
        tvEta = null
        tvStatus = null
    }

    private fun setupMap() {
        // Layout uses static map image, not Google Maps fragment
        // For production, replace ImageView with actual SupportMapFragment
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        
        map.uiSettings.apply {
            isZoomControlsEnabled = true
            isMyLocationButtonEnabled = true
            isCompassEnabled = true
        }

        // Start listening to booking updates
        if (bookingId.isNotEmpty()) {
            startBookingListener()
        }

        // Get current location
        getCurrentLocation()
    }
    
    override fun onStart() {
        super.onStart()
        // Start booking listener even without map
        if (bookingId.isNotEmpty()) {
            startBookingListener()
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
            startLocationService()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationService()
                getCurrentLocation()
            } else {
                Toast.makeText(this, "Location permission required for tracking", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startLocationService() {
        if (bookingId.isNotEmpty()) {
            val serviceIntent = Intent(this, LiveLocationService::class.java).apply {
                putExtra(LiveLocationService.EXTRA_BOOKING_ID, bookingId)
                putExtra(LiveLocationService.EXTRA_IS_PROVIDER, false)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
        }
    }

    private fun stopLocationService() {
        stopService(Intent(this, LiveLocationService::class.java))
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            
            googleMap?.isMyLocationEnabled = true
            
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    val userLatLng = LatLng(it.latitude, it.longitude)
                    updateUserMarker(userLatLng)
                    googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 15f))

                    // Update user location in booking
                    if (bookingId.isNotEmpty()) {
                        val locationData = LocationData(
                            latitude = it.latitude,
                            longitude = it.longitude,
                            timestamp = System.currentTimeMillis()
                        )
                        DatabaseHelper.updateLiveLocation(bookingId, locationData, false)
                    }
                }
            }
        }
    }

    private fun startBookingListener() {
        bookingListenerHandle = DatabaseHelper.listenToBooking(bookingId) { booking ->
            booking?.let { updateUI(it) }
        }
    }

    private fun updateUI(booking: Booking) {
        runOnUiThread {
            providerName = booking.serviceProviderName
            providerPhone = booking.serviceProviderPhone

            tvProviderName?.text = if (providerName.isNotEmpty()) providerName else "Finding provider..."
            tvStatus?.text = formatStatus(booking.status)
            tvEta?.text = if (booking.etaMinutes > 0) "${booking.etaMinutes} min" else "Calculating..."

            // Update provider marker
            if (booking.providerLocation.latitude != 0.0 && booking.providerLocation.longitude != 0.0) {
                val providerLatLng = LatLng(
                    booking.providerLocation.latitude,
                    booking.providerLocation.longitude
                )
                updateProviderMarker(providerLatLng)
                fitBothMarkers()
            }

            // Handle completed/cancelled status
            when (booking.status) {
                "completed" -> {
                    stopLocationService()
                    showCompletionDialog()
                }
                "cancelled" -> {
                    stopLocationService()
                    showCancellationDialog()
                }
            }
        }
    }

    private fun formatStatus(status: String): String {
        return when (status) {
            "pending" -> "Waiting for provider..."
            "accepted" -> "Provider accepted"
            "in_progress" -> "Service in progress"
            "completed" -> "Service completed"
            "cancelled" -> "Service cancelled"
            else -> status.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
    }

    private fun updateUserMarker(latLng: LatLng) {
        if (userMarker == null) {
            userMarker = googleMap?.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title("Your Location")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
            )
        } else {
            userMarker?.position = latLng
        }
    }

    private fun updateProviderMarker(latLng: LatLng) {
        if (providerMarker == null) {
            providerMarker = googleMap?.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title(providerName.ifEmpty { "Service Provider" })
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))
            )
        } else {
            providerMarker?.position = latLng
        }
    }

    private fun fitBothMarkers() {
        val userPos = userMarker?.position
        val providerPos = providerMarker?.position

        if (userPos != null && providerPos != null) {
            val bounds = LatLngBounds.Builder()
                .include(userPos)
                .include(providerPos)
                .build()
            googleMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))
        }
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        findViewById<MaterialButton>(R.id.btnCall).setOnClickListener {
            if (providerPhone.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$providerPhone"))
                startActivity(intent)
            } else {
                Toast.makeText(this, "Provider phone not available", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<MaterialButton>(R.id.btnMessage).setOnClickListener {
            if (providerPhone.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("sms:$providerPhone"))
                intent.putExtra("sms_body", "Hello, I need assistance with my $serviceType")
                startActivity(intent)
            } else {
                Toast.makeText(this, "Provider phone not available", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnCancel).setOnClickListener {
            showCancelConfirmation()
        }
    }

    private fun showCancelConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Cancel Service")
            .setMessage("Are you sure you want to cancel this service?")
            .setPositiveButton("Yes, Cancel") { _, _ ->
                cancelBooking()
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun cancelBooking() {
        if (bookingId.isNotEmpty()) {
            DatabaseHelper.updateBookingStatus(bookingId, "cancelled") { success, error ->
                if (success) {
                    stopLocationService()
                    Toast.makeText(this, "Service cancelled", Toast.LENGTH_SHORT).show()
                    navigateToHome()
                } else {
                    Toast.makeText(this, "Failed to cancel: $error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showCompletionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Service Completed")
            .setMessage("Your service has been completed. Would you like to leave feedback?")
            .setPositiveButton("Leave Feedback") { _, _ ->
                val intent = Intent(this, FeedbackActivity::class.java)
                intent.putExtra("BOOKING_ID", bookingId)
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Later") { _, _ ->
                navigateToHome()
            }
            .setCancelable(false)
            .show()
    }

    private fun showCancellationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Service Cancelled")
            .setMessage("This service has been cancelled.")
            .setPositiveButton("OK") { _, _ ->
                navigateToHome()
            }
            .setCancelable(false)
            .show()
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        bookingListenerHandle?.let { DatabaseHelper.removeListener(it) }
    }
}
