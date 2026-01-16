package com.shelfspot.vision.model

import android.graphics.RectF

data class DetectionResult(
  val bbox: RectF,
  val score: Float
)
