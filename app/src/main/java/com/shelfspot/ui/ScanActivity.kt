package com.shelfspot.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.shelfspot.R
import com.shelfspot.camera.CameraController
import com.shelfspot.camera.ShelfAnalyzer
import com.shelfspot.guidance.GuidanceController
import com.shelfspot.guidance.TonePlayer
import com.shelfspot.vision.VisionEngine
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanActivity : AppCompatActivity() {

    private var isScanning = false
    private var productId: Long = -1

    private lateinit var cameraController: CameraController
    private lateinit var tonePlayer: TonePlayer
    private lateinit var cameraExecutor: ExecutorService

    private lateinit var scanButton: Button

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                startScanning()
            } else {
                Toast.makeText(this, "Camera permission is required to scan", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scan)

        productId = intent.getLongExtra("PRODUCT_ID", -1)
        if (productId == -1L) {
            Toast.makeText(this, "No product selected", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val productNameText = findViewById<TextView>(R.id.product_name_text)
        scanButton = findViewById(R.id.scan_button)
        val previewView = findViewById<PreviewView>(R.id.preview_view)

        productNameText.text = "Scanning for Product #$productId" // Placeholder

        tonePlayer = TonePlayer(this)
        cameraExecutor = Executors.newSingleThreadExecutor()

        // Placeholder for VisionEngine. The real one will be created inside startScanning()
        // because it depends on the productId.

        scanButton.setOnClickListener {
            if (isScanning) {
                stopScanning()
            } else {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    startScanning()
                } else {
                    requestPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }
    }

    private fun startScanning() {
        // The VisionEngine needs to be created here with the productId.
        // Since we don't have the OpenCV dependency, we'll use a placeholder.
        val visionEngine: VisionEngine = object : VisionEngine {
            override fun loadTemplates(productId: Long) {}
            override fun processFrame(gray: org.opencv.core.Mat, frameW: Int, frameH: Int): com.shelfspot.vision.model.DetectionResult? = null
            override fun release() {}
        }

        val shelfAnalyzer = ShelfAnalyzer(
            visionEngine = visionEngine,
            guidanceController = GuidanceController(),
            tonePlayer = tonePlayer
        )

        cameraController = CameraController(this, findViewById(R.id.preview_view), this, shelfAnalyzer, cameraExecutor)

        visionEngine.loadTemplates(productId)
        cameraController.start()
        isScanning = true
        scanButton.text = "Stop Scanning"
    }

    private fun stopScanning() {
        if (::cameraController.isInitialized) {
            cameraController.stop()
        }
        isScanning = false
        scanButton.text = "Start Scanning"
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::cameraController.isInitialized) {
            cameraController.stop()
        }
        if (::tonePlayer.isInitialized) {
            tonePlayer.release()
        }
        cameraExecutor.shutdown()
    }
}
