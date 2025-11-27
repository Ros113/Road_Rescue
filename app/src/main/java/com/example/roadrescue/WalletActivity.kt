package com.example.roadrescue

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.roadrescue.model.Transaction
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class WalletActivity : AppCompatActivity(), PaymentResultListener {

    private lateinit var tvBalance: TextView
    private lateinit var recyclerTransactions: RecyclerView
    private lateinit var emptyState: View
    private lateinit var loadingView: View

    private val transactions = mutableListOf<Transaction>()
    private lateinit var adapter: TransactionAdapter

    private var currentBalance: Double = 0.0
    private var pendingAddAmount: Double = 0.0

    private val razorpayApiKey = "rzp_test_Rk1ajrTJ4diWEv"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wallet)

        initializeViews()
        setupRecyclerView()
        setupClickListeners()
        loadWalletData()
    }

    private fun initializeViews() {
        tvBalance = findViewById(R.id.tvBalance)
        recyclerTransactions = findViewById(R.id.recyclerTransactions)
        emptyState = findViewById(R.id.emptyState)
        loadingView = findViewById(R.id.loadingView)
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(transactions)
        recyclerTransactions.layoutManager = LinearLayoutManager(this)
        recyclerTransactions.adapter = adapter
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        findViewById<Button>(R.id.btnAddMoney).setOnClickListener {
            showAddMoneyDialog()
        }

        findViewById<Button>(R.id.btnAddPaymentMethod).setOnClickListener {
            Toast.makeText(this, "Payment methods managed through Razorpay", Toast.LENGTH_SHORT).show()
        }

        findViewById<TextView>(R.id.tvViewAll).setOnClickListener {
            // Already showing all transactions
            Toast.makeText(this, "Showing all transactions", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadWalletData() {
        val userId = FirebaseUtils.currentUserId ?: return
        showLoading(true)

        // Load balance
        DatabaseHelper.getWalletBalance(userId) { balance ->
            currentBalance = balance
            tvBalance.text = "₹${String.format("%.2f", balance)}"
        }

        // Load transactions
        FirebaseUtils.transactionsRef.orderByChild("userId").equalTo(userId)
            .addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
                override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                    showLoading(false)
                    transactions.clear()
                    for (child in snapshot.children) {
                        val transaction = child.getValue(Transaction::class.java)
                        transaction?.let { transactions.add(it) }
                    }
                    transactions.sortByDescending { it.createdAt }
                    adapter.notifyDataSetChanged()
                    updateEmptyState()
                }

                override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                    showLoading(false)
                    Toast.makeText(this@WalletActivity, "Failed to load transactions", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun showAddMoneyDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_money, null)
        val etAmount = dialogView.findViewById<EditText>(R.id.etAmount)

        AlertDialog.Builder(this)
            .setTitle("Add Money to Wallet")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val amountStr = etAmount.text.toString()
                if (amountStr.isNotEmpty()) {
                    val amount = amountStr.toDoubleOrNull()
                    if (amount != null && amount >= 100) {
                        pendingAddAmount = amount
                        startRazorpayPayment(amount)
                    } else {
                        Toast.makeText(this, "Minimum amount is ₹100", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startRazorpayPayment(amount: Double) {
        val checkout = Checkout()
        checkout.setKeyID(razorpayApiKey)

        try {
            val options = JSONObject()
            options.put("name", "Road Rescue")
            options.put("description", "Add money to wallet")
            options.put("currency", "INR")
            options.put("amount", (amount * 100).toInt())

            val prefill = JSONObject()
            FirebaseUtils.auth.currentUser?.let { user ->
                prefill.put("email", user.email ?: "")
            }
            options.put("prefill", prefill)

            val theme = JSONObject()
            theme.put("color", "#FF5722")
            options.put("theme", theme)

            checkout.open(this, options)

        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        val userId = FirebaseUtils.currentUserId ?: return

        // Update wallet balance
        DatabaseHelper.updateWalletBalance(userId, pendingAddAmount) { success, error ->
            if (success) {
                currentBalance += pendingAddAmount
                tvBalance.text = "₹${String.format("%.2f", currentBalance)}"

                // Create transaction record
                val transaction = Transaction(
                    userId = userId,
                    type = "credit",
                    amount = pendingAddAmount,
                    description = "Added to wallet",
                    paymentMethod = "Razorpay",
                    status = "completed",
                    createdAt = System.currentTimeMillis()
                )
                DatabaseHelper.createTransaction(transaction) { _, _ ->
                    loadWalletData()
                }

                Toast.makeText(this, "₹${pendingAddAmount.toInt()} added to wallet!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Failed to update balance: $error", Toast.LENGTH_SHORT).show()
            }
        }
        pendingAddAmount = 0.0
    }

    override fun onPaymentError(code: Int, response: String?) {
        Toast.makeText(this, "Payment failed: $response", Toast.LENGTH_SHORT).show()
        pendingAddAmount = 0.0
    }

    private fun showLoading(show: Boolean) {
        loadingView.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun updateEmptyState() {
        if (transactions.isEmpty()) {
            recyclerTransactions.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerTransactions.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
        }
    }

    private inner class TransactionAdapter(private val items: List<Transaction>) :
        RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount() = items.size

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val text1: TextView = itemView.findViewById(android.R.id.text1)
            private val text2: TextView = itemView.findViewById(android.R.id.text2)

            fun bind(transaction: Transaction) {
                val prefix = if (transaction.type == "credit") "+" else "-"
                val color = if (transaction.type == "credit") 
                    android.graphics.Color.parseColor("#4CAF50") 
                else 
                    android.graphics.Color.parseColor("#F44336")

                text1.text = "$prefix₹${transaction.amount.toInt()} - ${transaction.description}"
                text1.setTextColor(color)

                val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                text2.text = dateFormat.format(Date(transaction.createdAt))
            }
        }
    }
}
