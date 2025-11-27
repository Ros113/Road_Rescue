package com.example.roadrescue

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.roadrescue.model.User
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import java.util.*

class HomeActivity : AppCompatActivity() {

    private lateinit var tvUserName: TextView
    private lateinit var tvLocation: TextView
    private lateinit var ivProfilePic: ImageView
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        try {
            setContentView(R.layout.activity_home)

            // Check if user is logged in
            if (FirebaseUtils.currentUserId == null) {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                return
            }

            fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

            initializeViews()
            loadUserData()
            setupClickListeners()
            setupBottomNavigation()
            checkLocationPermission()
        } catch (e: Exception) {
            Toast.makeText(this, "Error loading home: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
            // Go back to login if home fails
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun initializeViews() {
        try {
            tvUserName = findViewById(R.id.tvUserName)
            tvLocation = findViewById(R.id.tvLocation)
            ivProfilePic = findViewById(R.id.ivProfilePic)
            setupNearbyProviders()
        } catch (e: Exception) {
            android.util.Log.e("HomeActivity", "Error initializing views: ${e.message}", e)
            throw e
        }
    }
    
    private fun setupNearbyProviders() {
        val recyclerView = findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvNearbyProviders)
        
        // Sample nearby providers data
        val providers = listOf(
            ServiceProvider("Mike's Towing", "Towing Service", 4.8, "2.3 km", true),
            ServiceProvider("Quick Fix Auto", "Mechanic", 4.5, "3.1 km", true),
            ServiceProvider("24/7 Roadside", "Emergency", 4.9, "1.8 km", true),
            ServiceProvider("City Tow Service", "Towing", 4.6, "4.2 km", false)
        )
        
        recyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        recyclerView.adapter = ProvidersAdapter(providers)
    }
    
    data class ServiceProvider(
        val name: String,
        val service: String,
        val rating: Double,
        val distance: String,
        val available: Boolean
    )
    
    private inner class ProvidersAdapter(
        private val providers: List<ServiceProvider>
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<ProvidersAdapter.ViewHolder>() {
        
        inner class ViewHolder(view: android.view.View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(view) {
            val tvName: android.widget.TextView = view.findViewById(R.id.tvProviderName)
            val tvService: android.widget.TextView = view.findViewById(R.id.tvServiceType)
            val tvRating: android.widget.TextView = view.findViewById(R.id.tvRating)
            val tvDistance: android.widget.TextView = view.findViewById(R.id.tvDistance)
            val tvAvailability: android.widget.TextView = view.findViewById(R.id.tvAvailability)
            val ratingBar: android.widget.RatingBar = view.findViewById(R.id.ratingBar)
        }
        
        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = android.view.LayoutInflater.from(parent.context)
                .inflate(R.layout.item_service_provider, parent, false)
            return ViewHolder(view)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val provider = providers[position]
            holder.tvName.text = provider.name
            holder.tvService.text = provider.service
            holder.tvRating.text = provider.rating.toString()
            holder.tvDistance.text = provider.distance
            holder.tvAvailability.text = if (provider.available) "Available" else "Busy"
            holder.tvAvailability.setTextColor(
                if (provider.available) 
                    android.graphics.Color.parseColor("#4CAF50") 
                else 
                    android.graphics.Color.parseColor("#F44336")
            )
            holder.ratingBar.rating = provider.rating.toFloat()
            
            holder.itemView.setOnClickListener {
                val intent = android.content.Intent(this@HomeActivity, BookingActivity::class.java)
                intent.putExtra("SERVICE_TYPE", provider.service)
                intent.putExtra("MECHANIC_NAME", provider.name)
                startActivity(intent)
            }
        }
        
        override fun getItemCount() = providers.size
    }

    private fun loadUserData() {
        val currentUserId = FirebaseUtils.currentUserId
        if (currentUserId != null) {
            DatabaseHelper.getUser(currentUserId) { user ->
                user?.let {
                    updateUI(user)
                }
            }
        }
    }

    private fun updateUI(user: User) {
        tvUserName.text = "Hello, ${user.fullName.ifEmpty { "User" }}"
        
        if (user.address.isNotEmpty()) {
            tvLocation.text = "📍 ${user.address}"
        }

        // Load profile image
        if (user.profileImage.isNotEmpty()) {
            Glide.with(this)
                .load(user.profileImage)
                .placeholder(R.drawable.ic_profile)
                .circleCrop()
                .into(ivProfilePic)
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
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation()
            }
        }
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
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
                val locationText = buildString {
                    if (!address.subLocality.isNullOrEmpty()) append("${address.subLocality}, ")
                    if (!address.locality.isNullOrEmpty()) append(address.locality)
                }
                tvLocation.text = "📍 ${locationText.trimEnd(',', ' ')}"

                // Update user's address in database
                FirebaseUtils.currentUserId?.let { userId ->
                    DatabaseHelper.updateUser(userId, mapOf("address" to locationText)) { _, _ -> }
                }
            }
        } catch (e: Exception) {
            tvLocation.text = "📍 Location available"
        }
    }

    private fun setupClickListeners() {
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val btnFavorite = findViewById<CardView>(R.id.btnFavorite)

        // Service cards
        findViewById<CardView>(R.id.cardTowing).setOnClickListener {
            startServiceActivity("Towing Service")
        }

        findViewById<CardView>(R.id.cardFlatTire).setOnClickListener {
            startServiceActivity("Tire Change")
        }

        findViewById<CardView>(R.id.cardFuel).setOnClickListener {
            startServiceActivity("Fuel Delivery")
        }

        findViewById<CardView>(R.id.cardBattery).setOnClickListener {
            startServiceActivity("Battery Jump")
        }

        // Search functionality
        etSearch.setOnClickListener {
            startActivity(Intent(this, ServicesActivity::class.java))
        }

        // Profile icon
        btnFavorite.setOnClickListener {
            startActivity(Intent(this, ProfileSettingsActivity::class.java))
        }

        // Profile picture click
        ivProfilePic.setOnClickListener {
            startActivity(Intent(this, ProfileSettingsActivity::class.java))
        }

        // Emergency button and notification icon are handled by bottom navigation
    }

    private fun startServiceActivity(serviceType: String) {
        val intent = Intent(this, BookingActivity::class.java)
        intent.putExtra("SERVICE_TYPE", serviceType)
        startActivity(intent)
    }

    private fun setupBottomNavigation() {
        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    // Already on home
                    true
                }
                R.id.navigation_history -> {
                    startActivity(Intent(this, HistoryActivity::class.java))
                    true
                }
                R.id.navigation_notifications -> {
                    startActivity(Intent(this, NotificationActivity::class.java))
                    true
                }
                R.id.navigation_profile -> {
                    startActivity(Intent(this, ProfileSettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
        bottomNavigation.selectedItemId = R.id.navigation_home
    }

    override fun onResume() {
        super.onResume()
        loadUserData()
    }
}
