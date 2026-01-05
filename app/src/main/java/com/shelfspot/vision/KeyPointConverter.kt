package com.shelfspot.vision

import com.shelfspot.vision.model.KeyPointLite
import org.opencv.core.MatOfKeyPoint

object KeyPointConverter {
    fun toList(matOfKeyPoint: MatOfKeyPoint): List<KeyPointLite> {
        return matOfKeyPoint.toList().map { kp ->
            KeyPointLite(
                x = kp.pt.x.toFloat(),
                y = kp.pt.y.toFloat(),
                size = kp.size,
                angle = kp.angle,
                response = kp.response,
                octave = kp.octave,
                classId = kp.class_id
            )
        }
    }
}
