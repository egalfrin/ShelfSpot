package com.shelfspot.vision

import android.graphics.BitmapFactory
import com.shelfspot.config.Config
import com.shelfspot.data.repo.ProductRepository
import com.shelfspot.storage.FeatureStore
import com.shelfspot.vision.model.DetectionResult
import com.shelfspot.vision.model.RefTemplate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfKeyPoint
import org.opencv.features2d.ORB
import org.opencv.imgproc.Imgproc

class VisionEngineImpl(
    private val productRepository: ProductRepository,
    private val featureStore: FeatureStore,
    private val orbExtractor: OrbExtractor,
    private val templateMatcher: TemplateMatcher,
    private val scope: CoroutineScope
) : VisionEngine {

    private val orb = ORB.create(Config.ORB_FRAME_NFEATURES, 1.2f, 8, 31, 0, 2, ORB.HARRIS_SCORE, 31, 20)
    private var templates = listOf<RefTemplate>()

    override fun loadTemplates(productId: Long) {
        scope.launch(Dispatchers.IO) {
            val images = productRepository.getImagesForProduct(productId)
            val loadedTemplates = mutableListOf<RefTemplate>()
            val templateOrb = ORB.create(Config.ORB_REF_NFEATURES, 1.2f, 8, 31, 0, 2, ORB.HARRIS_SCORE, 31, 20)

            images.forEach { image ->
                var features = featureStore.loadFeatures(image.id)
                if (features == null) {
                    val bmp = BitmapFactory.decodeFile(image.filePath)
                    val mat = Mat()
                    Utils.bitmapToMat(bmp, mat)
                    Imgproc.cvtColor(mat, mat, Imgproc.COLOR_RGBA2GRAY)
                    val (keypointsMat, descriptors) = orbExtractor.extract(mat, templateOrb)
                    val keypoints = KeyPointConverter.toList(keypointsMat)
                    featureStore.saveFeatures(image.id, keypoints, descriptors)
                    mat.release()
                    keypointsMat.release()
                    features = keypoints to descriptors
                }

                val keypoints = features.first
                val descriptors = features.second
                if (descriptors is Mat) {
                    loadedTemplates.add(
                        RefTemplate(image.id, image.width, image.height, keypoints, descriptors)
                    )
                }
            }
            templates = loadedTemplates
        }
    }

    override fun processFrame(gray: Mat, frameW: Int, frameH: Int): DetectionResult? {
        if (templates.isEmpty()) return null

        val (frameKeypointsMat, frameDescriptors) = orbExtractor.extract(gray, orb)
        val result = templateMatcher.match(frameKeypointsMat, frameDescriptors, templates)

        frameKeypointsMat.release()
        frameDescriptors.release()
        return result
    }

    override fun release() {
        templates.forEach { it.descriptors.release() }
        templates = emptyList()
    }
}
