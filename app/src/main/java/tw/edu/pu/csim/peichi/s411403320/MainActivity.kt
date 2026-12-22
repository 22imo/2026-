package tw.edu.pu.csim.peichi.s411403320

import android.os.Bundle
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import tw.edu.pu.csim.peichi.s411403320.ui.theme.S411403320Theme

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

    var selectedIndex by remember { mutableStateOf(0) }
    var statusMessage by remember { mutableStateOf("請在畫布塗鴉，再按「辨識」") }
    var showHintText by remember { mutableStateOf(true) }

    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activeStroke by remember { mutableStateOf<DrawStroke?>(null) }

    val selectedAnimal = animals[selectedIndex]

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        // 左側：可上下捲動並點選的動物清單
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
                itemsIndexed(animals) { index, animal ->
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

        // 右側：按鈕、提示文字、目標動物名稱、藍色外框畫布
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
                Button(onClick = {
                    if (strokes.isEmpty()) {
                        statusMessage = "請先塗鴉"
                        showHintText = true
                    } else {
                        // 第五題接辨識模型
                    }
                }) {
                    Text("辨識")
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(onClick = {
                    strokes.clear()
                    activeStroke = null
                    statusMessage = "請在畫布塗鴉，再按「辨識」"
                    showHintText = true
                }) {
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
                                val newStroke = DrawStroke().apply {
                                    points.add(offset)
                                }
                                strokes.add(newStroke)
                                activeStroke = newStroke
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
                val strokeStyle = Stroke(
                    width = 10f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                strokes.forEach { stroke ->
                    if (stroke.points.size == 1) {
                        val p = stroke.points.first()
                        drawCircle(
                            color = Color.Black,
                            radius = 5f,
                            center = p
                        )
                    } else if (stroke.points.size > 1) {
                        val path = Path().apply {
                            moveTo(stroke.points.first().x, stroke.points.first().y)
                            for (i in 1 until stroke.points.size) {
                                val prev = stroke.points[i - 1]
                                val curr = stroke.points[i]
                                val midX = (prev.x + curr.x) / 2f
                                val midY = (prev.y + curr.y) / 2f
                                quadraticTo(prev.x, prev.y, midX, midY)
                            }
                            val last = stroke.points.last()
                            lineTo(last.x, last.y)
                        }
                        drawPath(
                            path = path,
                            color = Color.Black,
                            style = strokeStyle
                        )
                    }
                }
            }
        }
    }
}