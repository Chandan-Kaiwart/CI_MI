package com.apc.smartinstallation.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.NavController
import androidx.navigation.Navigation
import com.apc.smartinstallation.R
import com.apc.smartinstallation.vm.MainViewModel
import com.bumptech.glide.Glide
import android.widget.LinearLayout
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Response
import com.android.volley.toolbox.Volley
import com.apc.smartinstallation.dataClasses.MeterReadingExceptionsRes
import com.apc.smartinstallation.dataClasses.MeterReadingUnitsRes
import com.apc.smartinstallation.dataClasses.UploadMeterReadingImageRes
import com.apc.smartinstallation.util.ImageUpload.VolleyMultipartRequest
import com.apc.smartinstallation.util.ProgressDia
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.lifecycle.MutableLiveData
import com.google.firebase.crashlytics.buildtools.reloc.org.apache.commons.io.output.ByteArrayOutputStream

class MRNFrag: Fragment() {
    private lateinit var mContext: Context
    private lateinit var navController: NavController
    private val vm: MainViewModel by activityViewModels()
    private lateinit var clickImage: ImageView
    private lateinit var showImage: TextView
    private lateinit var accIdText: TextView
    private lateinit var valueText: TextView
    private lateinit var submitButton: View
    private lateinit var pd: ProgressDia

    // Add these variables for the meter image views
    private lateinit var oMNIv: ImageView
    private lateinit var oMRIv: ImageView
    private lateinit var nMNIv: ImageView
    private lateinit var nMRIv: ImageView

    // OCR data holders
    private lateinit var ocrExps: MeterReadingExceptionsRes
    private lateinit var ocrUnits: MeterReadingUnitsRes

