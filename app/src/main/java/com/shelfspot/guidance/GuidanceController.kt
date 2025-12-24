package com.shelfspot.guidance

import com.shelfspot.guidance.model.Direction
import com.shelfspot.vision.model.DetectionResult

class GuidanceController {

    private var isCentered = false

    companion object {
        private const val CENTER_TOLERANCE_ENTER = 0.08f
        private const val CENTER_TOLERANCE_EXIT = 0.10f
    }

    fun update(result: DetectionResult?, frameW: Int, frameH: Int, nowMs: Long): Direction? {
        if (result == null) {
            isCentered = false
            return null
        }

        val frameCenterX = frameW / 2f
        val frameCenterY = frameH / 2f
        val boxCenterX = result.bbox.centerX()
        val boxCenterY = result.bbox.centerY()

        val dx = (boxCenterX - frameCenterX) / frameW
        val dy = (boxCenterY - frameCenterY) / frameH

        val isNowCentered = Math.abs(dx) <= CENTER_TOLERANCE_ENTER && Math.abs(dy) <= CENTER_TOLERANCE_ENTER
        val hasExitedCenter = Math.abs(dx) > CENTER_TOLERANCE_EXIT || Math.abs(dy) > CENTER_TOLERANCE_EXIT

        if (isCentered) {
            if (hasExitedCenter) {
                isCentered = false
            } else {
                return Direction.FOUND
            }
        } else {
            if (isNowCentered) {
                isCentered = true
                return Direction.FOUND
            }
        }

        return if (Math.abs(dx) > Math.abs(dy)) {
            if (dx < 0) Direction.LEFT else Direction.RIGHT
        } else {
            if (dy < 0) Direction.UP else Direction.DOWN
        }
    }
}
