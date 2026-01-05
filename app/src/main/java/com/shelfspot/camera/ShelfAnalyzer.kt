package com.shelfspot.camera

import android.annotation.SuppressLint
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.shelfspot.guidance.GuidanceController
import com.shelfspot.guidance.TonePlayer
import com.shelfspot.guidance.model.Direction
import com.shelfspot.vision.VisionEngine
import org.opencv.core.Core
import org.opencv.core.Mat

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
            val grayMat = YuvToGray.fromYPlane(imageProxy) as Mat?

            if (grayMat != null) {
                val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                val rotatedMat = when (rotationDegrees) {
                    90 -> {
                        val dst = Mat()
                        Core.rotate(grayMat, dst, Core.ROTATE_90_CLOCKWISE)
                        dst
                    }
                    180 -> {
                        val dst = Mat()
                        Core.rotate(grayMat, dst, Core.ROTATE_180)
                        dst
                    }
                    270 -> {
                        val dst = Mat()
                        Core.rotate(grayMat, dst, Core.ROTATE_90_COUNTERCLOCKWISE)
                        dst
                    }
                    else -> grayMat
                }

                val result = visionEngine.processFrame(rotatedMat, rotatedMat.width(), rotatedMat.height())
                val direction = guidanceController.update(result, rotatedMat.width(), rotatedMat.height(), nowMs)

                onDirectionChanged?.invoke(direction)

                if (direction != null) {
                    tonePlayer.play(direction, nowMs)
                }
                rotatedMat.release()
            }
        } finally {
            lastProcessedMs = nowMs
            imageProxy.close()
        }
    }
}
