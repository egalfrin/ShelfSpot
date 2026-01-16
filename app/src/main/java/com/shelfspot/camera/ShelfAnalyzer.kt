package com.shelfspot.camera

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.shelfspot.guidance.GuidanceController
import com.shelfspot.guidance.TonePlayer
import com.shelfspot.guidance.model.Direction
import com.shelfspot.vision.VisionEngine

class ShelfAnalyzer(
    private val visionEngine: VisionEngine,
    private val guidanceController: GuidanceController,
    private val tonePlayer: TonePlayer,
    private val onDirectionChanged: ((Direction?) -> Unit)? = null
) : ImageAnalysis.Analyzer {

    private var lastProcessedMs = 0L
    private val frameProcessingIntervalMs = 120 // ~8 FPS

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val nowMs = SystemClock.uptimeMillis()
        if (nowMs - lastProcessedMs < frameProcessingIntervalMs) {
            imageProxy.close()
            return
        }

        try {
            val bitmap = imageProxy.toBitmap()
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            
            val rotatedBitmap = if (rotationDegrees != 0) {
                val matrix = Matrix()
                matrix.postRotate(rotationDegrees.toFloat())
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }

            val result = visionEngine.processFrame(rotatedBitmap)
            val direction = guidanceController.update(result, rotatedBitmap.width, rotatedBitmap.height, nowMs)

            onDirectionChanged?.invoke(direction)

            if (direction != null) {
                tonePlayer.play(direction, nowMs)
            }
        } finally {
            lastProcessedMs = nowMs
            imageProxy.close()
        }
    }
}
