package com.shelfspot.vision.model

import android.graphics.RectF

data class DetectionResult(
  val bbox: RectF,
  val inliers: Int,
  val area: Float
)
