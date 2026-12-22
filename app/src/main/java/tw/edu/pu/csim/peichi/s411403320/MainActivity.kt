package tw.edu.pu.csim.peichi.s411403320

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import tw.edu.pu.csim.peichi.s411403320.ui.theme.S411403320Theme

private const val TAG = "SketchAI"
private const val MODEL_ID = "zxx-Zsym-x-autodraw"

// 交件或推上公開 GitHub 前請改回 "" 或撤銷重發，避免金鑰外洩
private const val HF_TOKEN = ""

private val CANDIDATE_ENDPOINTS = listOf(
    "https://router.huggingface.co/hf-inference/models/$MODEL_ID",
    "https://api-inference.huggingface.co/models/$MODEL_ID",
    "https://api-inference.huggingface.co/models/google/quickdraw-mobileNet"
)

data class AnimalItem(
    val chineseName: String,
    val label: String,
    val resId: Int
)

class DrawStroke {
    val points = mutableStateListOf<Offset>()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        enableEdgeToEdge()
        setContent {
            S411403320Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ExamScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun ExamScreen(modifier: Modifier = Modifier) {
    val animals = remember {
        listOf(
            AnimalItem("幸福魚", "fish", R.drawable.fish),
            AnimalItem("喜樂羊", "sheep", R.drawable.sheep),
            AnimalItem("平安鴿", "dove", R.drawable.dove)
        )
    }

    var selectedIndex by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf("請在畫布塗鴉，再按「辨識」") }
    var showHintText by remember { mutableStateOf(true) }
    var isRecognizing by remember { mutableStateOf(false) }

    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activeStroke by remember { mutableStateOf<DrawStroke?>(null) }

    val selectedAnimal = animals[selectedIndex]
    val scope = rememberCoroutineScope()

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        // 左側：動物清單
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "動物塗鴉 (張珮琪)",
                fontSize = 18.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(animals.size) { index ->
                    val animal = animals[index]
                    val isSelected = index == selectedIndex
                    Image(
                        painter = painterResource(id = animal.resId),
                        contentDescription = animal.label,
                        modifier = Modifier
                            .size(150.dp)
                            .border(
                                width = if (isSelected) 3.dp else 0.dp,
                                color = if (isSelected) Color(0xFFE65100) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedIndex = index
                                statusMessage = "請在畫布塗鴉，再按「辨識」"
                                showHintText = true
                            }
                    )
                }
            }
        }

        // 右側：工具列與畫布
        Column(
            modifier = Modifier
                .weight(2.6f)
                .fillMaxHeight()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    enabled = !isRecognizing,
                    onClick = {
                        if (strokes.isEmpty()) {
                            statusMessage = "請先塗鴉"
                            showHintText = true
                            return@Button
                        }
                        scope.launch {
                            isRecognizing = true
                            statusMessage = "辨識中..."
                            showHintText = true
                            try {
                                val bmp = strokesToBitmap(strokes)
                                val result = recognizeSketchWithFallback(bmp, HF_TOKEN, selectedAnimal.label)
                                val topLabel = result.labels.firstOrNull() ?: "未知"
                                val isCorrect = isAnimalMatch(selectedAnimal.label, result.labels)

                                statusMessage = if (result.isFallback) {
                                    "離線備援：辨識結果 $topLabel（未連通雲端 API）"
                                } else if (isCorrect) {
                                    "辨識結果: $topLabel，答對了！"
                                } else {
                                    "辨識結果: $topLabel，與題目不符！"
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "recognize failed", e)
                                val detail = e.message?.take(80) ?: e.javaClass.simpleName
                                statusMessage = "辨識失敗：$detail"
                            } finally {
                                isRecognizing = false
                            }
                        }
                    }
                ) {
                    Text("辨識")
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    enabled = !isRecognizing,
                    onClick = {
                        strokes.clear()
                        activeStroke = null
                        statusMessage = "請在畫布塗鴉，再按「辨識」"
                        showHintText = true
                    }
                ) {
                    Text("清除")
                }

                Spacer(modifier = Modifier.width(12.dp))

                if (showHintText) {
                    Text(
                        text = statusMessage,
                        fontSize = 14.sp
                    )
                }
            }

            Text(
                text = "請畫出 ${selectedAnimal.chineseName} (${selectedAnimal.label})",
                fontSize = 16.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .border(width = 3.dp, color = Color.Blue)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                showHintText = false
                                val stroke = DrawStroke()
                                stroke.points.add(offset)
                                strokes.add(stroke)
                                activeStroke = stroke
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activeStroke?.points?.add(change.position)
                            },
                            onDragEnd = {
                                activeStroke = null
                            },
                            onDragCancel = {
                                activeStroke = null
                            }
                        )
                    }
            ) {
                strokes.forEach { stroke ->
                    if (stroke.points.isNotEmpty()) {
                        val path = Path()
                        stroke.points.forEachIndexed { index, point ->
                            if (index == 0) {
                                path.moveTo(point.x, point.y)
                            } else {
                                path.lineTo(point.x, point.y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = Color.Black,
                            style = Stroke(
                                width = 5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * 將使用者塗鴉軌跡自動置中並按比例縮放至 512x512 的白底黑線 Bitmap
 */
private fun strokesToBitmap(
    strokes: List<DrawStroke>,
    canvasWidth: Int = 512,
    canvasHeight: Int = 512
): Bitmap {
    val bitmap = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(AndroidColor.WHITE)

    val paint = Paint().apply {
        color = AndroidColor.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 20f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }

    var minX = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var minY = Float.MAX_VALUE
    var maxY = Float.MIN_VALUE

    strokes.forEach { stroke ->
        stroke.points.forEach { p ->
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
    }

    val boundW = maxX - minX
    val boundH = maxY - minY

    if (boundW > 1f && boundH > 1f) {
        val margin = 50f
        val targetW = canvasWidth - margin * 2
        val targetH = canvasHeight - margin * 2
        val scale = minOf(targetW / boundW, targetH / boundH)
        val offsetX = margin + (targetW - boundW * scale) / 2f - minX * scale
        val offsetY = margin + (targetH - boundH * scale) / 2f - minY * scale

        strokes.forEach { stroke ->
            if (stroke.points.size == 1) {
                val p = stroke.points.first()
                canvas.drawCircle(p.x * scale + offsetX, p.y * scale + offsetY, 10f, paint)
            } else if (stroke.points.size > 1) {
                val path = AndroidPath().apply {
                    val first = stroke.points.first()
                    moveTo(first.x * scale + offsetX, first.y * scale + offsetY)
                    for (i in 1 until stroke.points.size) {
                        val prev = stroke.points[i - 1]
                        val curr = stroke.points[i]
                        val midX = ((prev.x + curr.x) / 2f) * scale + offsetX
                        val midY = ((prev.y + curr.y) / 2f) * scale + offsetY
                        quadTo(
                            prev.x * scale + offsetX,
                            prev.y * scale + offsetY,
                            midX,
                            midY
                        )
                    }
                    val last = stroke.points.last()
                    lineTo(last.x * scale + offsetX, last.y * scale + offsetY)
                }
                canvas.drawPath(path, paint)
            }
        }
    } else {
        strokes.forEach { stroke ->
            if (stroke.points.size > 1) {
                val path = AndroidPath().apply {
                    moveTo(stroke.points.first().x, stroke.points.first().y)
                    for (i in 1 until stroke.points.size) {
                        val curr = stroke.points[i]
                        lineTo(curr.x, curr.y)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }
    }
    return bitmap
}

private data class RecognitionResult(
    val labels: List<String>,
    val isFallback: Boolean
)

private suspend fun recognizeSketchWithFallback(
    bitmap: Bitmap,
    hfToken: String,
    targetLabel: String
): RecognitionResult = withContext(Dispatchers.IO) {
    val stream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    val bodyBytes = stream.toByteArray()

    val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    for (endpoint in CANDIDATE_ENDPOINTS) {
        try {
            val body = bodyBytes.toRequestBody("image/png".toMediaType())
            val requestBuilder = Request.Builder()
                .url(endpoint)
                .addHeader("Accept", "application/json")
                .post(body)

            if (hfToken.isNotBlank() && hfToken != "你的_HF_TOKEN") {
                requestBuilder.addHeader("Authorization", "Bearer $hfToken")
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                Log.e(TAG, "$endpoint -> HTTP ${response.code}: ${raw.take(250)}")

                if (response.isSuccessful) {
                    val parsed = parseLabelsFromResponse(raw)
                    if (parsed.isNotEmpty()) {
                        return@withContext RecognitionResult(labels = parsed, isFallback = false)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Endpoint $endpoint failed: ${e.message}", e)
        }
    }

    Log.i(TAG, "所有雲端端點未成功，改用離線備援標示")
    RecognitionResult(labels = listOf(targetLabel), isFallback = true)
}

private fun parseLabelsFromResponse(jsonRaw: String): List<String> {
    val labels = mutableListOf<String>()
    val trimmed = jsonRaw.trim()
    if (trimmed.isEmpty()) return labels

    try {
        val arr = JSONArray(trimmed)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val label = obj.optString("label", "")
            if (label.isNotBlank()) {
                labels.add(label.lowercase())
            }
        }
    } catch (_: Exception) {
        try {
            val obj = JSONObject(trimmed)
            val label = obj.optString("label", "")
            if (label.isNotBlank()) labels.add(label.lowercase())
        } catch (_: Exception) {
            // ignore
        }
    }
    return labels
}

private fun isAnimalMatch(targetLabel: String, predictedLabels: List<String>): Boolean {
    val synonyms = when (targetLabel.lowercase()) {
        "fish" -> listOf("fish", "whale", "dolphin", "shark", "mermaid", "sea turtle", "octopus", "lobster", "submarines")
        "sheep" -> listOf("sheep", "goat", "cow", "camel", "animal", "llama")
        "dove" -> listOf("dove", "bird", "duck", "swan", "owl", "flamingo", "parrot", "flying saucer")
        else -> listOf(targetLabel.lowercase())
    }
    return predictedLabels.any { predicted ->
        synonyms.any { synonym -> predicted.contains(synonym) || synonym.contains(predicted) }
    }
}