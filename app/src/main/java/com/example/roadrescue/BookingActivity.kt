package com.example.roadrescue

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.text.TextUtils
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.roadrescue.model.Booking
import com.example.roadrescue.model.LocationData
import com.example.roadrescue.model.Notification
import com.example.roadrescue.model.Vehicle
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.*

class BookingActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var dateEditText: TextInputEditText
    private lateinit var timeEditText: TextInputEditText
    private lateinit var btnContinue: MaterialButton
    private lateinit var serviceTypeCard: MaterialCardView
    private lateinit var tvServiceType: TextView
    private lateinit var serviceIcon: ImageView

    // Vehicle information fields
    private lateinit var etVehicleMake: TextInputEditText
    private lateinit var etVehicleModel: TextInputEditText
    private lateinit var etLicensePlate: TextInputEditText
    private lateinit var etLocation: TextInputEditText
    private lateinit var etNotes: TextInputEditText

    // TextInputLayouts for validation
    private lateinit var tilVehicleMake: TextInputLayout
    private lateinit var tilVehicleModel: TextInputLayout
    private lateinit var tilLicensePlate: TextInputLayout
    private lateinit var tilLocation: TextInputLayout
    private lateinit var tilDate: TextInputLayout
    private lateinit var tilTime: TextInputLayout

    private var serviceType: String = ""
    private var mechanicName: String = ""
    private var mechanicSpecialty: String = ""

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentLatitude: Double = 0.0
    private var currentLongitude: Double = 0.0
    private var createdBookingId: String = ""

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        // Check if user is logged in
        if (FirebaseUtils.currentUserId == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        initializeViews()

        // Get service details from intent
        serviceType = intent.getStringExtra("SERVICE_TYPE") ?: "Towing Service"
        mechanicName = intent.getStringExtra("MECHANIC_NAME") ?: ""
        mechanicSpecialty = intent.getStringExtra("MECHANIC_SPECIALTY") ?: ""

        displayServiceInfo(serviceType, mechanicName, mechanicSpecialty)
        setupClickListeners()
        setupFocusChangeListeners()
        setCurrentDateTime()
        loadUserVehicles()
        getCurrentLocation()
    }

    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        btnContinue = findViewById(R.id.btnContinueToPayment)
        dateEditText = findViewById(R.id.dateEditText)
        timeEditText = findViewById(R.id.timeEditText)
        serviceTypeCard = findViewById(R.id.serviceTypeCard)
        tvServiceType = findViewById(R.id.tvServiceType)
        serviceIcon = findViewById(R.id.serviceIcon)

        etVehicleMake = findViewById(R.id.etVehicleMake)
        etVehicleModel = findViewById(R.id.etVehicleModel)
        etLicensePlate = findViewById(R.id.etLicensePlate)
        etLocation = findViewById(R.id.etLocation)
        etNotes = findViewById(R.id.etNotes)

        tilVehicleMake = findViewById(R.id.tilVehicleMake)
        tilVehicleModel = findViewById(R.id.tilVehicleModel)
        tilLicensePlate = findViewById(R.id.tilLicensePlate)
        tilLocation = findViewById(R.id.tilLocation)
        tilDate = findViewById(R.id.tilDate)
        tilTime = findViewById(R.id.tilTime)
    }

    private fun displayServiceInfo(serviceType: String, mechanicName: String, mechanicSpecialty: String) {
        tvServiceType.text = serviceType
        updateServiceIcon(serviceType)
    }

    private fun updateServiceIcon(serviceType: String) {
        when (serviceType.toLowerCase()) {
            "towing service" -> serviceIcon.setImageResource(R.drawable.towing)
            "fuel delivery" -> serviceIcon.setImageResource(R.drawable.img_2)
            "tire change" -> serviceIcon.setImageResource(R.drawable.img_1)
            "battery jump" -> serviceIcon.setImageResource(R.drawable.img_3)
            "mechanic service" -> serviceIcon.setImageResource(R.drawable.img_5)
            "emergency services" -> serviceIcon.setImageResource(R.drawable.img_6)
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        dateEditText.setOnClickListener { showDatePicker() }
        timeEditText.setOnClickListener { showTimePicker() }

        btnContinue.setOnClickListener {
            if (validateBookingForm()) {
                createBooking()
            }
        }

        etLocation.setOnClickListener {
            // Open location picker
            Toast.makeText(this, "Open location picker", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupFocusChangeListeners() {
        etVehicleMake.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) clearError(tilVehicleMake) }
        etVehicleModel.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) clearError(tilVehicleModel) }
        etLicensePlate.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) clearError(tilLicensePlate) }
        etLocation.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) clearError(tilLocation) }
        dateEditText.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) clearError(tilDate) }
        timeEditText.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) clearError(tilTime) }
    }

    private fun clearError(textInputLayout: TextInputLayout) {
        textInputLayout.error = null
        textInputLayout.isErrorEnabled = false
    }

    private fun setCurrentDateTime() {
        val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        dateEditText.setText(currentDate)
        val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        timeEditText.setText(currentTime)
    }

    private fun validateBookingForm(): Boolean {
        var isValid = true

        val vehicleMake = etVehicleMake.text.toString().trim()
        val vehicleModel = etVehicleModel.text.toString().trim()
        val licensePlate = etLicensePlate.text.toString().trim()
        val location = etLocation.text.toString().trim()
        val date = dateEditText.text.toString().trim()
        val time = timeEditText.text.toString().trim()

        if (TextUtils.isEmpty(vehicleMake)) {
            tilVehicleMake.error = "Vehicle make is required"
            isValid = false
        }

        if (TextUtils.isEmpty(vehicleModel)) {
            tilVehicleModel.error = "Vehicle model is required"
            isValid = false
        }

        if (TextUtils.isEmpty(licensePlate)) {
            tilLicensePlate.error = "License plate is required"
            isValid = false
        }

        if (TextUtils.isEmpty(location)) {
            tilLocation.error = "Location is required"
            isValid = false
        }

        if (TextUtils.isEmpty(date)) {
            tilDate.error = "Date is required"
            isValid = false
        }

        if (TextUtils.isEmpty(time)) {
            tilTime.error = "Time is required"
            isValid = false
        }

        return isValid
    }

    private fun loadUserVehicles() {
        val userId = FirebaseUtils.currentUserId ?: return
        DatabaseHelper.getUserVehicles(userId) { vehicles ->
            if (vehicles.isNotEmpty()) {
                val vehicle = vehicles.first()
                etVehicleMake.setText(vehicle.make)
                etVehicleModel.setText(vehicle.model)
                etLicensePlate.setText(vehicle.licensePlate)
            }
        }
    }

    private fun getCurrentLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
        } else {
            fetchLocation()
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
                fetchLocation()
            }
        }
    }

    private fun fetchLocation() {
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
                val addressText = buildString {
                    if (!address.subLocality.isNullOrEmpty()) append("${address.subLocality}, ")
                    if (!address.locality.isNullOrEmpty()) append("${address.locality}, ")
                    if (!address.adminArea.isNullOrEmpty()) append(address.adminArea)
                }
                etLocation.setText(addressText.trimEnd(',', ' '))
            }
        } catch (e: Exception) {
            etLocation.setText("$latitude, $longitude")
        }
    }

    private fun createBooking() {
        val userId = FirebaseUtils.currentUserId ?: return

        val vehicleMake = etVehicleMake.text.toString().trim()
        val vehicleModel = etVehicleModel.text.toString().trim()
        val licensePlate = etLicensePlate.text.toString().trim()
        val location = etLocation.text.toString().trim()
        val date = dateEditText.text.toString().trim()
        val time = timeEditText.text.toString().trim()
        val notes = etNotes.text.toString().trim()

        // Get user details
        DatabaseHelper.getUser(userId) { user ->
            val booking = Booking(
                userId = userId,
                userName = user?.fullName ?: "",
                userPhone = user?.phone ?: "",
                serviceType = serviceType,
                serviceProviderName = mechanicName,
                vehicleMake = vehicleMake,
                vehicleModel = vehicleModel,
                licensePlate = licensePlate,
                serviceLocation = location,
                date = date,
                time = time,
                notes = notes,
                status = "pending",
                amount = calculateAmount(serviceType),
                paymentStatus = "pending",
                userLocation = LocationData(
                    latitude = currentLatitude,
                    longitude = currentLongitude,
                    address = location,
                    timestamp = System.currentTimeMillis()
                ),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )

            showLoading(true)

            // Create booking in Firebase
            val bookingId = FirebaseUtils.bookingsRef.push().key ?: System.currentTimeMillis().toString()
            val bookingWithId = booking.copy(bookingId = bookingId)
            createdBookingId = bookingId

            FirebaseUtils.bookingsRef.child(bookingId).setValue(bookingWithId)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        // Create notification
                        val notification = Notification(
                            userId = userId,
                            title = "Booking Created",
                            message = "Your $serviceType booking has been created. Booking ID: #${bookingId.take(8).uppercase()}",
                            type = "booking",
                            createdAt = System.currentTimeMillis()
                        )
                        DatabaseHelper.createNotification(notification) { _, _ -> }

                        showLoading(false)
                        Toast.makeText(this, "Booking created successfully!", Toast.LENGTH_SHORT).show()
                        proceedToPayment(bookingWithId)
                    } else {
                        showLoading(false)
                        Toast.makeText(this, "Failed to create booking: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    private fun calculateAmount(serviceType: String): Double {
        return when (serviceType.toLowerCase()) {
            "towing service" -> 2000.0
            "fuel delivery" -> 500.0
            "tire change" -> 300.0
            "battery jump" -> 200.0
            "mechanic service" -> 1500.0
            "emergency services" -> 1000.0
            else -> 1000.0
        }
    }

    private fun proceedToPayment(booking: Booking) {
        val intent = Intent(this, PaymentActivity::class.java)
        intent.putExtra("BOOKING_ID", booking.bookingId)
        intent.putExtra("SERVICE_TYPE", booking.serviceType)
        intent.putExtra("AMOUNT", booking.amount)
        intent.putExtra("VEHICLE_DETAILS", "${booking.vehicleMake} ${booking.vehicleModel} (${booking.licensePlate})")
        startActivity(intent)
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val datePicker = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val selectedDate = Calendar.getInstance()
                selectedDate.set(year, month, dayOfMonth)
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                dateEditText.setText(sdf.format(selectedDate.time))
                clearError(tilDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePicker.datePicker.minDate = calendar.timeInMillis
        datePicker.show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        val timePicker = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                val selectedTime = Calendar.getInstance()
                selectedTime.set(Calendar.HOUR_OF_DAY, hourOfDay)
                selectedTime.set(Calendar.MINUTE, minute)
                val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
                timeEditText.setText(sdf.format(selectedTime.time))
                clearError(tilTime)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        )
        timePicker.show()
    }

    private fun showLoading(show: Boolean) {
        btnContinue.isEnabled = !show
        btnContinue.text = if (show) "Creating Booking..." else "Continue to Payment"
    }
}