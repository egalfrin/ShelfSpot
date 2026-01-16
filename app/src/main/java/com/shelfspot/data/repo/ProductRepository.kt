package com.shelfspot.data.repo

import com.shelfspot.data.dao.ProductDao
import com.shelfspot.data.dao.ReferenceEmbeddingDao
import com.shelfspot.data.dao.ReferenceImageDao
import com.shelfspot.data.entity.Product
import com.shelfspot.data.entity.ReferenceEmbedding
import com.shelfspot.data.entity.ReferenceImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProductRepository(
    internal val productDao: ProductDao,
    internal val referenceImageDao: ReferenceImageDao,
    internal val referenceEmbeddingDao: ReferenceEmbeddingDao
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

    suspend fun insertReferenceEmbedding(embedding: ReferenceEmbedding) = withContext(Dispatchers.IO) {
        referenceEmbeddingDao.insert(embedding)
    }

    suspend fun getEmbeddingForImage(referenceImageId: Long): ReferenceEmbedding? = withContext(Dispatchers.IO) {
        referenceEmbeddingDao.getEmbeddingForImage(referenceImageId)
    }
}
