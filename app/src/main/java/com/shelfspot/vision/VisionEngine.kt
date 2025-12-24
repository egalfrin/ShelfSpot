package com.shelfspot.vision

import com.shelfspot.vision.model.DetectionResult
import org.opencv.core.Mat

interface VisionEngine {
  fun loadTemplates(productId: Long)
  fun processFrame(gray: Mat, frameW: Int, frameH: Int): DetectionResult?
  fun release()
}
