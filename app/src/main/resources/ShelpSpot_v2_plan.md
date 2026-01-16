Based on the analysis of Product_spec.txt, technical_design_doc.txt, and recipe.txt, the current application relies on OpenCV ORB (Oriented FAST and Rotated BRIEF) feature matching combined with RANSAC Homography.
Problem Analysis of Current Architecture
1.
Performance Bottleneck: The VisionEngine computes ORB features for the entire camera frame and matches them against multiple reference images every frame. This is CPU-intensive (O(N*M) complexity).
2.
Accuracy Issues: ORB is sensitive to lighting changes and motion blur. RANSAC requires a minimum number of "good matches" (inliers), which often fails if the product is partially occluded or at a steep angle.
3.
Jittery Guidance: Homography calculation can "jump" wildly frame-to-frame, causing confusing audio cues for a blind user.
The Solution: MediaPipe Integration Plan
To improve speed and accuracy while keeping the User-Defined Product (Few-Shot Learning) requirement, we will implement a Two-Stage Pipeline using Google MediaPipe.
Instead of matching features across the whole screen, we will use MediaPipe to find potential objects (Region Proposals) and then verify them using Image Embeddings.
Detailed Integration Plan
1. Architecture Changes

| Component | Current (OpenCV Only) | Proposed (MediaPipe + OpenCV) | 
| :--- | :--- | :--- | 
| Detection | Feature Matching on full frame | MediaPipe Object Detector (Generic) | 
| Identification | ORB Descriptors (Binary) | MediaPipe Image Embedder (Float Vectors) | 
| Tracking | RANSAC Re-calculation | MediaPipe Box Tracker (Optical Flow) | 
| Storage | .kp / .desc files | .emb (Float array) files |

2. Dependency Updates
   File: build.gradle Add the MediaPipe Tasks Vision library. It is open-source (Apache 2.0) and runs locally.
   Gradle
   dependencies {
   implementation 'com.google.mediapipe:tasks-vision:0.10.14'
   // Keep OpenCV for basic image manipulation (cropping/rotating)
   implementation project(':opencv')
   }
3. Data Model Refactor
   The current ReferenceFeatures stores ORB data. We need to change this to store Embeddings.
   File: app/src/main/resources/technical_design_doc.txt (Update) Entity: ReferenceEmbedding
   Kotlin
   data class ReferenceEmbedding(
   val referenceImageId: Long, // FK
   val embedding: FloatArray   // 1024-dim vector from MediaPipe
   )
   Storage Contract:
   •
   Instead of saving .desc (binary Mat), save a float array (serialized as a binary file or JSON) representing the visual "fingerprint" of the user's reference photo.
4. The New Vision Pipeline (Step-by-Step)
   This replaces the logic in VisionEngine.kt.
   Goal: Identify Target Product X among clutter.
   Prerequisites (Assets):
   •
   Model A: efficientdet_lite0.tflite (Generic Object Detector). Detects "packaging", "bottles", "boxes".
   •
   Model B: mobilenet_v3_large.tflite (Image Embedder). Extracts features.
   Stage A: Reference Loading (The "Add Product" Flow)
   When the user captures a reference photo:
1.
Run MediaPipe Object Detector on the photo to find the product's bounding box automatically (Auto-crop).
2.
Pass this crop to the MediaPipe Image Embedder.
3.
Save the resulting Feature Vector to local storage (ReferenceEmbedding).
Stage B: The Scan Loop (Real-time)
Step 1: Region Proposal (Speed)
•
Input: Camera Frame.
•
Action: Run ObjectDetector (Generic).
•
Result: It returns a list of Bounding Boxes (ROIs) for all objects on the shelf.
•
Optimization: This runs efficiently on the Android GPU/NPU via MediaPipe delegates.
Step 2: Vector Matching (Accuracy)
•
Action: For each detected Bounding Box:
i.
Crop the frame to this box (using OpenCV submat).
ii.
Run ImageEmbedder on the crop to get a live vector.
iii.
Compute Cosine Similarity between the live vector and the loaded ReferenceEmbedding vectors of the target product.
•
Logic:
Kotlin
val similarity = cosineSimilarity(liveVector, targetVector)
if (similarity > 0.85) { // Threshold needs tuning
return Match(box, similarity)
}
Step 3: Temporal Tracking (Stability)
•
Action: Once a match is found (Similarity > 0.85), stop running Step 1 & 2 every frame.
•
Switch Mode: Hand the Bounding Box to the MediaPipe Box Tracker.
•
Logic: The tracker follows the object using pixel optical flow (extremely fast).
•
Re-Verification: Every 30 frames (or if tracking confidence drops), run Step 2 again to ensure we are still tracking the correct item.
5. Code Implementation Strategy (For the AI Agent)
   Class: VisionEngine.kt
   Kotlin
   class VisionEngine(context: Context) {

   private var objectDetector: ObjectDetector
   private var imageEmbedder: ImageEmbedder
   private var targetEmbeddings: List<FloatArray> = emptyList()

   init {
   // Initialize MediaPipe Tasks
   val baseOptions = BaseOptions.builder().setModelAssetPath("efficientdet_lite0.tflite").build()
   val options = ObjectDetectorOptions.builder()
   .setBaseOptions(baseOptions)
   .setRunningMode(RunningMode.IMAGE) // Use IMAGE mode for manual pipeline control
   .setMaxResults(5)
   .build()
   objectDetector = ObjectDetector.createFromOptions(context, options)

        // Initialize Embedder similarly...
   }

   fun loadTargetProduct(embeddings: List<FloatArray>) {
   this.targetEmbeddings = embeddings
   }

   fun processFrame(bitmap: Bitmap): DetectionResult? {
   // 1. Detect generic objects
   val mpImage = MPImage.createFromBitmap(bitmap)
   val detectionResult = objectDetector.detect(mpImage)

        // 2. Iterate and Verify
        for (detection in detectionResult.detections()) {
            val bbox = detection.boundingBox()
            val crop = cropBitmap(bitmap, bbox)
            
            val liveEmbedding = imageEmbedder.embed(crop)
            
            // 3. Match against Target
            val score = findBestMatch(liveEmbedding, targetEmbeddings)
            
            if (score > THRESHOLD) {
                return DetectionResult(bbox, score)
            }
        }
        return null
   }
   }
   Show full code block
6. Addressing "ShelfSpot" Specific Constraints
   •
   Offline/Local: Both efficientdet_lite0 and mobilenet_v3 run entirely on-device. No internet required.
   •
   Tone Guidance: The output of the new pipeline is a RectF (Bounding Box), just like the old pipeline. The existing GuidanceController (which calculates offsets for Left/Right tones) does not need to change. It just receives a more stable bounding box.
   •
   Blind User UX:
   ◦
   Issue: If the user points the camera at a bad angle, generic object detection might fail.
   ◦
   Mitigation: Implement a "Scanning" tone that changes pitch based on the number of generic objects detected. This tells the user "I see objects, but not the one you want," vs "I see nothing (aim at the shelf)."
7. Migration Checklist
1.
Download Models: Get efficientdet_lite0.tflite and mobilenet_v3_small.tflite from MediaPipe Model Maker or TensorFlow Hub.
2.
Asset Folder: Place models in app/src/main/assets/.
3.
Refactor ProductEditActivity: Change the "Processing..." step to generate Embeddings instead of ORB features.
4.
Refactor ScanActivity: Swap the VisionEngine implementation.
5.
Testing: Measure inference time. Target should be < 50ms per frame on a Pixel 4 equivalent.