    override fun onAttach(context: Context) {
        super.onAttach(context)
        mContext = context
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.mrn_frag, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        navController = Navigation.findNavController(view)

        // Initialize views
        clickImage = view.findViewById(R.id.clickImage)
        showImage = view.findViewById(R.id.showImage)
        accIdText = view.findViewById(R.id.accIdText)
        valueText = view.findViewById(R.id.value)
        submitButton = view.findViewById(R.id.subBT)

        // Initialize meter image views
        oMNIv = view.findViewById(R.id.oMNIv)
        oMRIv = view.findViewById(R.id.oMRIv)
        nMNIv = view.findViewById(R.id.nMNIv)
        nMRIv = view.findViewById(R.id.nMRIv)

        // Set proper scale types for ImageViews
        clickImage.scaleType = ImageView.ScaleType.FIT_CENTER
        oMNIv.scaleType = ImageView.ScaleType.FIT_CENTER
        oMRIv.scaleType = ImageView.ScaleType.FIT_CENTER
        nMNIv.scaleType = ImageView.ScaleType.FIT_CENTER
        nMRIv.scaleType = ImageView.ScaleType.FIT_CENTER

        val oMNTv = view.findViewById<TextView>(R.id.oMNTv)
        val oMRTv = view.findViewById<TextView>(R.id.oMRTv)
        val nMNTv = view.findViewById<TextView>(R.id.nMNTv)
        val nMRTv = view.findViewById<TextView>(R.id.nMRTv)

        val oMNLayout = view.findViewById<LinearLayout>(R.id.oMNLayout)
        val oMRLayout = view.findViewById<LinearLayout>(R.id.oMRLayout)
        val nMNLayout = view.findViewById<LinearLayout>(R.id.nMNLayout)
        val nMRLayout = view.findViewById<LinearLayout>(R.id.nMRLayout)

        vm.consumer.observe(viewLifecycleOwner) { consumer ->
            consumer?.let {
                accIdText.text = it.acct_id.toString()  // Update account ID text
            }
        }

        // Initialize progress dialog and OCR data
        pd = ProgressDia()
        ocrUnits = MeterReadingUnitsRes()
        ocrExps = MeterReadingExceptionsRes()

        // Fetch OCR exceptions and units
        fetchMeterReadingExceptions(mContext)
        fetchMeterReadingUnits(mContext)

        // Set click listeners for MRN image capture
        clickImage.setOnClickListener {
            vm.currentCaptureType = 0 // 0 for MRN image (only upload)
            navController.navigate(R.id.action_mnrFrag_to_captureImageFragment)
        }

        showImage.setOnClickListener {
            vm.currentCaptureType = 0 // 0 for MRN image (only upload)
            navController.navigate(R.id.action_mnrFrag_to_captureImageFragment)
        }

        // Set click listeners for other images (validate + upload)
        oMNTv.setOnClickListener {
            vm.currentCaptureType = 1 // 1 for old meter number (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        oMNIv.setOnClickListener {
            vm.currentCaptureType = 1 // 1 for old meter number (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        oMRTv.setOnClickListener {
            vm.currentCaptureType = 2 // 2 for old meter reading (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        oMRIv.setOnClickListener {
            vm.currentCaptureType = 2 // 2 for old meter reading (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        nMNTv.setOnClickListener {
            vm.currentCaptureType = 3 // 3 for new meter number (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        nMNIv.setOnClickListener {
            vm.currentCaptureType = 3 // 3 for new meter number (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        nMRTv.setOnClickListener {
            vm.currentCaptureType = 4 // 4 for new meter reading (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        nMRIv.setOnClickListener {
            vm.currentCaptureType = 4 // 4 for new meter reading (validate + upload)
            navController.navigate(R.id.action_mnrFrag_to_captureTextFragment)
        }

        // Observe captured images
        vm.mrnImage.observe(viewLifecycleOwner) { bitmap ->
            bitmap?.let {
                setImageWithProperScaling(clickImage, bitmap)
                showImage.text = "Image captured"
                showImage.visibility = View.VISIBLE
            }
        }

        vm.oldMeterNumberImage.observe(viewLifecycleOwner) { bitmap ->
            bitmap?.let {
                setImageWithProperScaling(oMNIv, bitmap)
                oMNLayout.orientation = LinearLayout.VERTICAL
            }
        }

        vm.oldMeterReadingImage.observe(viewLifecycleOwner) { bitmap ->
            bitmap?.let {
                setImageWithProperScaling(oMRIv, bitmap)
                oMRLayout.orientation = LinearLayout.VERTICAL
            }
        }

        vm.newMeterNumberImage.observe(viewLifecycleOwner) { bitmap ->
            bitmap?.let {
                setImageWithProperScaling(nMNIv, bitmap)
                nMNLayout.orientation = LinearLayout.VERTICAL
            }
        }

        vm.newMeterReadingImage.observe(viewLifecycleOwner) { bitmap ->
            bitmap?.let {
                setImageWithProperScaling(nMRIv, bitmap)
                nMRLayout.orientation = LinearLayout.VERTICAL
            }
        }

        // Submit button click handler
        submitButton.setOnClickListener {
            validateAndSubmitData()
        }
    }

    private fun setImageWithProperScaling(imageView: ImageView, bitmap: Bitmap) {
        imageView.setImageBitmap(bitmap)
        imageView.scaleType = ImageView.ScaleType.FIT_CENTER
    }

    // Add these improvements to your MRNFrag.kt

    private fun validateAndSubmitData() {
        // Check if MRN image is captured
        if (vm.mrnImage.value == null) {
            Toast.makeText(mContext, "Please capture MRN image", Toast.LENGTH_SHORT).show()
            return
        }

        // Check if at least one meter image is captured
        if (vm.oldMeterNumberImage.value == null && vm.oldMeterReadingImage.value == null &&
            vm.newMeterNumberImage.value == null && vm.newMeterReadingImage.value == null) {
            Toast.makeText(mContext, "Please capture at least one meter image", Toast.LENGTH_SHORT).show()
            return
        }

        pd.show(childFragmentManager, "upload_progress")

        // Create upload queue with MRN first, then others
        val uploadQueue = mutableListOf<Pair<Bitmap, Int>>().apply {
            vm.mrnImage.value?.let { add(it to 0) }
            vm.oldMeterNumberImage.value?.let { add(it to 1) }
            vm.oldMeterReadingImage.value?.let { add(it to 2) }
            vm.newMeterNumberImage.value?.let { add(it to 3) }
            vm.newMeterReadingImage.value?.let { add(it to 4) }
        }

        processUploadQueue(uploadQueue)
    }

