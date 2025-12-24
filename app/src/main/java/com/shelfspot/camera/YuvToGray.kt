package com.shelfspot.camera

import androidx.camera.core.ImageProxy
import org.opencv.core.CvType
import org.opencv.core.Mat

object YuvToGray {
    fun fromYPlane(imageProxy: ImageProxy): Mat {
        val yBuffer = imageProxy.planes[0].buffer
        val ySize = yBuffer.remaining()
        val nv21 = ByteArray(ySize)
        yBuffer.get(nv21, 0, ySize)

        val yuvImage = Mat(imageProxy.height, imageProxy.width, CvType.CV_8UC1)
        yuvImage.put(0, 0, nv21)
        return yuvImage
    }
}
