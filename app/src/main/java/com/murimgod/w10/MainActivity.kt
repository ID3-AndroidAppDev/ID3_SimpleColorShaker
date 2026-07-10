package com.murimgod.w10

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.murimgod.w10.ui.theme.W10Theme
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            W10Theme {
                AccelerometerApp()
            }
        }
    }
}

data class AccelData(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f)

@Composable
fun AccelerometerApp() {
    val context = LocalContext.current
    var accel by remember { mutableStateOf(AccelData()) }
    var plotHistory by remember { mutableStateOf(listOf<Float>()) }
    var bufX by remember { mutableStateOf(listOf<Float>()) }
    var bufY by remember { mutableStateOf(listOf<Float>()) }
    var bufZ by remember { mutableStateOf(listOf<Float>()) }
    val N = 10

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                accel = AccelData(x, y, z)
                plotHistory = (plotHistory + x).takeLast(100)


                val newBufX = bufX + x
                val newBufY = bufY + y
                val newBufZ = bufZ + z


                bufX = if (newBufX.size > N) newBufX.drop(1) else newBufX
                bufY = if (newBufY.size > N) newBufY.drop(1) else newBufY
                bufZ = if (newBufZ.size > N) newBufZ.drop(1) else newBufZ
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Ex1: Read", "Ex2: Plot", "Ex3: Color", "Ex4: Filter")

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, title ->
                    NavigationBarItem(
                        selected = selectedTab == i,
                        onClick = { selectedTab = i },
                        label = { Text(title, fontSize = 11.sp) },
                        icon = {}
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> Exercise1(accel)
                1 -> Exercise2(accel.x, plotHistory)
                2 -> Exercise3(accel)
                3 -> Exercise4(accel, bufX, bufY, bufZ)
            }
        }
    }
}

// Exercise 1: Show real-time accelerometer readings
@Composable
fun Exercise1(accel: AccelData) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Accelerometer Readings", fontSize = 22.sp)
        Spacer(Modifier.height(32.dp))
        ReadingRow("X", accel.x)
        Spacer(Modifier.height(12.dp))
        ReadingRow("Y", accel.y)
        Spacer(Modifier.height(12.dp))
        ReadingRow("Z", accel.z)
    }
}

@Composable
fun ReadingRow(axis: String, value: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$axis:", fontSize = 20.sp, modifier = Modifier.width(32.dp))
        Spacer(Modifier.width(16.dp))
        Text("${"%.4f".format(value)} m/s²", fontSize = 20.sp)
    }
}

// Exercise 2: Line chart of X-axis
@Composable
fun Exercise2(x: Float, history: List<Float>) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("X-axis Line Chart", fontSize = 20.sp)
        Spacer(Modifier.height(4.dp))
        Text("X: ${"%.4f".format(x)} m/s²")
        Spacer(Modifier.height(12.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(Color(0xFFF0F0F0))
        ) {
            val w = size.width
            val h = size.height
            val mid = h / 2f
            val scale = h / 2f / 12f  // ±12 m/s² full range

            // center axis
            drawLine(Color.Gray, Offset(0f, mid), Offset(w, mid), strokeWidth = 1.5f)

            if (history.size >= 2) {
                val step = w / 99f
                for (i in 1 until history.size) {
                    drawLine(
                        color = Color.Blue,
                        start = Offset((i - 1) * step, mid - history[i - 1] * scale),
                        end   = Offset(i * step,       mid - history[i]     * scale),
                        strokeWidth = 2f
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// Exercise 3: Background color from tri-axial readings
@Composable
fun Exercise3(accel: AccelData) {
    val r = (abs(accel.x) / 10f).coerceIn(0f, 1f)
    val g = (abs(accel.y) / 10f).coerceIn(0f, 1f)
    val b = (abs(accel.z) / 10f).coerceIn(0f, 1f)
    val bg = Color(r, g, b)

    Box(
        Modifier
            .fillMaxSize()
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text("RGB from Accelerometer", fontSize = 20.sp, color = Color.White)
            Spacer(Modifier.height(16.dp))
            Text(
                "R=${(r * 255).toInt()}  G=${(g * 255).toInt()}  B=${(b * 255).toInt()}",
                fontSize = 18.sp,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "X=${"%.2f".format(accel.x)}  Y=${"%.2f".format(accel.y)}  Z=${"%.2f".format(accel.z)}",
                color = Color.White
            )
        }
    }
}

// Exercise 4: Moving average filter + magnitude threshold
@Composable
fun Exercise4(
    accel: AccelData,
    bufX: List<Float>,
    bufY: List<Float>,
    bufZ: List<Float>
) {
    // Step 3: moving average = sum of buffer / buffer size
    val sumX = bufX.sum()
    val sumY = bufY.sum()
    val sumZ = bufZ.sum()
    val n = bufX.size.coerceAtLeast(1)
    val fx = sumX / n
    val fy = sumY / n
    val fz = sumZ / n

    // Step 4: vector magnitude from filtered values
    val magnitude = sqrt(fx * fx + fy * fy + fz * fz)

    // Step 5: threshold check
    val triggered = magnitude > 15f
    val bg = if (triggered) Color.Red else Color.White
    val fg = if (triggered) Color.White else Color.Black

    Column(
        Modifier
            .fillMaxSize()
            .background(bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Sensing Pipeline  (N=${bufX.size}/10)", fontSize = 20.sp, color = fg)
        Spacer(Modifier.height(16.dp))

        // Raw readings
        Text("1. Raw readings:", fontSize = 14.sp, color = fg)
        Text(
            "X=${"%.2f".format(accel.x)}  Y=${"%.2f".format(accel.y)}  Z=${"%.2f".format(accel.z)}",
            color = fg
        )
        Spacer(Modifier.height(10.dp))

        // Buffer contents (last N values of X)
        Text("2. Buffer X (last ${bufX.size} values):", fontSize = 14.sp, color = fg)
        Text(
            bufX.joinToString(", ") { "%.1f".format(it) },
            fontSize = 11.sp,
            color = fg
        )
        Spacer(Modifier.height(10.dp))

        // Average formula shown explicitly
        Text("3. Moving average = sum / N:", fontSize = 14.sp, color = fg)
        Text(
            "X: ${"%.2f".format(sumX)} / $n = ${"%.2f".format(fx)}",
            color = fg
        )
        Text(
            "Y: ${"%.2f".format(sumY)} / $n = ${"%.2f".format(fy)}",
            color = fg
        )
        Text(
            "Z: ${"%.2f".format(sumZ)} / $n = ${"%.2f".format(fz)}",
            color = fg
        )
        Spacer(Modifier.height(10.dp))

        // Magnitude formula
        Text("4. Magnitude = √(fx² + fy² + fz²):", fontSize = 14.sp, color = fg)
        Text(
            "= √(${"%.2f".format(fx*fx)} + ${"%.2f".format(fy*fy)} + ${"%.2f".format(fz*fz)})",
            color = fg
        )
        Text("= ${"%.2f".format(magnitude)} m/s²", fontSize = 18.sp, color = fg)
        Spacer(Modifier.height(16.dp))

        // Threshold result
        Text(
            if (triggered) "MOTION DETECTED!  (> 15)" else "Calm  (< 15 m/s²)",
            fontSize = 22.sp,
            color = fg
        )
    }
}
