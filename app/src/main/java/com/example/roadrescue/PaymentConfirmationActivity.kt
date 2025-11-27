package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class PaymentConfirmationActivity : AppCompatActivity() {

    private lateinit var ivStatus: ImageView
    private lateinit var tvStatusTitle: TextView
    private lateinit var tvStatusMessage: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvServiceType: TextView
    private lateinit var tvAmount: TextView
    private lateinit var tvPaymentMethod: TextView
    private lateinit var tvPaymentId: TextView
    private lateinit var tvDateTime: TextView
    private lateinit var btnTrackService: Button
    private lateinit var btnBackToHome: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment_confirmation)

        initializeViews()
        displayConfirmationDetails()
        setupClickListeners()
    }

    private fun initializeViews() {
        ivStatus = findViewById(R.id.ivStatus)
        tvStatusTitle = findViewById(R.id.tvStatusTitle)
        tvStatusMessage = findViewById(R.id.tvStatusMessage)
        tvBookingId = findViewById(R.id.tvBookingId)
        tvServiceType = findViewById(R.id.tvServiceType)
        tvAmount = findViewById(R.id.tvAmount)
        tvPaymentMethod = findViewById(R.id.tvPaymentMethod)
        tvPaymentId = findViewById(R.id.tvPaymentId)
        tvDateTime = findViewById(R.id.tvDateTime)
        btnTrackService = findViewById(R.id.btnTrackService)
        btnBackToHome = findViewById(R.id.btnBackToHome)
    }

    private fun displayConfirmationDetails() {
        val status = intent.getStringExtra("STATUS") ?: "success"
        val bookingId = intent.getStringExtra("BOOKING_ID") ?: ""
        val serviceType = intent.getStringExtra("SERVICE_TYPE") ?: "Service"
        val amount = intent.getIntExtra("AMOUNT", 0)
        val paymentMethod = intent.getStringExtra("PAYMENT_METHOD") ?: "Razorpay"
        val paymentId = intent.getStringExtra("PAYMENT_ID") ?: ""

        // Set status UI
        if (status == "success") {
            ivStatus.setImageResource(R.drawable.check)
            tvStatusTitle.text = "Payment Successful!"
            tvStatusMessage.text = "Your booking has been confirmed. A service provider will be assigned shortly."
            btnTrackService.visibility = View.VISIBLE
        } else {
            ivStatus.setImageResource(R.drawable.warning)
            tvStatusTitle.text = "Payment Failed"
            tvStatusMessage.text = intent.getStringExtra("ERROR_MESSAGE") ?: "Something went wrong. Please try again."
            btnTrackService.visibility = View.GONE
        }

        // Set booking details
        tvBookingId.text = "#${bookingId.take(8).uppercase()}"
        tvServiceType.text = serviceType
        tvAmount.text = "₹$amount"
        tvPaymentMethod.text = paymentMethod
        tvPaymentId.text = paymentId.ifEmpty { "N/A" }

        // Set date time
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        tvDateTime.text = dateFormat.format(Date())
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            navigateToHome()
        }

        btnTrackService.setOnClickListener {
            val bookingId = intent.getStringExtra("BOOKING_ID") ?: ""
            val serviceType = intent.getStringExtra("SERVICE_TYPE") ?: "Service"
            
            val intent = Intent(this, LiveTrackingActivity::class.java).apply {
                putExtra("BOOKING_ID", bookingId)
                putExtra("SERVICE_TYPE", serviceType)
            }
            startActivity(intent)
            finish()
        }

        btnBackToHome.setOnClickListener {
            navigateToHome()
        }
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finishAffinity()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        navigateToHome()
    }
}
