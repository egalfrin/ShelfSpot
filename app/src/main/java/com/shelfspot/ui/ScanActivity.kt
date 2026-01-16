package com.shelfspot.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.shelfspot.R
import com.shelfspot.camera.CameraController
import com.shelfspot.camera.ShelfAnalyzer
import com.shelfspot.data.AppDatabase
import com.shelfspot.data.repo.ProductRepository
import com.shelfspot.guidance.GuidanceController
import com.shelfspot.guidance.TonePlayer
import com.shelfspot.vision.VisionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ScanActivity : AppCompatActivity() {

    private var isScanning = false
    private var productId: Long = -1

    private lateinit var cameraController: CameraController
    private lateinit var tonePlayer: TonePlayer
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var visionEngine: VisionEngine
    private lateinit var guidanceController: GuidanceController

    private lateinit var scanButton: Button
    private lateinit var previewView: PreviewView
    private lateinit var guidanceView: GuidanceView
    private lateinit var productRepository: ProductRepository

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
        enableEdgeToEdge()
        setContentView(R.layout.activity_scan)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        productId = intent.getLongExtra("PRODUCT_ID", -1)
        if (productId == -1L) {
            Toast.makeText(this, "No product selected", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val productNameText = findViewById<TextView>(R.id.product_name_text)
        scanButton = findViewById(R.id.scan_button)
        previewView = findViewById(R.id.preview_view)
        guidanceView = findViewById(R.id.guidance_view)

        tonePlayer = TonePlayer(this)
        cameraExecutor = Executors.newSingleThreadExecutor()
        guidanceController = GuidanceController()

        val db = AppDatabase.getDatabase(this)
        productRepository = ProductRepository(db.productDao(), db.referenceImageDao(), db.referenceEmbeddingDao())
        
        visionEngine = VisionEngine(this)

        CoroutineScope(Dispatchers.IO).launch {
             val images = productRepository.getImagesForProduct(productId)
             val embeddings = images.mapNotNull { 
                 productRepository.getEmbeddingForImage(it.id)?.embedding 
             }
             visionEngine.loadTargetProduct(embeddings)
             
             val product = productRepository.getProduct(productId)
             runOnUiThread {
                 productNameText.text = product?.name ?: "Unknown Product"
             }
        }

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
        val shelfAnalyzer = ShelfAnalyzer(
            visionEngine = visionEngine,
            guidanceController = guidanceController,
            tonePlayer = tonePlayer,
            onDirectionChanged = { direction ->
                runOnUiThread {
                    guidanceView.setDirection(direction)
                }
            }
        )

        cameraController = CameraController(this, previewView, this, shelfAnalyzer, cameraExecutor)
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
        visionEngine.release()
    }
}
