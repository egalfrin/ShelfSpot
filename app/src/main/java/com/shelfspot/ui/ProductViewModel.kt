package com.shelfspot.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shelfspot.data.AppDatabase
import com.shelfspot.data.entity.Product
import com.shelfspot.data.entity.ReferenceImage
import com.shelfspot.data.repo.ProductRepository
import com.shelfspot.storage.FileStore
import com.shelfspot.storage.FeatureStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val productRepository: ProductRepository
    private val fileStore: FileStore
    private val featureStore: FeatureStore

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        productRepository = ProductRepository(db.productDao(), db.referenceImageDao(), db.referenceFeaturesDao())
        fileStore = FileStore(application)
        featureStore = FeatureStore(application)
        loadProducts()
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

                // In a real app, you would get width/height from the image metadata
                val refImage = ReferenceImage(productId = productId, filePath = "", width = 0, height = 0, createdAt = System.currentTimeMillis())
                val imageId = productRepository.insertReferenceImage(refImage)

                val path = fileStore.saveImage(productId, imageId, jpegData)
                productRepository.updateReferenceImage(refImage.copy(id = imageId, filePath = path))

                // Trigger feature extraction
                // This is a placeholder as it depends on OpenCV
                // extractAndSaveFeatures(imageId, path)
            }
            callback()
        }
    }

    // Placeholder for feature extraction logic
    // private fun extractAndSaveFeatures(imageId: Long, imagePath: String) {
    //     viewModelScope.launch(Dispatchers.IO) {
    //         // Load bitmap, convert to Mat, extract features, save features
    //     }
    // }
}
