package com.eqv.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val RoyalBlue = Color(0xFF4169E1)
private val Labels = listOf("60", "230", "910", "3.6k", "14k")
private val Presets = linkedMapOf(
    "Flat" to listOf(0, 0, 0, 0, 0), "Bass" to listOf(8, 5, 0, 0, 0),
    "Treble" to listOf(0, 0, 0, 5, 8), "Vocal" to listOf(-3, 1, 5, 3, -1),
    "Rock" to listOf(5, 2, -2, 3, 5), "Pop" to listOf(-1, 3, 5, 2, -1),
    "Jazz" to listOf(4, 2, -1, 2, 4), "Classical" to listOf(3, 1, 0, 2, 3),
    "Hip-Hop" to listOf(7, 4, 0, 1, 3), "Dance" to listOf(6, 2, 1, 4, 4),
    "Acoustic" to listOf(3, 2, 2, 3, 2), "Podcast" to listOf(-5, 0, 5, 4, -2)
)

/** Shared so reopening the app shows what is really running. */
object EqState {
    var on by mutableStateOf(false)
    var boost by mutableFloatStateOf(100f)
    var preamp by mutableFloatStateOf(0f)
    var preset by mutableStateOf("Flat")
    var gains by mutableStateOf(List(5) { 0f })
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
        setContent {
            MaterialTheme(darkColorScheme(primary = RoyalBlue, onPrimary = Color.White,
                background = Color.Black, surface = Color.Black)) {
                Surface(Modifier.fillMaxSize()) { Screen() }
            }
        }
    }
}

@Composable
private fun Screen() {
    val context = LocalContext.current
    var on by EqState::on
    var boost by EqState::boost
    var preamp by EqState::preamp
    var preset by EqState::preset
    var gains by EqState::gains
    var works by remember { mutableStateOf(true) }

    LaunchedEffect(on, boost, preamp, gains) {
        works = AudioEngine.apply(on, boost, preamp, gains)
        val service = Intent(context, EqService::class.java)
        if (on && works) context.startForegroundService(service) else context.stopService(service)
    }

    Column(
        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().background(RoyalBlue, RoundedCornerShape(24.dp)).padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("EQ22 \u266B", fontSize = 30.sp, color = Color.White)
            Switch(checked = on, onCheckedChange = { on = it })
        }
        if (!works) Text("This phone did not allow the equalizer to start.")

        Text("Volume boost ${boost.roundToInt()}%")
        Slider(boost, { boost = it }, valueRange = 100f..200f)
        if (boost > 100f) Text("High volume can damage hearing and speakers.", color = Color(0xFFFFC266))

        Text("Preamp ${preamp.roundToInt()} dB")
        Slider(preamp, { preamp = it }, valueRange = -12f..12f)

        Text("5-band equalizer: $preset")
        Row(Modifier.fillMaxWidth()) {
            gains.forEachIndexed { i, g ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${g.roundToInt()}")
                    Slider(
                        value = g,
                        onValueChange = { v ->
                            gains = gains.toMutableList().also { it[i] = v }
                            preset = "Custom"
                        },
                        valueRange = -12f..12f,
                        modifier = Modifier.vertical(180)
                            .semantics { contentDescription = "${Labels[i]} hertz" }
                    )
                    Text(Labels[i])
                }
            }
        }

        Presets.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (name, values) ->
                    FilterChip(
                        selected = preset == name,
                        onClick = { preset = name; gains = values.map { it.toFloat() } },
                        label = { Text(name) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Turns a horizontal slider into a vertical one of the given height. */
private fun Modifier.vertical(length: Int) = this
    .layout { measurable, _ ->
        val w = length.dp.roundToPx()
        val h = 48.dp.roundToPx()
        val p = measurable.measure(Constraints.fixed(w, h))
        layout(h, w) { p.place((h - w) / 2, (w - h) / 2) }
    }
    .rotate(-90f)
