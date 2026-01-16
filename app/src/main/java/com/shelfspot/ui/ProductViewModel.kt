package com.shelfspot.ui

import android.app.Application
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shelfspot.data.AppDatabase
import com.shelfspot.data.entity.Product
import com.shelfspot.data.entity.ReferenceEmbedding
import com.shelfspot.data.entity.ReferenceImage
import com.shelfspot.data.repo.ProductRepository
import com.shelfspot.storage.FileStore
import com.shelfspot.vision.VisionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val productRepository: ProductRepository
    private val fileStore: FileStore
    private val visionEngine: VisionEngine

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        productRepository = ProductRepository(db.productDao(), db.referenceImageDao(), db.referenceEmbeddingDao())
        fileStore = FileStore(application)
        visionEngine = VisionEngine(application)
        
        checkAndPerformMigration()
        loadProducts()
    }

    private fun checkAndPerformMigration() {
        val prefs = getApplication<Application>().getSharedPreferences("ShelfSpotPrefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("V2_MIGRATION_DONE", false)) {
            viewModelScope.launch(Dispatchers.IO) {
                AppDatabase.getDatabase(getApplication()).clearAllTables()
                prefs.edit().putBoolean("V2_MIGRATION_DONE", true).apply()
                loadProducts()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        visionEngine.release()
    }

    fun loadProducts() {
        viewModelScope.launch {
            _products.value = productRepository.getAllProducts()
        }
    }

    fun saveProduct(product: Product, photoUris: List<Uri>, callback: () -> Unit) {
        viewModelScope.launch {
            val productId = productRepository.createProduct(product, emptyList())

            photoUris.forEach { uri ->
                val inputStream = getApplication<Application>().contentResolver.openInputStream(uri)
                val jpegData = inputStream?.readBytes() ?: byteArrayOf()
                inputStream?.close()

                val refImage = ReferenceImage(productId = productId, filePath = "", width = 0, height = 0, createdAt = System.currentTimeMillis())
                val imageId = productRepository.insertReferenceImage(refImage)

                val path = fileStore.saveImage(productId, imageId, jpegData)
                productRepository.updateReferenceImage(refImage.copy(id = imageId, filePath = path))

                extractAndSaveFeatures(imageId, path)
            }
            callback()
        }
    }

    private fun extractAndSaveFeatures(imageId: Long, imagePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val bitmap = BitmapFactory.decodeFile(imagePath)
            if (bitmap != null) {
                val embedding = visionEngine.extractFeatures(bitmap)
                if (embedding != null) {
                    productRepository.insertReferenceEmbedding(ReferenceEmbedding(imageId, embedding))
                }
            }
        }
    }
}
