package com.example.roadrescue.utils

import android.content.Context
import android.net.Uri
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback

object CloudinaryHelper {
    
    private var isInitialized = false
    
    // TODO: Replace with your Cloudinary credentials from https://cloudinary.com/console
    private const val CLOUD_NAME = "dccsftxjr"
    private const val API_KEY = "375959156972532"
    private const val API_SECRET = "kYs_Um8ciW7dEb3okdiKTom3Kk4"
    
    fun init(context: Context) {
        if (isInitialized) return
        
        try {
            val config = mapOf(
                "cloud_name" to CLOUD_NAME,
                "api_key" to API_KEY,
                "api_secret" to API_SECRET,
                "secure" to true
            )
            MediaManager.init(context, config)
            isInitialized = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun uploadImage(
        context: Context,
        imageUri: Uri,
        folder: String = "road_rescue",
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
        onProgress: ((Int) -> Unit)? = null
    ) {
        if (!isInitialized) {
            init(context)
        }
        
        MediaManager.get().upload(imageUri)
            .option("folder", folder)
            .option("resource_type", "image")
            .callback(object : UploadCallback {
                override fun onStart(requestId: String?) {}
                
                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {
                    val progress = ((bytes.toDouble() / totalBytes) * 100).toInt()
                    onProgress?.invoke(progress)
                }
                
                override fun onSuccess(requestId: String?, resultData: MutableMap<Any?, Any?>?) {
                    val imageUrl = resultData?.get("secure_url")?.toString() ?: ""
                    onSuccess(imageUrl)
                }
                
                override fun onError(requestId: String?, error: ErrorInfo?) {
                    onError(error?.description ?: "Upload failed")
                }
                
                override fun onReschedule(requestId: String?, error: ErrorInfo?) {
                    onError("Upload rescheduled: ${error?.description}")
                }
            })
            .dispatch()
    }
    
    fun uploadProfileImage(
        context: Context,
        imageUri: Uri,
        userId: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        uploadImage(
            context = context,
            imageUri = imageUri,
            folder = "road_rescue/profiles",
            onSuccess = onSuccess,
            onError = onError
        )
    }
    
    fun uploadVehicleImage(
        context: Context,
        imageUri: Uri,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        uploadImage(
            context = context,
            imageUri = imageUri,
            folder = "road_rescue/vehicles",
            onSuccess = onSuccess,
            onError = onError
        )
    }
    
    fun uploadFeedbackImage(
        context: Context,
        imageUri: Uri,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        uploadImage(
            context = context,
            imageUri = imageUri,
            folder = "road_rescue/feedback",
            onSuccess = onSuccess,
            onError = onError
        )
    }
}
