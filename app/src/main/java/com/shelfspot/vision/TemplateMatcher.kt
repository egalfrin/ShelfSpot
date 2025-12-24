package com.shelfspot.vision

import android.graphics.RectF
import com.shelfspot.config.Config
import com.shelfspot.vision.model.DetectionResult
import com.shelfspot.vision.model.RefTemplate
import org.opencv.calib3d.Calib3d
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfDMatch
import org.opencv.core.MatOfKeyPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.features2d.BFMatcher

class TemplateMatcher {

    private val matcher = BFMatcher.create(Core.NORM_HAMMING)

    fun match(frameKeypoints: MatOfKeyPoint, frameDescriptors: Mat, templates: List<RefTemplate>): DetectionResult? {
        if (frameDescriptors.empty()) return null

        val candidates = mutableListOf<DetectionResult>()

        templates.forEach { template ->
            val goodMatches = mutableListOf<org.opencv.core.DMatch>()
            val matches = mutableListOf<MatOfDMatch>()
            matcher.knnMatch(template.descriptors, frameDescriptors, matches, 2)

            for (match in matches) {
                val m = match.toArray()
                if (m.size == 2 && m[0].distance < Config.RATIO_TEST * m[1].distance) {
                    goodMatches.add(m[0])
                }
            }

            if (goodMatches.size >= Config.MIN_GOOD_MATCHES) {
                val templatePoints = mutableListOf<Point>()
                val framePoints = mutableListOf<Point>()
                val frameKeypointsList = frameKeypoints.toList()

                goodMatches.forEach { dMatch ->
                    templatePoints.add(template.keypoints[dMatch.queryIdx].let { Point(it.x.toDouble(), it.y.toDouble()) })
                    framePoints.add(frameKeypointsList[dMatch.trainIdx].pt)
                }

                val templatePointsMat = MatOfPoint2f(*templatePoints.toTypedArray())
                val framePointsMat = MatOfPoint2f(*framePoints.toTypedArray())

                val inlierMask = Mat()
                val homography = Calib3d.findHomography(templatePointsMat, framePointsMat, Calib3d.RANSAC, Config.RANSAC_THRESH, inlierMask)

                val inliers = Core.countNonZero(inlierMask)
                inlierMask.release()

                if (inliers >= Config.MIN_INLIERS && !homography.empty()) {
                    val corners = MatOfPoint2f(
                        Point(0.0, 0.0),
                        Point(template.width.toDouble(), 0.0),
                        Point(template.width.toDouble(), template.height.toDouble()),
                        Point(0.0, template.height.toDouble())
                    )
                    val projectedCorners = MatOfPoint2f()
                    Core.perspectiveTransform(corners, projectedCorners, homography)

                    val points = projectedCorners.toArray()
                    if (points.size == 4) {
                        val bbox = RectF(
                            points.minOf { it.x.toFloat() },
                            points.minOf { it.y.toFloat() },
                            points.maxOf { it.x.toFloat() },
                            points.maxOf { it.y.toFloat() }
                        )
                        val area = bbox.width() * bbox.height()
                        candidates.add(DetectionResult(bbox, inliers, area))
                    }
                    projectedCorners.release()
                    corners.release()
                }
                homography.release()
                templatePointsMat.release()
                framePointsMat.release()
            }
        }

        return candidates.maxWithOrNull(compareBy({ it.area }, { it.inliers }))
    }
}
