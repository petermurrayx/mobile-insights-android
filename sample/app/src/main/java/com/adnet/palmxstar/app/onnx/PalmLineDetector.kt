package com.example.palmistryshowcase.onnx

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import kotlin.math.exp

private const val MODEL_INPUT_SIZE = 640
private const val CONFIDENCE_THRESHOLD = 0.25f
private const val KEYPOINT_THRESHOLD = 0.5f

data class PalmLine(
    val label: String,
    val confidence: Float,
    val box: RectF,
    val keypoints: List<PointF>,
    val classId: Int  // ✅ FIX: Added class ID for consistent color mapping
)

data class PalmDetectionResult(
    val lines: List<PalmLine>,
    val annotatedBitmap: Bitmap
)

class PalmLineDetector private constructor(
    private val environment: OrtEnvironment,
    private val session: OrtSession
) {

    companion object {
        @Volatile
        private var INSTANCE: PalmLineDetector? = null

        fun getInstance(context: Context): PalmLineDetector {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDetector(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDetector(context: Context): PalmLineDetector {
            val env = OrtEnvironment.getEnvironment()
            val options = OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            }
            val modelBytes = context.assets.open("palm_lines.onnx").use { it.readBytes() }
            val session = env.createSession(modelBytes, options)
            return PalmLineDetector(env, session)
        }
    }

    suspend fun detect(bitmap: Bitmap): PalmDetectionResult = withContext(Dispatchers.Default) {
        val (inputData, scaleX, scaleY) = preprocess(bitmap)

        val lines = runInference(inputData).let { raw ->
            postProcess(raw, scaleX, scaleY)
        }

        val annotated = drawOverlay(bitmap, lines)
        PalmDetectionResult(lines = lines, annotatedBitmap = annotated)
    }

    private fun preprocess(bitmap: Bitmap): Triple<FloatArray, Float, Float> {
        val resized = Bitmap.createScaledBitmap(bitmap, MODEL_INPUT_SIZE, MODEL_INPUT_SIZE, true)
        val scaleX = bitmap.width / MODEL_INPUT_SIZE.toFloat()
        val scaleY = bitmap.height / MODEL_INPUT_SIZE.toFloat()

        val chwData = FloatArray(3 * MODEL_INPUT_SIZE * MODEL_INPUT_SIZE)
        val pixels = IntArray(MODEL_INPUT_SIZE * MODEL_INPUT_SIZE)
        resized.getPixels(pixels, 0, MODEL_INPUT_SIZE, 0, 0, MODEL_INPUT_SIZE, MODEL_INPUT_SIZE)

        for (y in 0 until MODEL_INPUT_SIZE) {
            for (x in 0 until MODEL_INPUT_SIZE) {
                val pixel = pixels[y * MODEL_INPUT_SIZE + x]
                val r = ((pixel shr 16) and 0xFF) / 255f
                val g = ((pixel shr 8) and 0xFF) / 255f
                val b = (pixel and 0xFF) / 255f

                val index = y * MODEL_INPUT_SIZE + x
                chwData[index] = r
                chwData[MODEL_INPUT_SIZE * MODEL_INPUT_SIZE + index] = g
                chwData[2 * MODEL_INPUT_SIZE * MODEL_INPUT_SIZE + index] = b
            }
        }

        resized.recycle()
        return Triple(chwData, scaleX, scaleY)
    }

    private fun runInference(inputData: FloatArray): FloatArray {
        val inputName = session.inputNames.first()
        val outputName = session.outputNames.first()

        val buffer = FloatBuffer.allocate(inputData.size)
        buffer.put(inputData)
        buffer.rewind()

        val shape = longArrayOf(1, 3, MODEL_INPUT_SIZE.toLong(), MODEL_INPUT_SIZE.toLong())

        OnnxTensor.createTensor(environment, buffer, shape).use { tensor ->
            session.run(mapOf(inputName to tensor)).use { outputs ->
                val outputValue = outputs[outputName]?.get()
                    ?: outputs.iterator().next().value

                val outputTensor = outputValue as OnnxTensor
                outputTensor.use { tensorValue ->
                    val outBuffer = tensorValue.floatBuffer
                    val result = FloatArray(outBuffer.remaining())
                    outBuffer.get(result)
                    return result
                }
            }
        }
    }

    private fun postProcess(output: FloatArray, scaleX: Float, scaleY: Float): List<PalmLine> {
        val rows = output.size / 36
        val lines = mutableListOf<PalmLine>()

        // ✅ FIX: YOLO class labels matching iOS
        // Class IDs: {0: 'fate', 1: 'head', 2: 'heart', 3: 'life'}
        val lineLabels = mapOf(
            0 to "Fate Line",
            1 to "Head Line",
            2 to "Heart Line",
            3 to "Life Line"
        )

        for (i in 0 until rows) {
            val offset = i * 36
            val confidence = sigmoid(output[offset + 4])
            if (confidence < CONFIDENCE_THRESHOLD) continue

            // ✅ FIX: Extract class ID from model output (index 5)
            val classId = output[offset + 5].toInt()

            val centerX = output[offset]
            val centerY = output[offset + 1]
            val width = output[offset + 2]
            val height = output[offset + 3]

            val left = (centerX - width / 2f) * scaleX
            val top = (centerY - height / 2f) * scaleY
            val right = (centerX + width / 2f) * scaleX
            val bottom = (centerY + height / 2f) * scaleY
            val rect = RectF(left, top, right, bottom)

            val keypoints = mutableListOf<PointF>()
            for (kp in 0 until 10) {
                val kpOffset = offset + 6 + kp * 3
                if (kpOffset + 2 >= offset + 36) break
                val kpConf = output[kpOffset + 2]
                if (kpConf < KEYPOINT_THRESHOLD) continue
                val x = output[kpOffset] * scaleX
                val y = output[kpOffset + 1] * scaleY
                keypoints.add(PointF(x, y))
            }

            val label = lineLabels[classId] ?: "Line ${classId}"
            lines.add(
                PalmLine(
                    label = label,
                    confidence = confidence,
                    box = rect,
                    keypoints = keypoints,
                    classId = classId  // ✅ FIX: Pass class ID for color mapping
                )
            )
        }

        return lines.take(4)
    }

    private fun drawOverlay(source: Bitmap, lines: List<PalmLine>): Bitmap {
        val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)

        // ✅ FIX: Class-based color mapping (matches iOS exactly)
        // YOLO model classes: {0: 'fate', 1: 'head', 2: 'heart', 3: 'life'}
        // iOS color mapping:
        // - Class 0 (fate): systemPink (Magenta)
        // - Class 1 (head): systemBlue
        // - Class 2 (heart): systemYellow
        // - Class 3 (life): systemGreen
        val palmLineColorsByClass = mapOf(
            0 to Color.parseColor("#FF2D55"),  // fate - iOS systemPink (Magenta)
            1 to Color.parseColor("#007AFF"),  // head - iOS systemBlue
            2 to Color.parseColor("#FFCC00"),  // heart - iOS systemYellow
            3 to Color.parseColor("#34C759")   // life - iOS systemGreen
        )

        lines.forEach { line ->
            // ✅ FIX: Use class ID instead of index for consistent colors
            val color = palmLineColorsByClass[line.classId] ?: Color.WHITE
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                // ✅ FIX: Increased thickness from 8f to 12f to match iOS 6.0 (accounting for density)
                strokeWidth = 12f  // iOS uses 6.0, Android needs ~2x for similar visual thickness
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.FILL
            }

            if (line.keypoints.size >= 2) {
                val path = Path().apply {
                    moveTo(line.keypoints.first().x, line.keypoints.first().y)
                    line.keypoints.drop(1).forEach { point ->
                        lineTo(point.x, point.y)
                    }
                }
                canvas.drawPath(path, linePaint)
            } else {
                canvas.drawRoundRect(line.box, 16f, 16f, linePaint)
            }

            line.keypoints.forEach { point ->
                canvas.drawCircle(point.x, point.y, 6f, pointPaint)
            }
        }

        return mutable
    }

    private fun sigmoid(x: Float): Float = (1f / (1f + exp(-x)))
}
