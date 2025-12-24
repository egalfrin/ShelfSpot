package com.shelfspot.storage

import android.content.Context
import java.io.File
import java.io.FileOutputStream

class FileStore(private val context: Context) {

    fun getProductImageDir(productId: Long): File {
        return File(context.filesDir, "products/$productId").also { it.mkdirs() }
    }

    fun saveImage(productId: Long, refImageId: Long, jpegData: ByteArray): String {
        val productDir = getProductImageDir(productId)
        val imageFile = File(productDir, "$refImageId.jpg")
        FileOutputStream(imageFile).use {
            it.write(jpegData)
        }
        return imageFile.absolutePath
    }

    fun deleteImage(filePath: String) {
        val file = File(filePath)
        if (file.exists()) {
            file.delete()
        }
    }

    fun deleteAllImagesForProduct(productId: Long) {
        val productDir = getProductImageDir(productId)
        if (productDir.exists()) {
            productDir.deleteRecursively()
        }
    }
}
