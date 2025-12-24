package com.shelfspot.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shelfspot.R
import com.shelfspot.data.entity.Product
import com.shelfspot.ui.adapter.PhotoAdapter
import java.io.File

class ProductEditActivity : AppCompatActivity() {

    private lateinit var photoAdapter: PhotoAdapter
    private val photoUris = mutableListOf<Uri>()
    private var latestTmpUri: Uri? = null

    private val viewModel: ProductViewModel by viewModels()

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            latestTmpUri?.let {
                photoUris.add(it)
                photoAdapter.updatePhotos(photoUris)
            }
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(this, "Camera permission is required to add photos", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_product_edit)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val nameEdit = findViewById<EditText>(R.id.product_name_edit)
        val brandEdit = findViewById<EditText>(R.id.product_brand_edit)
        val categoryEdit = findViewById<EditText>(R.id.product_category_edit)
        val addPhotoButton = findViewById<Button>(R.id.add_photo_button)
        val saveButton = findViewById<Button>(R.id.save_product_button)
        val photoRecyclerView = findViewById<RecyclerView>(R.id.photo_recycler_view)

        photoAdapter = PhotoAdapter()
        photoRecyclerView.apply {
            layoutManager = GridLayoutManager(this@ProductEditActivity, 3)
            adapter = photoAdapter
        }

        addPhotoButton.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        saveButton.setOnClickListener {
            val name = nameEdit.text.toString()
            if (name.isBlank()) {
                Toast.makeText(this, "Product name is required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (photoUris.isEmpty()) {
                Toast.makeText(this, "Please add at least one photo", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val product = Product(
                name = name,
                brand = brandEdit.text.toString(),
                category = categoryEdit.text.toString(),
                createdAt = System.currentTimeMillis()
            )

            viewModel.saveProduct(product, photoUris) {
                runOnUiThread {
                    Toast.makeText(this, "Product saved", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun launchCamera() {
        if (photoUris.size >= 8) {
            Toast.makeText(this, "Maximum 8 photos allowed", Toast.LENGTH_SHORT).show()
            return
        }
        getTmpFileUri().let {
            latestTmpUri = it
            takePictureLauncher.launch(it)
        }
    }

    private fun getTmpFileUri(): Uri {
        val tmpFile = File.createTempFile("tmp_image_file", ".png", cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }

        return FileProvider.getUriForFile(applicationContext, "${applicationContext.packageName}.provider", tmpFile)
    }
}
