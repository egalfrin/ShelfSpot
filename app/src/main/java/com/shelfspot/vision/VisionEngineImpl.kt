package com.shelfspot.vision

import com.shelfspot.config.Config
import com.shelfspot.data.repo.ProductRepository
import com.shelfspot.storage.FeatureStore
import com.shelfspot.vision.model.DetectionResult
import com.shelfspot.vision.model.RefTemplate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.opencv.core.Mat
import org.opencv.features2d.ORB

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

            images.forEach { image ->
                val features = featureStore.loadFeatures(image.id)
                if (features != null) {
                    val keypoints = features.first
                    val descriptors = features.second as? Mat
                    if (descriptors != null) {
                        loadedTemplates.add(
                            RefTemplate(image.id, image.width, image.height, keypoints, descriptors)
                        )
                    }
                } else {
                    // In a real app, you would load the image, compute features,
                    // and save them here.
                }
            }
            templates = loadedTemplates
        }
    }

    override fun processFrame(gray: Mat, frameW: Int, frameH: Int): DetectionResult? {
        if (templates.isEmpty()) return null

        val (frameKeypoints, frameDescriptors) = orbExtractor.extract(gray, orb)
        val result = templateMatcher.match(frameKeypoints as org.opencv.core.MatOfKeyPoint, frameDescriptors, templates)

        // The extract method in OrbExtractor needs to be updated to return the correct types
        // for this to compile without casting.

        (frameKeypoints as org.opencv.core.MatOfKeyPoint).release()
        frameDescriptors.release()
        return result
    }

    override fun release() {
        templates.forEach { it.descriptors.release() }
        templates = emptyList()
    }
}