    private var retryCount = 0

    private fun processUploadQueue(queue: MutableList<Pair<Bitmap, Int>>) {
        if (queue.isEmpty()) {
            pd.dismiss()
            Toast.makeText(mContext, "All uploads completed successfully!", Toast.LENGTH_SHORT).show()
            navController.navigate(R.id.action_mnrFrag_to_aiEnginOutput)
            return
        }

        val (bitmap, type) = queue.removeAt(0)
        updateProgressMessage(type)

        val uploadFunction = if (type == 0) ::uploadImageOnly else ::validateAndUploadImage

        uploadFunction(bitmap, type) { success ->
            if (success) {
                retryCount = 0 // Reset retry counter on success
                processUploadQueue(queue)
            } else {
                handleUploadFailure(queue, bitmap, type)
            }
        }
    }

    private fun updateProgressMessage(type: Int) {
        val message = when (type) {
            0 -> "Uploading MRN image..."
            1 -> "Uploading old meter number..."
            2 -> "Uploading old meter reading..."
            3 -> "Uploading new meter number..."
            4 -> "Uploading new meter reading..."
            else -> "Uploading image..."
        }
        Toast.makeText(mContext, message, Toast.LENGTH_SHORT).show()
    }

    private fun handleUploadFailure(queue: MutableList<Pair<Bitmap, Int>>, bitmap: Bitmap, type: Int) {
        if (retryCount++ < MAX_RETRIES) {
            val delayMs = RETRY_DELAY_MS * retryCount
            Toast.makeText(mContext, "Retrying upload (attempt ${retryCount}/$MAX_RETRIES)...", Toast.LENGTH_SHORT).show()
            Handler(Looper.getMainLooper()).postDelayed({
                queue.add(0, bitmap to type)
                processUploadQueue(queue)
            }, delayMs)
        } else {
            pd.dismiss()
            Toast.makeText(
                mContext,
                "Upload failed after $MAX_RETRIES attempts. Please try again later.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        private const val MAX_RETRIES = 3
        private const val RETRY_DELAY_MS = 5000L // 5 seconds
    }

    private fun uploadImageOnly(bitmap: Bitmap, type: Int, callback: (Boolean) -> Unit) {
        val url = "https://api.png-suvidha.in/api/meter-reading/upload"
        val unit = 10

        val request = object : VolleyMultipartRequest(
            Method.POST, url,
            Response.Listener { response ->
                try {
                    val result = String(response.data)
                    Log.d("MRN_UPLOAD", "MRN Image uploaded successfully: $result")

                    // Add these lines to handle MRN text
                    val uploadResult = Gson().fromJson(result, UploadMeterReadingImageRes::class.java)
                    vm.mrnText.value = uploadResult.mrn_text ?: ""
                    Log.d("MRN_TEXT", "MRN Text from API: ${uploadResult.mrn_text}")

                    callback(true)
                } catch (e: Exception) {
                    Log.e("MRN_UPLOAD", "Error processing response: ${e.message}")
                    callback(false)
                }
            },
            Response.ErrorListener { error ->
                Log.e("MRN_UPLOAD", "Error uploading MRN image: ${error.message}")
                Log.e("MRN_UPLOAD", "Network response: ${error.networkResponse}")

                // Handle different error types
                val errorMessage = when {
                    error.networkResponse?.statusCode == 500 -> "Server error (500). Please try again later."
                    error.networkResponse?.statusCode == 401 -> "Authentication failed. Please check your credentials."
                    error.networkResponse?.statusCode == 403 -> "Access denied. Please check your permissions."
                    error.networkResponse == null -> "Network error. Please check your internet connection."
                    else -> "Upload failed with status code: ${error.networkResponse?.statusCode}"
                }

                Toast.makeText(mContext, errorMessage, Toast.LENGTH_LONG).show()
                callback(false)
            }) {

            override fun getHeaders(): Map<String, String> {
                return mapOf(
                    "Authorization" to "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJ1c2VybmFtZSI6ImpvaG5fZG9lIiwic3ViIjoxMCwiaWF0IjoxNzQ2MTI3MjMxLCJleHAiOjE3NDY2NDU2MzF9.Aht12k9e_DvNLBf-kxpCka5SmlxTNvxfxdd_KvLu0aQ",
                    "accept" to "*/*"
                )
            }

            override fun getParams(): Map<String, String> = mapOf(
                "reading_date_time" to getCurrentTimestamp(),
                "site_location" to (vm.ocrRes.value?.address?.takeIf { it.isNotBlank() } ?: "Patna Boring Road Feeder"),
                "ca_no" to (vm.consumer.value?.acct_id ?: "123456"),
                "image_path" to "type_$type",
                "meter_no" to "000000",
                "meter_reading" to "0000",
                "lat_long" to "${vm.ocrRes.value?.lat ?: 27.0},${vm.ocrRes.value?.lng ?: 77.0}",
                "address" to (vm.ocrRes.value?.address?.takeIf { it.isNotBlank() } ?: "Patna Boring Road Feeder"),
                "unit" to unit.toString(),
                "meter_reader" to (vm.consumer.value?.meter_reader_id ?: "9999"),
                "consumer" to (vm.consumer.value?.acct_id ?: "123456"),
                "mru" to "1",
                "exception" to "1",
                "location_type" to "1",
                "location" to "Test",
                "agency" to "1"
            )


            override fun getByteData(): Map<String, DataPart> {
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)  // compress to JPEG at 80% quality
                val byteArray = stream.toByteArray()

                return mapOf(
                    "file" to DataPart("img_type_${type}.jpg", byteArray)

                )
            }

        }

        request.retryPolicy = DefaultRetryPolicy(
            60000, // 60 seconds timeout
            2, // Retry twice
            DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        )
        Volley.newRequestQueue(mContext).add(request)
    }

    private fun validateAndUploadImage(bitmap: Bitmap, type: Int, callback: (Boolean) -> Unit) {
        val url = "https://api.png-suvidha.in/api/meter-reading/upload"
        val unit = 10
        val request = object : VolleyMultipartRequest(
            Method.POST, url,
            Response.Listener { response ->
                try {
                    val result = String(response.data)
                    Log.d("VALIDATE_UPLOAD", "Response for type $type: $result")

                    val uploadResult = Gson().fromJson(result, UploadMeterReadingImageRes::class.java)
                    // Handle MRN text if present in response
                    uploadResult.mrn_text?.let {
                        vm.mrnText.value = it
                        Log.d("MRN_TEXT", "MRN Text from API (Type $type): $it")
                    }
                    // Update ViewModel with OCR results
                    when (type) {
                        1 -> { // Old meter number
                            vm.oldMeterNumberMRN.value = uploadResult.mrn_text ?: "N/A"
                            vm.oldMeterNumberException.value = uploadResult.exception
                        }
                        2 -> { // Old meter reading
                            vm.oldMeterReadingMRN.value = uploadResult.mrn_text ?: "N/A"
                            vm.oldMeterReadingException.value = uploadResult.exception
                        }
                        3 -> { // New meter number
                            vm.newMeterNumberMRN.value = uploadResult.mrn_text ?: "N/A"
                            vm.newMeterNumberException.value = uploadResult.exception
                        }
                        4 -> { // New meter reading
                            vm.newMeterReadingMRN.value = uploadResult.mrn_text ?: "N/A"
                            vm.newMeterReadingException.value = uploadResult.exception
                        }
                    }

                    // Update the combined OCR result in ViewModel
                    updateCombinedOCRResult(uploadResult)

                    Log.d("VALIDATE_UPLOAD", "Image type $type processed successfully")
                    callback(true)

                } catch (e: Exception) {
                    Log.e("VALIDATE_UPLOAD", "Error parsing response for type $type: ${e.message}")
                    callback(false)
                }
            },
            Response.ErrorListener { error ->
                Log.e("VALIDATE_UPLOAD", "Error validating image type $type: ${error.message}")
                error.networkResponse?.data?.let {
                    val body = String(it, Charsets.UTF_8)
                    Log.e("VALIDATE_UPLOAD", "Error body for type $type: $body")
                }

                // Handle different error types
                val errorMessage = when {
                    error.networkResponse?.statusCode == 500 -> "Server error (500) for image type $type. Please try again."
                    error.networkResponse?.statusCode == 401 -> "Authentication failed for image type $type."
                    error.networkResponse?.statusCode == 403 -> "Access denied for image type $type."
                    error.networkResponse == null -> "Network error for image type $type. Check your connection."
                    else -> "Upload failed for image type $type with status: ${error.networkResponse?.statusCode}"
                }

                Toast.makeText(mContext, errorMessage, Toast.LENGTH_LONG).show()
                callback(false)
            }) {

            override fun getHeaders(): Map<String, String> {
                return mapOf(
                    "Authorization" to "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJ1c2VybmFtZSI6ImpvaG5fZG9lIiwic3ViIjoxMCwiaWF0IjoxNzQ2MTI3MjMxLCJleHAiOjE3NDY2NDU2MzF9.Aht12k9e_DvNLBf-kxpCka5SmlxTNvxfxdd_KvLu0aQ",
                    "accept" to "*/*"
                )
            }

            override fun getParams(): Map<String, String> = mapOf(
                "reading_date_time" to getCurrentTimestamp(),
                "site_location" to (vm.ocrRes.value?.address?.takeIf { it.isNotBlank() } ?: "Patna Boring Road Feeder"),
                "ca_no" to (vm.consumer.value?.acct_id ?: "123456"),
                "image_path" to "type_$type", // FIXED: Changed from "type_0" to "type_$type"
                "image_type" to type.toString(),
                "meter_no" to "000000",
                "meter_reading" to "0000",
                "lat_long" to "${vm.ocrRes.value?.lat ?: 27.0},${vm.ocrRes.value?.lng ?: 77.0}",
                "address" to (vm.ocrRes.value?.address?.takeIf { it.isNotBlank() } ?: "Patna Boring Road Feeder"),
                "unit" to unit.toString(), // FIXED: Changed from "1" to unit.toString()
                "meter_reader" to (vm.consumer.value?.meter_reader_id ?: "9999"),
                "consumer" to (vm.consumer.value?.acct_id ?: "123456"),
                "mru" to "1", // FIXED: Changed from unit.toString() to "1"
                "exception" to "1",
                "location_type" to "1",
                "location" to "Test",
                "agency" to "1"
            )

            override fun getByteData(): Map<String, DataPart> {
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
                val byteArray = stream.toByteArray()

                return mapOf(
                    "file" to DataPart("img_type_${type}.jpg", byteArray)
                )
            }
        }

        request.retryPolicy = DefaultRetryPolicy(
            60000, // 60 seconds timeout
            2, // Retry twice
            DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        )
        Volley.newRequestQueue(mContext).add(request)
    }

    private fun updateCombinedOCRResult(result: UploadMeterReadingImageRes) {
        // Create or update the combined OCR result
        val currentResult = vm.ocrResult.value ?: UploadMeterReadingImageRes(
            address = "",
            agency = "",
            ca_no = "",
            meter_model = "",
            consumer = "",
            created_at = "",
            exception = "",
            id = 0,
            image_path = "",
            lat_long = "",
            location = "",
            location_type = "",
            meter_no = "",
            meter_reader = "",
            meter_reading = "",
            mru = "",
            reading_date_time = "",
            ocr_unit = null,
            site_location = "",
            unit = "",
            updated_at = "",
            mrn_text = result.mrn_text ?: ""
        )

        // Update fields based on the result
        if (result.meter_no != null) {
            if (currentResult.meter_no.isNullOrEmpty()) {
                currentResult.meter_no = result.meter_no
            } else {
                currentResult.new_meter_no = result.meter_no
            }
        }

        if (result.meter_reading != null) {
            if (currentResult.meter_reading.isNullOrEmpty()) {
                currentResult.meter_reading = result.meter_reading
            } else {
                currentResult.new_meter_reading = result.meter_reading
            }
        }

        // Update other fields if they exist in the result
        if (!result.exception.isNullOrEmpty()) {
            currentResult.exception = result.exception
        }
        if (!result.meter_model.isNullOrEmpty()) {
            currentResult.meter_model = result.meter_model
        }
        if (!result.ocr_unit.isNullOrEmpty()) {
            currentResult.ocr_unit = result.ocr_unit
        }

        vm.ocrResult.value = currentResult
    }

    private fun fetchMeterReadingExceptions(context: Context) {
        val url = "https://api.png-suvidha.in/api/meter-reading-exceptions"
        val requestQueue = Volley.newRequestQueue(context)

        val stringRequest = object : com.android.volley.toolbox.StringRequest(
            Method.GET, url,
            Response.Listener { response ->
                Log.e("Exps>>", response)
                ocrExps = Gson().fromJson(response, MeterReadingExceptionsRes::class.java)
            },
            Response.ErrorListener { error ->
                Log.e("VolleyError", error.toString())
            }
        ) {
            override fun getHeaders(): MutableMap<String, String> {
                val headers = HashMap<String, String>()
                headers["accept"] = "*/*"
                headers["Authorization"] = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJ1c2VybmFtZSI6ImpvaG5fZG9lIiwic3ViIjoxMCwiaWF0IjoxNzQ2MTI3MjMxLCJleHAiOjE3NDY2NDU2MzF9.Aht12k9e_DvNLBf-kxpCka5SmlxTNvxfxdd_KvLu0aQ"
                return headers
            }
        }
        requestQueue.add(stringRequest)
    }

    private fun fetchMeterReadingUnits(context: Context) {
        val url = "https://api.png-suvidha.in/api/meter-reading-unit"
        val requestQueue = Volley.newRequestQueue(context)

        val stringRequest = object : com.android.volley.toolbox.StringRequest(
            Method.GET, url,
            Response.Listener { response ->
                Log.e("Units>>", response)
                ocrUnits = Gson().fromJson(response, MeterReadingUnitsRes::class.java)
            },
            Response.ErrorListener { error ->
                Log.e("VolleyError", error.toString())
            }
        ) {
            override fun getHeaders(): MutableMap<String, String> {
                val headers = HashMap<String, String>()
                headers["accept"] = "*/*"
                headers["Authorization"] = "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJ1c2VybmFtZSI6ImpvaG5fZG9lIiwic3ViIjoxMCwiaWF0IjoxNzQ2MTI3MjMxLCJleHAiOjE3NDY2NDU2MzF9.Aht12k9e_DvNLBf-kxpCka5SmlxTNvxfxdd_KvLu0aQ"
                return headers
            }
        }
        requestQueue.add(stringRequest)
    }

    private fun getCurrentTimestamp(): String {
        val date = Date()
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return formatter.format(date)
    }
}