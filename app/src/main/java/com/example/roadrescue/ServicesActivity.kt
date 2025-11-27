package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class ServicesActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_services)

        // Get search query from intent if any
        val searchQuery = intent.getStringExtra("SEARCH_QUERY")

        // If there's a search query, you can filter services here
        if (!searchQuery.isNullOrEmpty()) {
            // Implement search/filter logic based on the query
            // You can highlight or auto-select relevant service
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        // Set up service card clicks - DIRECT BOOKING for simple services
        findViewById<CardView>(R.id.cardTowing).setOnClickListener {
            startBookingActivity("Towing Service", "Professional towing service for all vehicle types")
        }

        findViewById<CardView>(R.id.cardFuel).setOnClickListener {
            startBookingActivity("Fuel Delivery", "Quick fuel delivery when you run out of gas")
        }

        findViewById<CardView>(R.id.cardTire).setOnClickListener {
            startBookingActivity("Tire Change", "Fast tire change service for flat tires")
        }

        findViewById<CardView>(R.id.cardBattery).setOnClickListener {
            startBookingActivity("Battery Jump", "Quick battery jump start service")
        }

        // Mechanic service goes to mechanic selection first
        findViewById<CardView>(R.id.cardMechanic).setOnClickListener {
            startActivity(Intent(this, MechanicServiceActivity::class.java))
        }

        // Emergency services goes to emergency screen
        findViewById<CardView>(R.id.cardEmergency).setOnClickListener {
            startActivity(Intent(this, EmergencyServicesActivity::class.java))
        }
    }

    private fun startBookingActivity(serviceType: String, serviceDescription: String) {
        val intent = Intent(this, BookingActivity::class.java)
        intent.putExtra("SERVICE_TYPE", serviceType)
        intent.putExtra("SERVICE_DESCRIPTION", serviceDescription)
        startActivity(intent)
    }
}