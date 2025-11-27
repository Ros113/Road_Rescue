package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class MechanicServiceActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mechanic_service)

        // Back button
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        // Mechanic Cards - Direct booking with specific mechanic
        findViewById<MaterialCardView>(R.id.cardMechanic1).setOnClickListener {
            startBooking("Mechanic Service", "John Smith", "Engine Specialist • 4.8 ★")
        }

        findViewById<MaterialCardView>(R.id.cardMechanic2).setOnClickListener {
            startBooking("Mechanic Service", "Mike Johnson", "Transmission Expert • 4.9 ★")
        }

        findViewById<MaterialCardView>(R.id.cardMechanic3).setOnClickListener {
            startBooking("Mechanic Service", "Sarah Williams", "Electrical Systems • 4.7 ★")
        }

        // Individual book buttons for each mechanic
        findViewById<MaterialButton>(R.id.btnBookService).setOnClickListener {
            // Generic mechanic booking without specific mechanic
            startBooking("Mechanic Service", "", "Professional mechanic services for repairs")
        }
    }

    // Start Booking Activity with mechanic details
    private fun startBooking(serviceType: String, mechanicName: String, mechanicSpecialty: String) {
        val intent = Intent(this, BookingActivity::class.java)
        intent.putExtra("SERVICE_TYPE", serviceType)
        intent.putExtra("MECHANIC_NAME", mechanicName)
        intent.putExtra("MECHANIC_SPECIALTY", mechanicSpecialty)
        intent.putExtra("SERVICE_DESCRIPTION", "Professional mechanic services for all vehicle repairs and maintenance")
        startActivity(intent)
    }
}