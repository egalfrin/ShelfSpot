package com.shelfspot.vision

import org.opencv.core.Mat
import org.opencv.core.MatOfKeyPoint
import org.opencv.features2d.ORB

class OrbExtractor {
    fun extract(image: Mat, orb: ORB): Pair<MatOfKeyPoint, Mat> {
        val keypoints = MatOfKeyPoint()
        val descriptors = Mat()
        orb.detectAndCompute(image, Mat(), keypoints, descriptors)
        return Pair(keypoints, descriptors)
    }
}
