package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.DisclaimerRed
import com.example.ui.theme.DisclaimerText
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WarmCardBg

@Composable
fun DrSinthiaAvatar(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFE5E9EC), Color(0xFFC7D2D6))
                )
            )
            .border(3.dp, Color.White, CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // 1. Draw Scrub Suit shoulders (Teal Blue)
            drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(width * 0.15f, height * 1.0f)
                    quadraticTo(width * 0.2f, height * 0.7f, width * 0.5f, height * 0.7f)
                    quadraticTo(width * 0.8f, height * 0.7f, width * 0.85f, height * 1.0f)
                    close()
                },
                color = TealPrimary
            )

            // V-neck cut of scrub
            drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(width * 0.45f, height * 0.7f)
                    lineTo(width * 0.5f, height * 0.78f)
                    lineTo(width * 0.55f, height * 0.7f)
                    close()
                },
                color = Color(0xFFF1D1BD) // skin tone
            )

            // Stethoscope around neck (Silver/Grey)
            drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(width * 0.35f, height * 0.7f)
                    quadraticTo(width * 0.38f, height * 0.82f, width * 0.45f, height * 0.83f)
                    moveTo(width * 0.65f, height * 0.7f)
                    quadraticTo(width * 0.62f, height * 0.82f, width * 0.55f, height * 0.83f)
                },
                color = Color(0xFF94A3B8),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
            )
            // Stethoscope bell (Teal)
            drawCircle(
                color = TealPrimary,
                radius = 8f,
                center = Offset(width * 0.5f, height * 0.85f)
            )

            // 2. Draw Neck
            drawRect(
                color = Color(0xFFF1D1BD),
                topLeft = Offset(width * 0.42f, height * 0.55f),
                size = Size(width * 0.16f, height * 0.18f)
            )

            // 3. Draw Head / Face (Warm skin tone)
            drawCircle(
                color = Color(0xFFF9DBC8),
                radius = width * 0.23f,
                center = Offset(width * 0.5f, height * 0.42f)
            )

            // 4. Hair (Black, elegant tied back style)
            // Back hair circle
            drawCircle(
                color = Color(0xFF1E293B),
                radius = width * 0.25f,
                center = Offset(width * 0.5f, height * 0.38f)
            )
            // Front hair bangs/sides
            drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(width * 0.25f, height * 0.35f)
                    quadraticTo(width * 0.5f, height * 0.25f, width * 0.75f, height * 0.35f)
                    quadraticTo(width * 0.8f, height * 0.2f, width * 0.5f, height * 0.18f)
                    quadraticTo(width * 0.2f, height * 0.2f, width * 0.25f, height * 0.35f)
                    close()
                },
                color = Color(0xFF0F172A)
            )

            // 5. Eyes (Friendly, caring)
            drawCircle(
                color = Color(0xFF0F172A),
                radius = 4f,
                center = Offset(width * 0.42f, height * 0.42f)
            )
            drawCircle(
                color = Color(0xFF0F172A),
                radius = 4f,
                center = Offset(width * 0.58f, height * 0.42f)
            )

            // 6. Smile (Doctor's warm smile)
            drawArc(
                color = Color(0xFFDC2626),
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(width * 0.43f, height * 0.44f),
                size = Size(width * 0.14f, height * 0.08f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
            )

            // Eyebrows
            drawArc(
                color = Color(0xFF1E293B),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(width * 0.38f, height * 0.37f),
                size = Size(width * 0.08f, height * 0.03f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
            )
            drawArc(
                color = Color(0xFF1E293B),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(width * 0.54f, height * 0.37f),
                size = Size(width * 0.08f, height * 0.03f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
            )

            // Friendly blush on cheeks
            drawCircle(
                color = Color(0x33F43F5E),
                radius = 12f,
                center = Offset(width * 0.38f, height * 0.46f)
            )
            drawCircle(
                color = Color(0x33F43F5E),
                radius = 12f,
                center = Offset(width * 0.62f, height * 0.46f)
            )
        }
    }
}

@Composable
fun DisclaimerBar(modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DisclaimerRed),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("disclaimer_bar")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "সতর্কতা",
                tint = DisclaimerText,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "সতর্কতা: আমি একজন AI সহকারী। আমি কোনো ডাক্তার নই এবং কোনো ঔষধ লিখে দিই না। জরুরি প্রয়োজনে নিকটস্থ হাসপাতালে যোগাযোগ করুন।",
                color = DisclaimerText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun WaveformProgress(
    isPlaying: Boolean,
    durationText: String,
    onPlayPauseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val waveHeightMultiplier by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveform_multiplier"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(Color(0xFFE7F3F5))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Play / Pause Circle Button
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(TealPrimary)
                .clickable { onPlayPauseClick() }
                .testTag("play_pause_audio_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "থামুন" else "শুনুন",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        // Custom Soundwave Visualizer Bars
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Render 15 decorative visualizer bars
            val heights = listOf(0.4f, 0.7f, 0.3f, 0.6f, 0.9f, 0.4f, 0.8f, 0.5f, 0.9f, 0.3f, 0.7f, 0.4f, 0.6f, 0.3f, 0.5f)
            heights.forEachIndexed { index, baseHeight ->
                val barHeight = if (isPlaying) {
                    val scale = if (index % 2 == 0) waveHeightMultiplier else (1.3f - waveHeightMultiplier)
                    (baseHeight * scale).coerceIn(0.1f, 1.0f)
                } else {
                    baseHeight * 0.4f
                }
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight(barHeight)
                        .clip(CircleShape)
                        .background(if (isPlaying) TealPrimary else Color(0xFF94A3B8))
                )
            }
        }

        // Duration / Timing text
        Text(
            text = durationText,
            color = TealPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 12.dp)
        )
    }
}

@Composable
fun VoiceVisualizer(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_ripple")
    val scale1 by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple1"
    )
    val alpha1 by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_alpha1"
    )

    Box(
        modifier = modifier.size(100.dp),
        contentAlignment = Alignment.Center
    ) {
        // Ripple Ring
        Box(
            modifier = Modifier
                .size(60.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = scale1
                    scaleY = scale1
                    alpha = alpha1
                }
                .background(AccentOrange.copy(alpha = 0.4f), CircleShape)
        )

        // Center mic button
        Box(
            modifier = Modifier
                .size(60.dp)
                .background(AccentOrange, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow, // placeholder for animated speak icon
                contentDescription = "কথা বলুন",
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
