package com.shelfspot.data.repo

import com.shelfspot.data.dao.ProductDao
import com.shelfspot.data.dao.ReferenceFeaturesDao
import com.shelfspot.data.dao.ReferenceImageDao
import com.shelfspot.data.entity.Product
import com.shelfspot.data.entity.ReferenceImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProductRepository(
    internal val productDao: ProductDao,
    internal val referenceImageDao: ReferenceImageDao,
    internal val referenceFeaturesDao: ReferenceFeaturesDao
) {

    suspend fun getAllProducts(): List<Product> = withContext(Dispatchers.IO) {
        productDao.getAll()
    }

    suspend fun getProduct(productId: Long): Product? = withContext(Dispatchers.IO) {
        productDao.getProductById(productId)
    }

    suspend fun createProduct(product: Product, images: List<ReferenceImage>): Long = withContext(Dispatchers.IO) {
        val productId = productDao.insert(product)
        images.forEach { image ->
            referenceImageDao.insert(image.copy(productId = productId))
        }
        productId
    }

    suspend fun updateProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.update(product)
    }

    suspend fun deleteProduct(product: Product) = withContext(Dispatchers.IO) {
        productDao.delete(product)
    }

    suspend fun getImagesForProduct(productId: Long): List<ReferenceImage> = withContext(Dispatchers.IO) {
        referenceImageDao.getImagesForProduct(productId)
    }

    suspend fun insertReferenceImage(image: ReferenceImage): Long = withContext(Dispatchers.IO) {
        referenceImageDao.insert(image)
    }

    suspend fun updateReferenceImage(image: ReferenceImage) = withContext(Dispatchers.IO) {
        referenceImageDao.update(image)
    }
}
