package dev.neozil.daymark.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val pickerHexPattern = Regex("^#?(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")

internal fun pickerColorFromHex(value: String): Color =
    runCatching {
        Color(AndroidColor.parseColor(if (value.startsWith("#")) value else "#$value"))
    }.getOrDefault(Color(0xFF5055C8))

internal fun pickerHex(color: Color): String = "#%08X".format(color.toArgb())

internal fun pickerHsv(color: Color): FloatArray =
    FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }

internal fun pickerColorFromHsv(hue: Float, saturation: Float, value: Float, alpha: Int): Color =
    Color(AndroidColor.HSVToColor(alpha.coerceIn(0, 255), floatArrayOf(
        hue.coerceIn(0f, 360f),
        saturation.coerceIn(0f, 1f),
        value.coerceIn(0f, 1f)
    )))

internal fun pickerHueAt(position: Offset, width: Float, height: Float): Float {
    val centerX = width / 2f
    val centerY = height / 2f
    val radians = atan2(position.y - centerY, position.x - centerX)
    return ((radians * 180f / PI.toFloat()) + 360f) % 360f
}

@Composable
fun DaymarkColorPicker(
    title: String,
    initialHex: String,
    resetHex: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var color by remember(initialHex) { mutableStateOf(pickerColorFromHex(initialHex)) }
    var entryMode by rememberSaveable { mutableStateOf("RGB") }
    val hsv = remember(color) { pickerHsv(color) }
    val alpha = AndroidColor.alpha(color.toArgb())
    val hueColor = pickerColorFromHsv(hsv[0], 1f, 1f, 255)
    val markerOutline = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).heightIn(max = 760.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Choose a colour visually or enter exact channel values. Every control edits the same colour.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Canvas(
                        Modifier.size(190.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { point ->
                                    val radius = minOf(size.width, size.height).toFloat() / 2f
                                    val dx = point.x - size.width / 2f
                                    val dy = point.y - size.height / 2f
                                    if (dx * dx + dy * dy <= radius * radius) {
                                        val nextHue = pickerHueAt(point, size.width.toFloat(), size.height.toFloat())
                                        val current = pickerHsv(color)
                                    color = pickerColorFromHsv(
                                        nextHue, current[1], current[2], AndroidColor.alpha(color.toArgb())
                                    )
                                    }
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val point = change.position
                                    val radius = minOf(size.width, size.height).toFloat() / 2f
                                    val dx = point.x - size.width / 2f
                                    val dy = point.y - size.height / 2f
                                    if (dx * dx + dy * dy <= radius * radius) {
                                        val nextHue = pickerHueAt(point, size.width.toFloat(), size.height.toFloat())
                                        val current = pickerHsv(color)
                                        color = pickerColorFromHsv(nextHue, current[1], current[2], AndroidColor.alpha(color.toArgb()))
                                    }
                                }
                            }
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension * 0.47f
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.Red, Color.Yellow, Color.Green, Color.Cyan,
                                    Color.Blue, Color.Magenta, Color.Red
                                ),
                                center = center
                            ),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFFF0F0F4),
                            radius = radius * 0.56f,
                            center = center
                        )
                        val angle = hsv[0] * PI.toFloat() / 180f
                        val marker = Offset(
                            center.x + cos(angle) * radius * 0.79f,
                            center.y + sin(angle) * radius * 0.79f
                        )
                        drawCircle(Color.White, radius = 10.dp.toPx(), center = marker)
                        drawCircle(color, radius = 7.dp.toPx(), center = marker)
                        drawCircle(
                            color = markerOutline,
                            radius = radius,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Selected colour", style = MaterialTheme.typography.labelLarge)
                        Box(
                            Modifier.fillMaxWidth().height(74.dp).clip(MaterialTheme.shapes.large)
                        ) {
                            Canvas(Modifier.matchParentSize()) {
                                val tile = 9.dp.toPx()
                                val light = Color(0xFFF7F7FA)
                                val dark = Color(0xFFD7D7DF)
                                var y = 0f
                                var row = 0
                                while (y < size.height) {
                                    var x = 0f
                                    var column = 0
                                    while (x < size.width) {
                                        drawRect(
                                            color = if ((row + column) % 2 == 0) light else dark,
                                            topLeft = Offset(x, y),
                                            size = androidx.compose.ui.geometry.Size(tile, tile)
                                        )
                                        x += tile
                                        column++
                                    }
                                    y += tile
                                    row++
                                }
                                drawRect(color = color)
                            }
                        }
                        Text(pickerHex(color), style = MaterialTheme.typography.titleMedium)
                        Text("H ${hsv[0].roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Text("Saturation and value", style = MaterialTheme.typography.labelLarge)
                Canvas(
                    Modifier.fillMaxWidth().height(138.dp).clip(MaterialTheme.shapes.medium)
                        .pointerInput(hueColor) {
                            detectTapGestures { point ->
                                val current = pickerHsv(color)
                                val saturation = (point.x / size.width).coerceIn(0f, 1f)
                                val value = (1f - point.y / size.height).coerceIn(0f, 1f)
                                color = pickerColorFromHsv(current[0], saturation, value, AndroidColor.alpha(color.toArgb()))
                            }
                        }
                        .pointerInput(hueColor) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val point = change.position
                                val current = pickerHsv(color)
                                val saturation = (point.x / size.width).coerceIn(0f, 1f)
                                val value = (1f - point.y / size.height).coerceIn(0f, 1f)
                                color = pickerColorFromHsv(current[0], saturation, value, AndroidColor.alpha(color.toArgb()))
                            }
                        }
                ) {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val marker = Offset(hsv[1] * size.width, (1f - hsv[2]) * size.height)
                    drawCircle(Color.White, radius = 9.dp.toPx(), center = marker, style = Stroke(2.dp.toPx()))
                    drawCircle(Color.Black.copy(alpha = 0.7f), radius = 10.dp.toPx(), center = marker, style = Stroke(1.dp.toPx()))
                }

                Text("Colour channels", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = entryMode == "RGB", onClick = { entryMode = "RGB" }, label = { Text("RGB") })
                    FilterChip(selected = entryMode == "HSV", onClick = { entryMode = "HSV" }, label = { Text("HSV") })
                }

                val red = AndroidColor.red(color.toArgb())
                val green = AndroidColor.green(color.toArgb())
                val blue = AndroidColor.blue(color.toArgb())
                val channelValues = if (entryMode == "RGB") {
                    listOf(red.toString(), green.toString(), blue.toString())
                } else {
                    listOf(hsv[0].roundToInt().toString(), (hsv[1] * 100f).roundToInt().toString(), (hsv[2] * 100f).roundToInt().toString())
                }
                val channelNames = if (entryMode == "RGB") listOf("Red", "Green", "Blue") else listOf("Hue °", "Saturation %", "Value %")

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    channelNames.forEachIndexed { index, label ->
                        var fieldText by remember(color, entryMode) { mutableStateOf(channelValues[index]) }
                        OutlinedTextField(
                            value = fieldText,
                            onValueChange = { input ->
                                fieldText = input.filter(Char::isDigit).take(3)
                                val parsed = fieldText.toIntOrNull() ?: return@OutlinedTextField
                                if (entryMode == "RGB") {
                                    val range = parsed.coerceIn(0, 255)
                                    if (parsed !in 0..255) return@OutlinedTextField
                                    val r = if (index == 0) range else red
                                    val g = if (index == 1) range else green
                                    val b = if (index == 2) range else blue
                                    color = Color(AndroidColor.argb(AndroidColor.alpha(color.toArgb()), r, g, b))
                                    return@OutlinedTextField
                                } else {
                                    val current = pickerHsv(color)
                                    val currentAlpha = AndroidColor.alpha(color.toArgb())
                                    when (index) {
                                        0 -> {
                                            if (parsed !in 0..360) return@OutlinedTextField
                                            color = pickerColorFromHsv(parsed.toFloat(), current[1], current[2], currentAlpha)
                                        }
                                        1 -> {
                                            if (parsed !in 0..100) return@OutlinedTextField
                                            color = pickerColorFromHsv(current[0], parsed / 100f, current[2], currentAlpha)
                                        }
                                        else -> {
                                            if (parsed !in 0..100) return@OutlinedTextField
                                            color = pickerColorFromHsv(current[0], current[1], parsed / 100f, currentAlpha)
                                        }
                                    }
                                    return@OutlinedTextField
                                }
                            },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text(label) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }

                var hexText by remember(color) { mutableStateOf(pickerHex(color)) }
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        hexText = input.take(9)
                        if (pickerHexPattern.matches(hexText)) {
                            color = pickerColorFromHex(if (hexText.startsWith("#")) hexText else "#$hexText")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("HEX · #AARRGGBB") },
                    supportingText = { Text("Use #RRGGBB or #AARRGGBB") }
                )

                Text("Opacity · ${(alpha / 255f * 100f).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = alpha / 255f,
                    onValueChange = { next -> color = color.copy(alpha = next.coerceIn(0f, 1f)) },
                    valueRange = 0f..1f
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(onClick = { color = pickerColorFromHex(resetHex) }) { Text("Reset") }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = { onApply(pickerHex(color)) }) { Text("Apply colour") }
                }
            }
        }
    }
}
