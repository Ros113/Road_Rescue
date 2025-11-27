package com.example.roadrescue

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.roadrescue.model.Notification
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import java.text.SimpleDateFormat
import java.util.*

class NotificationActivity : AppCompatActivity() {

    private lateinit var recyclerNotifications: RecyclerView
    private lateinit var emptyState: View
    private lateinit var loadingView: View

    private val notifications = mutableListOf<Notification>()
    private lateinit var adapter: NotificationAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notification)

        initializeViews()
        setupRecyclerView()
        setupClickListeners()
        loadNotifications()
    }

    private fun initializeViews() {
        recyclerNotifications = findViewById(R.id.recyclerNotifications)
        emptyState = findViewById(R.id.emptyState)
        loadingView = findViewById(R.id.loadingView)
    }

    private fun setupRecyclerView() {
        adapter = NotificationAdapter(notifications) { notification ->
            markAsRead(notification)
        }
        recyclerNotifications.layoutManager = LinearLayoutManager(this)
        recyclerNotifications.adapter = adapter
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        findViewById<ImageView>(R.id.btnClearAll).setOnClickListener {
            clearAllNotifications()
        }
    }

    private fun loadNotifications() {
        val userId = FirebaseUtils.currentUserId ?: return
        showLoading(true)

        DatabaseHelper.getNotifications(userId) { notificationList ->
            showLoading(false)
            notifications.clear()
            notifications.addAll(notificationList)
            adapter.notifyDataSetChanged()
            updateEmptyState()
        }
    }

    private fun markAsRead(notification: Notification) {
        if (!notification.isRead) {
            DatabaseHelper.markNotificationRead(notification.notificationId) { success, _ ->
                if (success) {
                    val index = notifications.indexOfFirst { it.notificationId == notification.notificationId }
                    if (index != -1) {
                        notifications[index] = notification.copy(isRead = true)
                        adapter.notifyItemChanged(index)
                    }
                }
            }
        }
    }

    private fun clearAllNotifications() {
        val userId = FirebaseUtils.currentUserId ?: return

        FirebaseUtils.notificationsRef.orderByChild("userId").equalTo(userId)
            .addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                    for (child in snapshot.children) {
                        child.ref.removeValue()
                    }
                    notifications.clear()
                    adapter.notifyDataSetChanged()
                    updateEmptyState()
                    Toast.makeText(this@NotificationActivity, "All notifications cleared", Toast.LENGTH_SHORT).show()
                }

                override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                    Toast.makeText(this@NotificationActivity, "Failed to clear notifications", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun showLoading(show: Boolean) {
        loadingView.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun updateEmptyState() {
        if (notifications.isEmpty()) {
            recyclerNotifications.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerNotifications.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
        }
    }

    private inner class NotificationAdapter(
        private val items: List<Notification>,
        private val onItemClick: (Notification) -> Unit
    ) : RecyclerView.Adapter<NotificationAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_notification, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount() = items.size

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val ivIcon: ImageView = itemView.findViewById(R.id.ivIcon)
            private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
            private val tvMessage: TextView = itemView.findViewById(R.id.tvMessage)
            private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
            private val unreadIndicator: View = itemView.findViewById(R.id.unreadIndicator)

            fun bind(notification: Notification) {
                tvTitle.text = notification.title
                tvMessage.text = notification.message
                tvTime.text = getTimeAgo(notification.createdAt)

                // Set icon based on type
                val iconRes = when (notification.type) {
                    "booking" -> R.drawable.ic_booking
                    "payment" -> R.drawable.payment
                    else -> R.drawable.ic_notification
                }
                ivIcon.setImageResource(iconRes)

                // Show/hide unread indicator
                unreadIndicator.visibility = if (notification.isRead) View.GONE else View.VISIBLE

                // Set background for unread
                itemView.alpha = if (notification.isRead) 0.7f else 1.0f

                itemView.setOnClickListener {
                    onItemClick(notification)
                }
            }

            private fun getTimeAgo(timestamp: Long): String {
                val now = System.currentTimeMillis()
                val diff = now - timestamp

                return when {
                    diff < 60 * 1000 -> "Just now"
                    diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)} min ago"
                    diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)} hours ago"
                    diff < 7 * 24 * 60 * 60 * 1000 -> "${diff / (24 * 60 * 60 * 1000)} days ago"
                    else -> {
                        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                        sdf.format(Date(timestamp))
                    }
                }
            }
        }
    }
}
