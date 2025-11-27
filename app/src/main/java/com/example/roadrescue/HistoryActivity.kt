package com.example.roadrescue

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.roadrescue.model.Booking
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout

class HistoryActivity : AppCompatActivity() {

    private lateinit var recyclerHistory: RecyclerView
    private lateinit var emptyState: View
    private lateinit var tabLayout: TabLayout
    private lateinit var loadingView: View

    private val allBookings = mutableListOf<Booking>()
    private var filteredBookings = mutableListOf<Booking>()
    private lateinit var adapter: BookingAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        // Check if user is logged in
        if (FirebaseUtils.currentUserId == null) {
            finish()
            return
        }

        initializeViews()
        setupRecyclerView()
        setupTabLayout()
        loadBookings()
    }

    private fun initializeViews() {
        recyclerHistory = findViewById(R.id.recyclerHistory)
        emptyState = findViewById(R.id.emptyState)
        tabLayout = findViewById(R.id.tabLayout)
        loadingView = findViewById(R.id.loadingView)

        // Back button
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }
    }

    private fun setupRecyclerView() {
        adapter = BookingAdapter(filteredBookings) { booking ->
            // Handle item click - show booking details
            showBookingDetails(booking)
        }
        recyclerHistory.layoutManager = LinearLayoutManager(this)
        recyclerHistory.adapter = adapter
    }

    private fun setupTabLayout() {
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                filterBookings(tab?.position ?: 0)
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun loadBookings() {
        showLoading(true)

        val userId = FirebaseUtils.currentUserId ?: return

        DatabaseHelper.getUserBookings(userId) { bookingList ->
            showLoading(false)

            allBookings.clear()
            allBookings.addAll(bookingList)

            // Apply current filter
            filterBookings(tabLayout.selectedTabPosition)
        }
    }

    private fun filterBookings(filterPosition: Int) {
        filteredBookings.clear()

        when (filterPosition) {
            0 -> filteredBookings.addAll(allBookings) // All
            1 -> filteredBookings.addAll(allBookings.filter { it.status == "completed" }) // Completed
            2 -> filteredBookings.addAll(allBookings.filter { it.status == "cancelled" }) // Cancelled
            3 -> filteredBookings.addAll(allBookings.filter { it.status == "in_progress" }) // In Progress
            4 -> filteredBookings.addAll(allBookings.filter { it.status == "pending" }) // Pending
        }

        // Sort by creation time (newest first)
        filteredBookings.sortByDescending { it.createdAt }

        adapter.updateBookings(filteredBookings)
        updateEmptyState()
    }

    private fun updateEmptyState() {
        if (filteredBookings.isEmpty()) {
            recyclerHistory.visibility = View.GONE
            emptyState.visibility = View.VISIBLE

            // Update empty state message based on filter
            val emptyText = findViewById<TextView>(R.id.emptyText)
            val emptySubtext = findViewById<TextView>(R.id.emptySubtext)

            when (tabLayout.selectedTabPosition) {
                0 -> {
                    emptyText.text = "No Bookings Found"
                    emptySubtext.text = "You haven't made any service bookings yet."
                }
                1 -> {
                    emptyText.text = "No Completed Services"
                    emptySubtext.text = "You don't have any completed services yet."
                }
                2 -> {
                    emptyText.text = "No Cancelled Bookings"
                    emptySubtext.text = "You haven't cancelled any bookings."
                }
                3 -> {
                    emptyText.text = "No Services in Progress"
                    emptySubtext.text = "You don't have any ongoing services."
                }
                4 -> {
                    emptyText.text = "No Pending Bookings"
                    emptySubtext.text = "You don't have any pending service requests."
                }
            }
        } else {
            recyclerHistory.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
        }
    }

    private fun showLoading(show: Boolean) {
        loadingView.visibility = if (show) View.VISIBLE else View.GONE
        recyclerHistory.visibility = if (show) View.GONE else View.VISIBLE
        if (show) emptyState.visibility = View.GONE
    }

    private fun showBookingDetails(booking: Booking) {
        // You can implement a dialog or new activity for booking details
        Toast.makeText(
            this,
            "Booking Details: ${booking.serviceType} - ${booking.status.replace("_", " ").replaceFirstChar { it.uppercase() }}",
            Toast.LENGTH_SHORT
        ).show()

        // TODO: Implement booking details dialog/activity
    }

    // ADD THIS METHOD - Handle Book Service button click
    fun onBookServiceClick(view: View) {
        val intent = Intent(this, ServicesActivity::class.java)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when returning to this activity
        loadBookings()
    }

    private inner class BookingAdapter(
        private var bookings: List<Booking>,
        private val onItemClick: (Booking) -> Unit
    ) : RecyclerView.Adapter<BookingAdapter.BookingViewHolder>() {

        fun updateBookings(newBookings: List<Booking>) {
            this.bookings = newBookings
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookingViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_history, parent, false)
            return BookingViewHolder(view)
        }

        override fun onBindViewHolder(holder: BookingViewHolder, position: Int) {
            holder.bind(bookings[position])
        }

        override fun getItemCount(): Int = bookings.size

        inner class BookingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvServiceType: TextView = itemView.findViewById(R.id.tvServiceType)
            private val tvServiceId: TextView = itemView.findViewById(R.id.tvServiceId)
            private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
            private val tvDateTime: TextView = itemView.findViewById(R.id.tvDateTime)
            private val tvProvider: TextView = itemView.findViewById(R.id.tvProvider)
            private val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
            private val btnViewDetails: MaterialButton = itemView.findViewById(R.id.btnViewDetails)

            fun bind(booking: Booking) {
                tvServiceType.text = booking.serviceType
                tvServiceId.text = "ID: #${booking.bookingId.take(8).uppercase()}"
                tvStatus.text = formatStatus(booking.status)
                tvDateTime.text = "${booking.date} • ${booking.time}"
                tvProvider.text = booking.serviceProviderName.ifEmpty { "Not assigned" }
                tvAmount.text = "₹${booking.amount}"

                // Set status background and text color
                setStatusStyle(booking.status)

                // Handle click events
                btnViewDetails.setOnClickListener {
                    onItemClick(booking)
                }

                itemView.setOnClickListener {
                    onItemClick(booking)
                }
            }

            private fun formatStatus(status: String): String {
                return status.replace("_", " ").replaceFirstChar { it.uppercase() }
            }

            private fun setStatusStyle(status: String) {
                val backgroundRes = when (status) {
                    "completed" -> R.drawable.bg_status_completed
                    "cancelled" -> R.drawable.bg_status_cancelled
                    "in_progress" -> R.drawable.bg_status_in_progress
                    "pending" -> R.drawable.bg_status_pending
                    else -> R.drawable.bg_status_pending
                }

                val textColorRes = when (status) {
                    "completed" -> android.R.color.white
                    "cancelled" -> android.R.color.white
                    "in_progress" -> android.R.color.black
                    "pending" -> android.R.color.black
                    else -> android.R.color.black
                }

                tvStatus.setBackgroundResource(backgroundRes)
                tvStatus.setTextColor(itemView.context.getColor(textColorRes))
            }
        }
    }
}