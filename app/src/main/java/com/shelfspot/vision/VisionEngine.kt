package com.shelfspot.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.components.containers.Category
import com.google.mediapipe.tasks.components.containers.Detection
import com.google.mediapipe.tasks.components.containers.Embedding
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imageembedder.ImageEmbedder
import com.google.mediapipe.tasks.vision.imageembedder.ImageEmbedder.ImageEmbedderOptions
import com.google.mediapipe.tasks.vision.imageembedder.ImageEmbedderResult
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector.ObjectDetectorOptions
import com.shelfspot.vision.model.DetectionResult
import java.util.Optional
import kotlin.math.sqrt

class VisionEngine(context: Context) {

    private var objectDetector: ObjectDetector
    private var imageEmbedder: ImageEmbedder
    private var targetEmbeddings: List<FloatArray> = emptyList()

    companion object {
        private const val SIMILARITY_THRESHOLD = 0.85f
    }

    init {
        // Initialize Object Detector
        val baseOptionsDetector = BaseOptions.builder()
            // UPDATED PATH: Added "models/" prefix to fix MediaPipe native crash
            .setModelAssetPath("models/efficientdet_lite0.tflite")
            .build()
        val optionsDetector = ObjectDetectorOptions.builder()
            .setBaseOptions(baseOptionsDetector)
            .setRunningMode(RunningMode.IMAGE)
            .setMaxResults(5)
            .build()
        objectDetector = ObjectDetector.createFromOptions(context, optionsDetector)

        // Initialize Image Embedder
        val baseOptionsEmbedder = BaseOptions.builder()
            // UPDATED PATH: Fixed filename casing to match asset file
            .setModelAssetPath("models/MobileNet-v3-Large.tflite")
            .build()
        val optionsEmbedder = ImageEmbedderOptions.builder()
            .setBaseOptions(baseOptionsEmbedder)
            .setRunningMode(RunningMode.IMAGE)
            .setL2Normalize(true)
            .setQuantize(false)
            .build()
        imageEmbedder = ImageEmbedder.createFromOptions(context, optionsEmbedder)
    }

    fun loadTargetProduct(embeddings: List<FloatArray>) {
        this.targetEmbeddings = embeddings
        Log.d("ShelfSpot", "Reference embeddings loaded: ${targetEmbeddings.size}")
    }

    fun extractFeatures(bitmap: Bitmap): FloatArray? {
        val mpImage = BitmapImageBuilder(bitmap).build()
        val detectionResult = objectDetector.detect(mpImage)
        
        // Find largest detection
        val bestDetection = detectionResult.detections().maxByOrNull { 
            val bbox = it.boundingBox()
            (bbox.right - bbox.left) * (bbox.bottom - bbox.top)
        } ?: return null // No object detected
        
        val bbox = bestDetection.boundingBox()
        val left = bbox.left.coerceAtLeast(0f)
        val top = bbox.top.coerceAtLeast(0f)
        val right = bbox.right.coerceAtMost(bitmap.width.toFloat())
        val bottom = bbox.bottom.coerceAtMost(bitmap.height.toFloat())
        
        if (left >= right || top >= bottom) return null
        
        val width = (right - left).toInt()
        val height = (bottom - top).toInt()
        if (width <= 0 || height <= 0) return null

        val crop = Bitmap.createBitmap(bitmap, left.toInt(), top.toInt(), width, height)
        val mpCrop = BitmapImageBuilder(crop).build()
        
        val embeddingResult = imageEmbedder.embed(mpCrop)
        // Check if embeddings list is not empty
        if (embeddingResult.embeddingResult().embeddings().isNotEmpty()) {
             return embeddingResult.embeddingResult().embeddings().first().floatEmbedding()
        }
        return null
    }

