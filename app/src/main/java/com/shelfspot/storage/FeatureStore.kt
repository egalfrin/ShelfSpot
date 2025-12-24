package com.shelfspot.storage

import android.content.Context
import com.shelfspot.vision.model.KeyPointLite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

// import org.opencv.core.Mat

class FeatureStore(private val context: Context) {

    companion object {
        private const val KP_MAGIC = 0x53534B50 // SSKP
        private const val DESC_MAGIC = 0x53534453 // SSDS
        private const val FEATURE_VERSION = 1
    }

    private fun getFeaturesDir(): File {
        return File(context.filesDir, "features").also { it.mkdirs() }
    }

    fun getKpPath(refImageId: Long): File {
        return File(getFeaturesDir(), "$refImageId.kp")
    }

    fun getDescPath(refImageId: Long): File {
        return File(getFeaturesDir(), "$refImageId.desc")
    }

    suspend fun saveFeatures(
        refImageId: Long,
        keypoints: List<KeyPointLite>,
        // descriptors: Mat
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val kpFile = getKpPath(refImageId)
        val descFile = getDescPath(refImageId)

        // --- Save Keypoints ---
        FileOutputStream(kpFile).channel.use { channel ->
            val buffer = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN)

            // Write header
            buffer.putInt(KP_MAGIC).putInt(FEATURE_VERSION).putInt(keypoints.size)
            buffer.flip()
            channel.write(buffer.slice(0, 12))

            // Write keypoints
            keypoints.forEach { kp ->
                buffer.clear()
                buffer.putFloat(kp.x)
                buffer.putFloat(kp.y)
                buffer.putFloat(kp.size)
                buffer.putFloat(kp.angle)
                buffer.putFloat(kp.response)
                buffer.putInt(kp.octave)
                buffer.putInt(kp.classId)
                buffer.flip()
                channel.write(buffer)
            }
        }

        // --- Save Descriptors (OpenCV dependent) ---
        /*
        FileOutputStream(descFile).channel.use { channel ->
            val rows = descriptors.rows()
            val cols = descriptors.cols()
            val type = descriptors.type()

            val data = ByteArray(rows * cols * descriptors.elemSize().toInt())
            descriptors.get(0, 0, data)
            val dataSize = data.size

            val headerBuffer = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            headerBuffer.putInt(DESC_MAGIC)
            headerBuffer.putInt(FEATURE_VERSION)
            headerBuffer.putInt(rows)
            headerBuffer.putInt(cols)
            headerBuffer.putInt(type)
            headerBuffer.putInt(dataSize)
            headerBuffer.flip()
            channel.write(headerBuffer)

            channel.write(ByteBuffer.wrap(data))
        }
        */

        Pair(kpFile.absolutePath, descFile.absolutePath)
    }

    suspend fun loadFeatures(refImageId: Long): Pair<List<KeyPointLite>, Any?>? = withContext(Dispatchers.IO) {
        val kpFile = getKpPath(refImageId)
        val descFile = getDescPath(refImageId)

        if (!kpFile.exists() /*|| !descFile.exists()*/) {
            return@withContext null
        }

        // --- Load Keypoints ---
        val keypoints = mutableListOf<KeyPointLite>()
        FileInputStream(kpFile).channel.use { channel ->
            val headerBuffer = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
            channel.read(headerBuffer)
            headerBuffer.flip()

            val magic = headerBuffer.getInt()
            val version = headerBuffer.getInt()
            val count = headerBuffer.getInt()

            if (magic != KP_MAGIC || version != FEATURE_VERSION) return@withContext null

            val kpBuffer = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until count) {
                kpBuffer.clear()
                val read = channel.read(kpBuffer)
                if (read < 28) break // End of file
                kpBuffer.flip()

                keypoints.add(
                    KeyPointLite(
                        x = kpBuffer.getFloat(),
                        y = kpBuffer.getFloat(),
                        size = kpBuffer.getFloat(),
                        angle = kpBuffer.getFloat(),
                        response = kpBuffer.getFloat(),
                        octave = kpBuffer.getInt(),
                        classId = kpBuffer.getInt()
                    )
                )
            }
        }

        // --- Load Descriptors (OpenCV dependent) ---
        var descriptors: Any? = null
        /*
        FileInputStream(descFile).channel.use { channel ->
            val headerBuffer = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            channel.read(headerBuffer)
            headerBuffer.flip()

            val magic = headerBuffer.getInt()
            val version = headerBuffer.getInt()
            if (magic != DESC_MAGIC || version != FEATURE_VERSION) return@withContext null

            val rows = headerBuffer.getInt()
            val cols = headerBuffer.getInt()
            val type = headerBuffer.getInt()
            val dataSize = headerBuffer.getInt()

            val dataBuffer = ByteBuffer.allocate(dataSize)
            channel.read(dataBuffer)
            val data = dataBuffer.array()

            val mat = Mat(rows, cols, type)
            mat.put(0, 0, data)
            descriptors = mat
        }
        */

        Pair(keypoints, descriptors)
    }
}
