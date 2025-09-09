package com.apc.smartinstallation.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.location.Address
import android.location.Geocoder
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.NavController
import androidx.navigation.Navigation
import com.apc.smartinstallation.R
import com.apc.smartinstallation.databinding.FragCaptureBinding
import com.apc.smartinstallation.vm.MainViewModel
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.TimeUnit
import java.util.Locale
import android.content.Intent
import android.view.ViewTreeObserver

class CaptureImageFragment : Fragment() {
    private lateinit var mContext: Context
    private lateinit var navController: NavController
    private lateinit var binding: FragCaptureBinding
    private lateinit var imageCapture: ImageCapture
    private var isTorchOn = false
    private lateinit var cameraProvider: ProcessCameraProvider
    private var latitude: String? = ""
    private var longitude: String? = ""
    private var location: String? = ""
    private lateinit var mFusedLocationClient: FusedLocationProviderClient
    private lateinit var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>
    private val vm: MainViewModel by activityViewModels()

    override fun onAttach(context: Context) {
        super.onAttach(context)
        mContext = context
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragCaptureBinding.inflate(inflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        navController = Navigation.findNavController(view)

        // Hide unnecessary views for image capture
        binding.drawLL2.visibility = View.GONE
        binding.caNumber.visibility = View.GONE
        binding.pb.visibility = View.GONE
        binding.subBt.visibility = View.GONE

        // Set up camera
        mFusedLocationClient = LocationServices.getFusedLocationProviderClient(mContext)
        cameraProviderFuture = ProcessCameraProvider.getInstance(mContext)

        // Get location
        lastLocation

        // Initialize camera
        cameraProviderFuture.addListener(Runnable {
            cameraProvider = cameraProviderFuture.get()
            bindPreview(cameraProvider)
        }, ContextCompat.getMainExecutor(mContext))

        binding.previewView.implementationMode = PreviewView.ImplementationMode.COMPATIBLE

        // Back button
        binding.btnBack.setOnClickListener {
            navController.navigateUp()
        }

        // Capture button - main functionality
        binding.capBt.setOnClickListener {
            captureImageWithinGreenBox()
        }
    }

    private fun captureImageWithinGreenBox() {
        val bitmap = binding.previewView.bitmap

        if (bitmap != null) {
            // Crop the image to green box area
            val croppedBitmap = cropImage(bitmap, requireActivity().window.decorView.rootView, binding.drawLL)

            // Set the cropped image in ViewModel
            vm.setCapturedImage(croppedBitmap)

            Toast.makeText(mContext, "Image captured successfully", Toast.LENGTH_SHORT).show()

            // Navigate back to MRNFrag
            navController.navigateUp()
        } else {
            Toast.makeText(mContext, "Failed to capture image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun cropImage(bitmap: Bitmap, rootView: View, smallFrame: View): Bitmap {
        val heightOriginal = rootView.height
        val widthOriginal = rootView.width
        val heightFrame = smallFrame.height
        val widthFrame = smallFrame.width
        val leftFrame = smallFrame.left
        val topFrame = smallFrame.top
        val heightReal = bitmap.height
        val widthReal = bitmap.width

        // Calculate the exact crop dimensions
        val widthFinal = widthFrame * widthReal / widthOriginal
        val heightFinal = heightFrame * heightReal / heightOriginal
        val leftFinal = leftFrame * widthReal / widthOriginal
        val topFinal = topFrame * heightReal / heightOriginal

        // Ensure we don't go out of bounds
        val actualLeft = maxOf(0, leftFinal)
        val actualTop = maxOf(0, topFinal)
        val actualWidth = minOf(widthFinal, widthReal - actualLeft)
        val actualHeight = minOf(heightFinal, heightReal - actualTop)

        return Bitmap.createBitmap(
            bitmap,
            actualLeft,
            actualTop,
            actualWidth,
            actualHeight
        )
    }

    private fun bindPreview(cameraProvider: ProcessCameraProvider) {
        val preview1: Preview = Preview.Builder().build()
        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(ImageCapture.FLASH_MODE_OFF)
            .build()

        val cameraSelector1: CameraSelector = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
            .build()

        preview1.setSurfaceProvider(binding.previewView.surfaceProvider)

        val camera = cameraProvider.bindToLifecycle(
            this, cameraSelector1, preview1, imageCapture
        )

        // Zoom control
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                camera.cameraControl.setLinearZoom(progress / 100.toFloat())
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Auto focus
        binding.seekBar.afterMeasured {
            val autoFocusPoint = SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(.5f, .5f)
            try {
                val autoFocusAction = FocusMeteringAction.Builder(
                    autoFocusPoint, FocusMeteringAction.FLAG_AF
                ).apply {
                    setAutoCancelDuration(5, TimeUnit.SECONDS)
                }.build()
                camera.cameraControl.startFocusAndMetering(autoFocusAction)
            } catch (e: CameraInfoUnavailableException) {
                Log.d("ERROR", "cannot access camera", e)
            }
        }

        // Torch/Flash control
        binding.torchFab.setOnClickListener {
            if (camera.cameraInfo.hasFlashUnit()) {
                if (!isTorchOn) {
                    camera.cameraControl.enableTorch(true)
                    isTorchOn = true
                    binding.torchFab.setImageResource(R.drawable.ic_baseline_flashlight_off_24)
                } else {
                    camera.cameraControl.enableTorch(false)
                    isTorchOn = false
                    binding.torchFab.setImageResource(R.drawable.ic_baseline_flashlight_on_24)
                }
            }
        }
    }

    // Location methods
    @get:SuppressLint("MissingPermission")
    private val lastLocation: Unit
        get() {
            if (isLocationEnabled) {
                mFusedLocationClient.lastLocation.addOnCompleteListener { task ->
                    val location = task.result
                    if (location == null) {
                        requestNewLocationData()
                    } else {
                        latitude = location.latitude.toString()
                        longitude = location.longitude.toString()
                        Log.d("LAT>>>", location.latitude.toString())
                        Log.d("LONG>>>", location.longitude.toString())
                    }
                }
            } else {
                Toast.makeText(mContext, "Please turn on your location...", Toast.LENGTH_LONG).show()
                val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                startActivity(intent)
            }
        }

    @SuppressLint("MissingPermission")
    private fun requestNewLocationData() {
        val mLocationRequest = LocationRequest()
        mLocationRequest.priority = LocationRequest.PRIORITY_HIGH_ACCURACY
        mLocationRequest.interval = 5
        mLocationRequest.fastestInterval = 0
        mLocationRequest.numUpdates = 1

        mFusedLocationClient = LocationServices.getFusedLocationProviderClient(mContext)
        mFusedLocationClient.requestLocationUpdates(
            mLocationRequest, mLocationCallback, Looper.myLooper()
        )
    }

    private val mLocationCallback: LocationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            val mLastLocation = locationResult.lastLocation
            latitude = mLastLocation?.latitude.toString()
            longitude = mLastLocation?.longitude.toString()
        }
    }

    private val isLocationEnabled: Boolean
        get() {
            val locationManager = mContext.getSystemService(AppCompatActivity.LOCATION_SERVICE) as LocationManager
            return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }

    private inline fun <T : View> T.afterMeasured(crossinline f: T.() -> Unit) {
        viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                if (measuredWidth > 0 && measuredHeight > 0) {
                    viewTreeObserver.removeOnGlobalLayoutListener(this)
                    f()
                }
            }
        })
    }
}