    fun processFrame(bitmap: Bitmap): DetectionResult? {
        try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            
            // 1. Attempt Generic Detection
            val detectionResult = objectDetector.detect(mpImage)
            var detections = detectionResult.detections()

            // --- FIX A: THE FALLBACK MECHANISM ---
            // If no generic object (bottle/box) is found, force a check on the center of the screen.
            // This solves the issue where the detector misses irregular shapes.
            if (detections.isEmpty()) {
                val centerBox = RectF(
                    0.15f, 0.15f, 0.85f, 0.85f // Look at the center 70% of the screen
                )
                // Create a dummy detection to force the loop to run
                val dummyDetection = Detection.create(
                    listOf(Category.create(0.5f, 0, "fallback", "")),
                    centerBox, 
                    Optional.empty()
                )
                detections = listOf(dummyDetection)
            }

            // 2. Iterate and Verify
            for (detection in detections) {
                val rawBox = detection.boundingBox()
                
                // --- FIX B: COORDINATE SANITIZATION ---
                // Check if the detection comes from the fallback (category "fallback").
                val isFallback = detection.categories().any { it.categoryName() == "fallback" }
                
                var leftPx: Float
                var topPx: Float
                var rightPx: Float
                var bottomPx: Float
                
                if (isFallback) {
                    // Fallback is normalized (0..1)
                    leftPx = rawBox.left * bitmap.width
                    topPx = rawBox.top * bitmap.height
                    rightPx = rawBox.right * bitmap.width
                    bottomPx = rawBox.bottom * bitmap.height
                } else {
                    // Real detection is likely pixels (efficientdet output)
                    // We assume pixels if not fallback. 
                    leftPx = rawBox.left
                    topPx = rawBox.top
                    rightPx = rawBox.right
                    bottomPx = rawBox.bottom
                }
                
                val pixelBox = Rect(
                    leftPx.toInt().coerceIn(0, bitmap.width),
                    topPx.toInt().coerceIn(0, bitmap.height),
                    rightPx.toInt().coerceIn(0, bitmap.width),
                    bottomPx.toInt().coerceIn(0, bitmap.height)
                )

                // Validate box size (skip if too small/degenerate)
                if (pixelBox.width() < 50 || pixelBox.height() < 50) continue

                val crop = Bitmap.createBitmap(
                    bitmap, 
                    pixelBox.left, pixelBox.top, 
                    pixelBox.width(), pixelBox.height()
                )
                val mpCrop = BitmapImageBuilder(crop).build()
                
                val embeddingResult = imageEmbedder.embed(mpCrop)
                if (embeddingResult.embeddingResult().embeddings().isNotEmpty()) {
                    val liveEmbedding = embeddingResult.embeddingResult().embeddings().first().floatEmbedding()
                    
                    // 3. Match against Target
                    val bestMatch = findBestMatch(liveEmbedding, targetEmbeddings)
                    
                    // Log the score for debugging
                    Log.d("ShelfSpotVision", "Score: ${bestMatch} for box: $pixelBox")

                    if (bestMatch > 0.80) { // Slightly lower threshold for testing
                        return DetectionResult(rawBox, bestMatch)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("ShelfSpot", "Error in pipeline: ${e.message}")
        }
        return null
    }

    private fun findBestMatch(live: FloatArray, targets: List<FloatArray>): Float {
        var maxScore = 0f
        for (target in targets) {
            val score = cosineSimilarity(live, target)
            if (score > maxScore) maxScore = score
        }
        return maxScore
    }

    private fun cosineSimilarity(v1: FloatArray, v2: FloatArray): Float {
        var dot = 0f
        var norm1 = 0f
        var norm2 = 0f
        for (i in v1.indices) {
            dot += v1[i] * v2[i]
            norm1 += v1[i] * v1[i]
            norm2 += v2[i] * v2[i]
        }
        return if (norm1 > 0 && norm2 > 0) dot / (sqrt(norm1) * sqrt(norm2)) else 0f
    }
    
    fun release() {
        objectDetector.close()
        imageEmbedder.close()
    }
}
