package com.example.ia4_gyroball

import android.annotation.SuppressLint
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import com.example.ia4_gyroball.ui.theme.IA4_gyroballTheme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            IA4_gyroballTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { _ ->
                    GyroBallGame()
                }
            }
        }
    }
}

data class Obstacle(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun toRect(): Rect = Rect(left, top, right, bottom)
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun GyroBallGame() {
    val context = LocalContext.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val gyroscope = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    }

    var gyroX by remember { mutableStateOf(0f) }
    var gyroY by remember { mutableStateOf(0f) }

    DisposableEffect(sensorManager, gyroscope) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event?.sensor?.type == Sensor.TYPE_GYROSCOPE) {
                    // Gyroscope gives rotational velocity around axes.
                    // We map these into movement for the ball.
                    gyroX = event.values[0]
                    gyroY = event.values[1]
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (gyroscope != null) {
            sensorManager.registerListener(
                listener,
                gyroscope,
                SensorManager.SENSOR_DELAY_GAME
            )
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidthPx = maxWidth.value
        val screenHeightPx = maxHeight.value


        val ballRadius = 30f
        val wallThickness = 24f

        var ballX by remember { mutableStateOf(screenWidthPx * 0.12f) }
        var ballY by remember { mutableStateOf(screenHeightPx * 0.12f) }

        var velocityX by remember { mutableStateOf(0f) }
        var velocityY by remember { mutableStateOf(0f) }

        val obstacles = remember(screenWidthPx, screenHeightPx) {
            listOf(
                Obstacle(
                    left = screenWidthPx * 0.18f,
                    top = screenHeightPx * 0.18f,
                    right = screenWidthPx * 0.75f,
                    bottom = screenHeightPx * 0.23f
                ),
                Obstacle(
                    left = screenWidthPx * 0.25f,
                    top = screenHeightPx * 0.32f,
                    right = screenWidthPx * 0.30f,
                    bottom = screenHeightPx * 0.75f
                ),
                Obstacle(
                    left = screenWidthPx * 0.42f,
                    top = screenHeightPx * 0.38f,
                    right = screenWidthPx * 0.85f,
                    bottom = screenHeightPx * 0.43f
                ),
                Obstacle(
                    left = screenWidthPx * 0.55f,
                    top = screenHeightPx * 0.52f,
                    right = screenWidthPx * 0.60f,
                    bottom = screenHeightPx * 0.88f
                ),
                Obstacle(
                    left = screenWidthPx * 0.10f,
                    top = screenHeightPx * 0.82f,
                    right = screenWidthPx * 0.58f,
                    bottom = screenHeightPx * 0.87f
                )
            )
        }

        LaunchedEffect(screenWidthPx, screenHeightPx) {
            while (true) {
                val dt = 0.016f

                // Turn gyroscope input into acceleration.
                // You can tweak this number to make movement stronger/weaker.
                val accelScale = 8000f
                val friction = 0.65f

                // Mapping phone rotation to on-screen movement
                velocityX += (-gyroY) * accelScale * dt
                velocityY += (gyroX) * accelScale * dt

                velocityX *= friction
                velocityY *= friction

                var nextX = ballX + velocityX * dt
                var nextY = ballY + velocityY * dt

                // Outer walls
                nextX = nextX.coerceIn(
                    wallThickness + ballRadius,
                    screenWidthPx - wallThickness - ballRadius
                )
                nextY = nextY.coerceIn(
                    wallThickness + ballRadius,
                    screenHeightPx - wallThickness - ballRadius
                )

                // Check obstacle collision separately by axis
                val nextRectX = Rect(
                    left = nextX - ballRadius,
                    top = ballY - ballRadius,
                    right = nextX + ballRadius,
                    bottom = ballY + ballRadius
                )

                val hitX = obstacles.any { obstacle ->
                    nextRectX.overlaps(obstacle.toRect())
                }

                if (!hitX) {
                    ballX = nextX
                } else {
                    velocityX = 0f
                }

                val nextRectY = Rect(
                    left = ballX - ballRadius,
                    top = nextY - ballRadius,
                    right = ballX + ballRadius,
                    bottom = nextY + ballRadius
                )

                val hitY = obstacles.any { obstacle ->
                    nextRectY.overlaps(obstacle.toRect())
                }

                if (!hitY) {
                    ballY = nextY
                } else {
                    velocityY = 0f
                }

                delay(16L)
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Background
            drawRect(color = Color(0xFFF4F1EA))

            // Outer walls
            drawRect(
                color = Color.DarkGray,
                topLeft = Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(size.width, wallThickness)
            )
            drawRect(
                color = Color.DarkGray,
                topLeft = Offset(0f, size.height - wallThickness),
                size = androidx.compose.ui.geometry.Size(size.width, wallThickness)
            )
            drawRect(
                color = Color.DarkGray,
                topLeft = Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(wallThickness, size.height)
            )
            drawRect(
                color = Color.DarkGray,
                topLeft = Offset(size.width - wallThickness, 0f),
                size = androidx.compose.ui.geometry.Size(wallThickness, size.height)
            )

            // Obstacles
            obstacles.forEach { obstacle ->
                drawRect(
                    color = Color(0xFF7A5C3E),
                    topLeft = Offset(obstacle.left, obstacle.top),
                    size = androidx.compose.ui.geometry.Size(
                        obstacle.right - obstacle.left,
                        obstacle.bottom - obstacle.top
                    )
                )
            }

            // Goal area
            drawRect(
                color = Color(0xFFB7E4C7),
                topLeft = Offset(size.width - 120f, size.height - 120f),
                size = androidx.compose.ui.geometry.Size(70f, 70f)
            )

            // Ball
            drawCircle(
                color = Color(0xFF1976D2),
                radius = ballRadius,
                center = Offset(ballX, ballY)
            )
        }
    }
}