package com.example.roadrescue

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.roadrescue.model.Vehicle
import com.example.roadrescue.utils.CloudinaryHelper
import com.example.roadrescue.utils.DatabaseHelper
import com.example.roadrescue.utils.FirebaseUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

class MyVehicleActivity : AppCompatActivity() {

    private lateinit var recyclerVehicles: RecyclerView
    private lateinit var emptyState: View
    private lateinit var loadingView: View
    private lateinit var fabAddVehicle: FloatingActionButton

    private val vehicles = mutableListOf<Vehicle>()
    private lateinit var adapter: VehicleAdapter

    private var selectedImageUri: Uri? = null
    private var editingVehicle: Vehicle? = null

    companion object {
        private const val PICK_IMAGE_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_vehicle)

        initializeViews()
        setupRecyclerView()
        setupClickListeners()
        loadVehicles()
    }

    private fun initializeViews() {
        recyclerVehicles = findViewById(R.id.recyclerVehicles)
        emptyState = findViewById(R.id.emptyState)
        loadingView = findViewById(R.id.loadingView)
        fabAddVehicle = findViewById(R.id.fabAddVehicle)
    }

    private fun setupRecyclerView() {
        adapter = VehicleAdapter(
            vehicles,
            onEdit = { vehicle -> showVehicleDialog(vehicle) },
            onDelete = { vehicle -> confirmDeleteVehicle(vehicle) }
        )
        recyclerVehicles.layoutManager = LinearLayoutManager(this)
        recyclerVehicles.adapter = adapter
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            onBackPressed()
        }

        fabAddVehicle.setOnClickListener {
            showVehicleDialog(null)
        }
    }

    private fun loadVehicles() {
        val userId = FirebaseUtils.currentUserId ?: return
        showLoading(true)

        DatabaseHelper.getUserVehicles(userId) { vehicleList ->
            showLoading(false)
            vehicles.clear()
            vehicles.addAll(vehicleList)
            adapter.notifyDataSetChanged()
            updateEmptyState()
        }
    }

    private fun showVehicleDialog(vehicle: Vehicle?) {
        editingVehicle = vehicle
        selectedImageUri = null

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_vehicle, null)
        
        val etMake = dialogView.findViewById<TextInputEditText>(R.id.etMake)
        val etModel = dialogView.findViewById<TextInputEditText>(R.id.etModel)
        val etYear = dialogView.findViewById<TextInputEditText>(R.id.etYear)
        val etLicensePlate = dialogView.findViewById<TextInputEditText>(R.id.etLicensePlate)
        val etColor = dialogView.findViewById<TextInputEditText>(R.id.etColor)
        val spinnerType = dialogView.findViewById<Spinner>(R.id.spinnerType)
        val ivVehicleImage = dialogView.findViewById<ImageView>(R.id.ivVehicleImage)

        // Setup spinner
        val types = arrayOf("Car", "Motorcycle", "Truck", "SUV", "Van")
        spinnerType.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, types)

        // Pre-fill if editing
        vehicle?.let {
            etMake.setText(it.make)
            etModel.setText(it.model)
            etYear.setText(it.year)
            etLicensePlate.setText(it.licensePlate)
            etColor.setText(it.color)
            spinnerType.setSelection(types.indexOf(it.type).coerceAtLeast(0))
            
            if (it.imageUrl.isNotEmpty()) {
                Glide.with(this).load(it.imageUrl).into(ivVehicleImage)
            }
        }

        ivVehicleImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (vehicle == null) "Add Vehicle" else "Edit Vehicle")
            .setView(dialogView)
            .setPositiveButton(if (vehicle == null) "Add" else "Update", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val make = etMake.text.toString().trim()
                val model = etModel.text.toString().trim()
                val year = etYear.text.toString().trim()
                val licensePlate = etLicensePlate.text.toString().trim()
                val color = etColor.text.toString().trim()
                val type = spinnerType.selectedItem.toString()

                if (make.isEmpty() || model.isEmpty() || licensePlate.isEmpty()) {
                    Toast.makeText(this, "Please fill required fields", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                dialog.dismiss()
                saveVehicle(vehicle, make, model, year, licensePlate, color, type)
            }
        }

        dialog.show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            selectedImageUri = data?.data
        }
    }

    private fun saveVehicle(
        existingVehicle: Vehicle?,
        make: String,
        model: String,
        year: String,
        licensePlate: String,
        color: String,
        type: String
    ) {
        val userId = FirebaseUtils.currentUserId ?: return
        showLoading(true)

        if (selectedImageUri != null) {
            uploadImageAndSaveVehicle(existingVehicle, userId, make, model, year, licensePlate, color, type)
        } else {
            saveVehicleToDatabase(existingVehicle, userId, make, model, year, licensePlate, color, type, 
                existingVehicle?.imageUrl ?: "")
        }
    }

    private fun uploadImageAndSaveVehicle(
        existingVehicle: Vehicle?,
        userId: String,
        make: String,
        model: String,
        year: String,
        licensePlate: String,
        color: String,
        type: String
    ) {
        selectedImageUri?.let { uri ->
            // Using Cloudinary instead of Firebase Storage
            CloudinaryHelper.uploadVehicleImage(
                context = this,
                imageUri = uri,
                onSuccess = { imageUrl ->
                    saveVehicleToDatabase(existingVehicle, userId, make, model, year, licensePlate, 
                        color, type, imageUrl)
                },
                onError = { error ->
                    showLoading(false)
                    Toast.makeText(this, "Failed to upload image: $error", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun saveVehicleToDatabase(
        existingVehicle: Vehicle?,
        userId: String,
        make: String,
        model: String,
        year: String,
        licensePlate: String,
        color: String,
        type: String,
        imageUrl: String
    ) {
        val vehicle = Vehicle(
            vehicleId = existingVehicle?.vehicleId ?: "",
            userId = userId,
            make = make,
            model = model,
            year = year,
            licensePlate = licensePlate,
            color = color,
            type = type,
            imageUrl = imageUrl,
            createdAt = existingVehicle?.createdAt ?: System.currentTimeMillis()
        )

        if (existingVehicle != null) {
            // Update existing
            FirebaseUtils.vehiclesRef.child(existingVehicle.vehicleId).setValue(vehicle)
                .addOnCompleteListener { task ->
                    showLoading(false)
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Vehicle updated", Toast.LENGTH_SHORT).show()
                        loadVehicles()
                    } else {
                        Toast.makeText(this, "Failed to update vehicle", Toast.LENGTH_SHORT).show()
                    }
                }
        } else {
            // Create new
            DatabaseHelper.saveVehicle(vehicle) { success, error ->
                showLoading(false)
                if (success) {
                    Toast.makeText(this, "Vehicle added", Toast.LENGTH_SHORT).show()
                    loadVehicles()
                } else {
                    Toast.makeText(this, "Failed to add vehicle: $error", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun confirmDeleteVehicle(vehicle: Vehicle) {
        AlertDialog.Builder(this)
            .setTitle("Delete Vehicle")
            .setMessage("Are you sure you want to delete ${vehicle.make} ${vehicle.model}?")
            .setPositiveButton("Delete") { _, _ ->
                deleteVehicle(vehicle)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteVehicle(vehicle: Vehicle) {
        showLoading(true)
        DatabaseHelper.deleteVehicle(vehicle.vehicleId) { success, error ->
            showLoading(false)
            if (success) {
                Toast.makeText(this, "Vehicle deleted", Toast.LENGTH_SHORT).show()
                loadVehicles()
            } else {
                Toast.makeText(this, "Failed to delete: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showLoading(show: Boolean) {
        loadingView.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun updateEmptyState() {
        if (vehicles.isEmpty()) {
            recyclerVehicles.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerVehicles.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
        }
    }

    private inner class VehicleAdapter(
        private val items: List<Vehicle>,
        private val onEdit: (Vehicle) -> Unit,
        private val onDelete: (Vehicle) -> Unit
    ) : RecyclerView.Adapter<VehicleAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_vehicle, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount() = items.size

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val ivVehicle: ImageView = itemView.findViewById(R.id.ivVehicle)
            private val tvMakeModel: TextView = itemView.findViewById(R.id.tvMakeModel)
            private val tvDetails: TextView = itemView.findViewById(R.id.tvDetails)
            private val tvLicensePlate: TextView = itemView.findViewById(R.id.tvLicensePlate)
            private val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
            private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)

            fun bind(vehicle: Vehicle) {
                tvMakeModel.text = "${vehicle.make} ${vehicle.model}"
                tvDetails.text = "${vehicle.type} • ${vehicle.year} • ${vehicle.color}"
                tvLicensePlate.text = vehicle.licensePlate

                if (vehicle.imageUrl.isNotEmpty()) {
                    Glide.with(itemView.context)
                        .load(vehicle.imageUrl)
                        .placeholder(R.drawable.car)
                        .into(ivVehicle)
                } else {
                    ivVehicle.setImageResource(R.drawable.car)
                }

                btnEdit.setOnClickListener { onEdit(vehicle) }
                btnDelete.setOnClickListener { onDelete(vehicle) }
            }
        }
    }
}
