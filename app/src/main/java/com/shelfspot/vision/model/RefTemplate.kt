package com.shelfspot.vision.model

import org.opencv.core.Mat

data class RefTemplate(
    val refImageId: Long,
    val width: Int,
    val height: Int,
    val keypoints: List<KeyPointLite>,
    val descriptors: Mat
)

data class KeyPointLite(
    val x: Float,
    val y: Float,
    val size: Float,
    val angle: Float,
    val response: Float,
    val octave: Int,
    val classId: Int
)
