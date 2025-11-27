package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.roadrescue.model.Notification
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.chip.Chip

class FeedbackActivity : AppCompatActivity() {

    private lateinit var ratingBar: RatingBar
    private lateinit var etReview: EditText
    private lateinit var btnSubmitReview: Button
    private val selectedChips = mutableListOf<Chip>()

    private var bookingId: String = ""
    private var providerId: String = ""
    private var rating: Float = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_feedback)

        bookingId = intent.getStringExtra("BOOKING_ID") ?: ""
        providerId = intent.getStringExtra("PROVIDER_ID") ?: ""

        initializeViews()
        setupClickListeners()
    }

    private fun initializeViews() {
        ratingBar = findViewById(R.id.ratingBar)
        etReview = findViewById(R.id.etComments)
        btnSubmitReview = findViewById(R.id.btnSubmitReview)
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        ratingBar.setOnRatingBarChangeListener { _, rating, _ ->
            this.rating = rating
            updateRatingDescription(rating)
        }

        btnSubmitReview.setOnClickListener {
            submitFeedback()
        }

        // Setup quick feedback chips
        setupChips()
    }

    private fun setupChips() {
        val chipIds = listOf(
            R.id.chipProfessional,
            R.id.chipOnTime,
            R.id.chipFriendly,
            R.id.chipFairPrice,
            R.id.chipQuickService,
            R.id.chipHelpful
        )

        chipIds.forEach { chipId ->
            val chip = findViewById<Chip>(chipId)
            chip.setOnCheckedChangeListener { buttonView, isChecked ->
                if (isChecked) {
                    selectedChips.add(buttonView as Chip)
                } else {
                    selectedChips.remove(buttonView as Chip)
                }
            }
        }
    }

    private fun updateRatingDescription(rating: Float) {
        val description = when (rating.toInt()) {
            5 -> "Excellent (5 stars)"
            4 -> "Good (4 stars)"
            3 -> "Average (3 stars)"
            2 -> "Below Average (2 stars)"
            1 -> "Poor (1 star)"
            else -> "No rating"
        }
        findViewById<TextView>(R.id.tvRatingDescription).text = description
    }

    private fun submitFeedback() {
        if (rating == 0f) {
            Toast.makeText(this, "Please provide a rating", Toast.LENGTH_SHORT).show()
            return
        }

        val review = etReview.text.toString().trim()
        val tags = getSelectedChips()

        showLoading(true)
        saveFeedback(review, tags)
    }

    private fun getSelectedChips(): List<String> {
        return selectedChips.map { it.text.toString() }
    }

    private fun saveFeedback(review: String, tags: List<String>) {
        val userId = FirebaseUtils.currentUserId ?: return

        val feedback = hashMapOf(
            "feedbackId" to FirebaseUtils.feedbackRef.push().key,
            "userId" to userId,
            "bookingId" to bookingId,
            "providerId" to providerId,
            "rating" to rating,
            "review" to review,
            "tags" to tags,
            "createdAt" to System.currentTimeMillis()
        )

        val feedbackId = feedback["feedbackId"] as String

        FirebaseUtils.feedbackRef.child(feedbackId).setValue(feedback)
            .addOnCompleteListener { task ->
                showLoading(false)
                if (task.isSuccessful) {
                    // Update booking with feedback
                    if (bookingId.isNotEmpty()) {
                        FirebaseUtils.bookingsRef.child(bookingId)
                            .child("feedbackId").setValue(feedbackId)
                    }

                    // Create thank you notification
                    val notification = Notification(
                        userId = userId,
                        title = "Thank You!",
                        message = "Thanks for your feedback. Your rating helps us improve our services.",
                        type = "system",
                        createdAt = System.currentTimeMillis()
                    )
                    DatabaseHelper.createNotification(notification) { _, _ -> }

                    Toast.makeText(this, "Feedback submitted successfully!", Toast.LENGTH_SHORT).show()
                    navigateToHome()
                } else {
                    Toast.makeText(this, "Failed to submit feedback", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        startActivity(intent)
        finish()
    }

    private fun showLoading(show: Boolean) {
        btnSubmitReview.isEnabled = !show
        btnSubmitReview.text = if (show) "Submitting..." else "Submit Review"
    }
}
