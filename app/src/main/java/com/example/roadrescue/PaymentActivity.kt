package com.example.roadrescue

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.roadrescue.model.Notification
import com.example.roadrescue.model.Transaction
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import org.json.JSONObject

class PaymentActivity : AppCompatActivity(), PaymentResultListener {

    private lateinit var btnBack: ImageButton
    private lateinit var btnPayWithRazorpay: MaterialButton
    private lateinit var cardRazorpay: MaterialCardView
    private lateinit var tvPaymentDescription: TextView
    private lateinit var tvPaymentAmount: TextView

    private var bookingId: String = ""
    private var serviceType: String = ""
    private var mechanicName: String = ""
    private var vehicleDetails: String = ""
    private var amount: Double = 2000.0

    // TODO: Replace with your Razorpay API Key
    private val razorpayApiKey = "rzp_test_Rk1ajrTJ4diWEv"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)

        // Get service details from intent
        bookingId = intent.getStringExtra("BOOKING_ID") ?: ""
        serviceType = intent.getStringExtra("SERVICE_TYPE") ?: "Towing Service"
        mechanicName = intent.getStringExtra("MECHANIC_NAME") ?: ""
        vehicleDetails = intent.getStringExtra("VEHICLE_DETAILS") ?: "Vehicle"
        amount = intent.getDoubleExtra("AMOUNT", 2000.0)

        initializeViews()
        setupClickListeners()
        updatePaymentDetails()
    }

    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        btnPayWithRazorpay = findViewById(R.id.btnPayWithRazorpay)
        cardRazorpay = findViewById(R.id.cardRazorpay)
        tvPaymentDescription = findViewById(R.id.tvPaymentDescription)
        tvPaymentAmount = findViewById(R.id.tvPaymentAmount)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            onBackPressed()
        }

        btnPayWithRazorpay.setOnClickListener {
            startRazorpayPayment()
        }

        cardRazorpay.setOnClickListener {
            startRazorpayPayment()
        }
    }

    private fun updatePaymentDetails() {
        tvPaymentAmount.text = "Pay ₹${amount.toInt()}"

        val description = if (mechanicName.isNotEmpty()) {
            "$serviceType with $mechanicName for $vehicleDetails"
        } else {
            "$serviceType for $vehicleDetails"
        }
        tvPaymentDescription.text = description
    }

    private fun startRazorpayPayment() {
        val checkout = Checkout()
        checkout.setKeyID(razorpayApiKey)

        try {
            val options = JSONObject()
            options.put("name", "Road Rescue")
            options.put("description", "$serviceType - $vehicleDetails")
            options.put("currency", "INR")
            options.put("amount", (amount * 100).toInt()) // Amount in paise

            // Prefill user details
            val prefill = JSONObject()
            FirebaseUtils.auth.currentUser?.let { user ->
                prefill.put("email", user.email ?: "")
                prefill.put("contact", user.phoneNumber ?: "")
            }
            options.put("prefill", prefill)

            // Theme
            val theme = JSONObject()
            theme.put("color", "#FF5722")
            options.put("theme", theme)

            // Notes for reference
            val notes = JSONObject()
            notes.put("booking_id", bookingId)
            notes.put("service_type", serviceType)
            options.put("notes", notes)

            showLoading(true)
            checkout.open(this, options)

        } catch (e: Exception) {
            showLoading(false)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        showLoading(false)
        
        razorpayPaymentId?.let { paymentId ->
            // Update booking payment status
            if (bookingId.isNotEmpty()) {
                DatabaseHelper.updateBookingPayment(
                    bookingId = bookingId,
                    paymentStatus = "paid",
                    paymentId = paymentId,
                    paymentMethod = "Razorpay"
                ) { success, error ->
                    if (!success) {
                        Toast.makeText(this, "Failed to update booking: $error", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Create transaction record
            createTransactionRecord(paymentId, "completed")

            // Create notification
            createPaymentNotification(paymentId, true)

            // Navigate to confirmation
            navigateToConfirmation(paymentId, "success")
        }
    }

    override fun onPaymentError(code: Int, response: String?) {
        showLoading(false)
        
        val errorMessage = when (code) {
            Checkout.NETWORK_ERROR -> "Network error. Please check your connection."
            Checkout.INVALID_OPTIONS -> "Invalid payment options."
            Checkout.PAYMENT_CANCELED -> "Payment cancelled."
            else -> response ?: "Payment failed. Please try again."
        }

        Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()

        // Update booking status if payment failed
        if (bookingId.isNotEmpty()) {
            DatabaseHelper.updateBookingPayment(
                bookingId = bookingId,
                paymentStatus = "failed",
                paymentId = "",
                paymentMethod = "Razorpay"
            ) { _, _ -> }
        }

        // Create failed transaction record
        createTransactionRecord("", "failed")
    }

    private fun createTransactionRecord(paymentId: String, status: String) {
        val userId = FirebaseUtils.currentUserId ?: return

        val transaction = Transaction(
            userId = userId,
            type = "debit",
            amount = amount,
            description = "$serviceType - $vehicleDetails",
            paymentMethod = "Razorpay",
            status = status,
            createdAt = System.currentTimeMillis()
        )

        DatabaseHelper.createTransaction(transaction) { _, _ -> }
    }

    private fun createPaymentNotification(paymentId: String, success: Boolean) {
        val userId = FirebaseUtils.currentUserId ?: return

        val notification = Notification(
            userId = userId,
            title = if (success) "Payment Successful" else "Payment Failed",
            message = if (success) 
                "Your payment of ₹${amount.toInt()} for $serviceType was successful. Payment ID: $paymentId"
            else 
                "Your payment of ₹${amount.toInt()} for $serviceType failed. Please try again.",
            type = "payment",
            isRead = false,
            createdAt = System.currentTimeMillis()
        )

        DatabaseHelper.createNotification(notification) { _, _ -> }
    }

    private fun navigateToConfirmation(paymentId: String, status: String) {
        val intent = Intent(this, PaymentConfirmationActivity::class.java).apply {
            putExtra("BOOKING_ID", bookingId)
            putExtra("SERVICE_TYPE", serviceType)
            putExtra("MECHANIC_NAME", mechanicName)
            putExtra("VEHICLE_DETAILS", vehicleDetails)
            putExtra("PAYMENT_ID", paymentId)
            putExtra("PAYMENT_METHOD", "Razorpay")
            putExtra("AMOUNT", amount.toInt())
            putExtra("STATUS", status)
        }
        startActivity(intent)
        finish()
    }

    private fun showLoading(show: Boolean) {
        btnPayWithRazorpay.isEnabled = !show
        btnPayWithRazorpay.text = if (show) "Processing..." else "Pay with Razorpay"
    }

    override fun onBackPressed() {
        Toast.makeText(this, "Payment cancelled", Toast.LENGTH_SHORT).show()
        super.onBackPressed()
    }
}
