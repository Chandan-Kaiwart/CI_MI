package com.apc.smartinstallation.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.SeekBar
import android.widget.Toast
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.NavController
import androidx.navigation.Navigation
import com.apc.smartinstallation.R
import com.apc.smartinstallation.databinding.FragCaptureTextBinding
import com.apc.smartinstallation.vm.MainViewModel
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

class CaptureTextFragment : Fragment() {
    private lateinit var binding: FragCaptureTextBinding
    private lateinit var navController: NavController
    private lateinit var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>
    private lateinit var imageCapture: ImageCapture
    private var isTorchOn = false
    private lateinit var mContext: Context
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
        binding = FragCaptureTextBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        navController = Navigation.findNavController(view)

        // Setup UI for text capture
        binding.spinner.setText(
            when(vm.currentCaptureType) {
                1 -> "Capture Old Meter No"
                2 -> "Capture Old Meter Reading"
                3 -> "Capture New Meter No"
                4 -> "Capture New Meter Reading"
                else -> "Capture Text"
            }
        )

        setupCamera()
        setupListeners()
    }

    private fun setupCamera() {
        cameraProviderFuture = ProcessCameraProvider.getInstance(mContext)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            bindPreview(cameraProvider)
        }, ContextCompat.getMainExecutor(mContext))
    }

    private fun bindPreview(cameraProvider: ProcessCameraProvider) {
        val preview = Preview.Builder().build()
        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(ImageCapture.FLASH_MODE_OFF)
            .build()

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
            .build()

        preview.setSurfaceProvider(binding.previewView.surfaceProvider)

        val camera = cameraProvider.bindToLifecycle(
            this, cameraSelector, preview, imageCapture
        )

        setupZoomControl(camera)
        setupFocusControl(camera)
        setupTorchControl(camera)
    }

    private fun setupZoomControl(camera: Camera) {
        binding.seekBar?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                camera.cameraControl.setLinearZoom(progress / 100.toFloat())
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun setupFocusControl(camera: Camera) {
        binding.seekBar?.afterMeasured {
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
    }

    private fun setupTorchControl(camera: Camera) {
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

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            navController.navigateUp()
        }

        // Enhanced capture button functionality
        binding.capBt.setOnClickListener {
            captureTextImage()
        }
    }

    private fun captureTextImage() {
        val bitmap = binding.previewView.bitmap

        if (bitmap != null) {
            try {
                // Crop to the small rectangle area for text capture
                val croppedBitmap = cropImage(
                    bitmap,
                    requireActivity().window.decorView.rootView,
                    binding.drawLL2
                )

                // Set the captured image in ViewModel with current capture type
                vm.setCapturedImage(croppedBitmap)

                // Show success message
                val captureTypeText = when(vm.currentCaptureType) {
                    1 -> "Old Meter Number"
                    2 -> "Old Meter Reading"
                    3 -> "New Meter Number"
                    4 -> "New Meter Reading"
                    else -> "Text"
                }
                Toast.makeText(mContext, "$captureTypeText captured successfully", Toast.LENGTH_SHORT).show()

                // Navigate back to MRNFrag
                navController.navigateUp()

            } catch (e: Exception) {
                Log.e("CaptureTextFragment", "Error capturing image", e)
                Toast.makeText(mContext, "Failed to capture image", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(mContext, "Failed to capture image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun cropImage(bitmap: Bitmap, rootView: View, frame: View): Bitmap {
        val heightOriginal = rootView.height
        val widthOriginal = rootView.width
        val heightFrame = frame.height
        val widthFrame = frame.width
        val leftFrame = frame.left
        val topFrame = frame.top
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