package tw.edu.pu.csim.peichi.s411403320

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tw.edu.pu.csim.peichi.s411403320.ui.theme.S411403320Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 強制設定為橫向螢幕 (16:9)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContent {
            S411403320Theme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AnimalDoodleScreen()
                }
            }
        }
    }
}

@Composable
fun AnimalDoodleScreen() {
    // 動物圖片資源列表
    val animalImages = listOf(
        R.drawable.fish,
        R.drawable.sheep,
        R.drawable.dove
    )

    // 最外層用 Row 分成左右兩區
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        // ========== 左側區域 ==========
        Column(
            modifier = Modifier
                .weight(1f) // 佔左側比例
                .fillMaxHeight()
                .padding(end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "動物塗鴉 (張珮琪)",
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "上下捲動，點選動物",
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            // 可上下捲動的動物列表
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(animalImages) { imageRes ->
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = null,
                        modifier = Modifier
                            .size(120.dp) // 依模擬器大小微調
                    )
                }
            }
        }

        // ========== 右側區域 ==========
        Column(
            modifier = Modifier
                .weight(2.5f) // 佔右側較大比例
                .fillMaxHeight()
        ) {
            // 右上方工具列：按鈕 + 提示文字
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = { /* 第三、四題再寫功能 */ }) {
                    Text(text = "辨識")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { /* 第三、四題再寫功能 */ }) {
                    Text(text = "清除")
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "請在畫布塗鴉，再按「辨識」",
                    fontSize = 14.sp
                )
            }

            // 右下方畫布區 (藍色框框)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .border(width = 3.dp, color = Color.Blue)
            ) {
                // 第四題自由塗鴉會在這裡繪圖
            }
        }
    }
}
