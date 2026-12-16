package dev.tazza.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Choice chip. Selected: solid [accent] with a check mark. Unselected: tonal, no border. */
@Composable
fun TazzaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    onAccent: Color = TazzaTheme.extra.onAccent,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = { Text(if (selected) "✓ $label" else label, style = MaterialTheme.typography.bodyMedium) },
        shape = MaterialTheme.shapes.small,
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = accent,
            selectedLabelColor = onAccent,
        ),
    )
}

enum class PillTone { Ok, Rest, Warn }

/** Bag state as text, so state never depends on colour alone ("In peak window", "Resting", "Past peak"). */
@Composable
fun StatusPill(text: String, tone: PillTone, modifier: Modifier = Modifier) {
    val base = when (tone) {
        PillTone.Ok -> TazzaTheme.extra.success
        PillTone.Warn -> TazzaTheme.extra.warning
        PillTone.Rest -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bg = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerLow, base, if (tone == PillTone.Rest) 0.10f else 0.16f)
    Surface(modifier, shape = MaterialTheme.shapes.small, color = bg) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = base,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        )
    }
}

/** Filled tonal card, no border. [raised] steps one container up. */
@Composable
fun TazzaCard(
    modifier: Modifier = Modifier,
    raised: Boolean = false,
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val container = color ?: if (raised) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = container, content = content)
}

/** Five-segment roast meter, readable without colour. */
@Composable
fun RoastMeter(level: RoastLevel, modifier: Modifier = Modifier) {
    val color = TazzaTheme.extra.roast[level.ordinal]
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        modifier.semantics { contentDescription = "${level.label} roast" },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        RoastLevel.entries.forEach { l ->
            Box(Modifier.size(width = 12.dp, height = 6.dp).clip(RoundedCornerShape(2.dp)).background(if (l.ordinal <= level.ordinal) color else empty))
        }
    }
}

/** Info card with a curved accent line that follows the card's left contour. */
@Composable
fun NudgeCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.tertiary,
    container: Color = MaterialTheme.colorScheme.tertiaryContainer,
    content: @Composable () -> Unit,
) {
    Box(modifier.clip(MaterialTheme.shapes.medium).background(accent)) {
        Box(Modifier.padding(start = 4.dp).fillMaxWidth().background(container).padding(horizontal = 14.dp, vertical = 12.dp)) { content() }
    }
}

/** Outlined text field: 12 dp corners, label on the border, crema border and caret on focus. */
@Composable
fun TazzaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            cursorColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

/** A recipe value such as "15 g dose". Numbers use the body font in bold with tabular figures. */
@Composable
fun StatValue(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = Tabular.merge(MaterialTheme.typography.titleLarge.copy(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Rating of 0 to 5 stars in the brew accent. */
@Composable
fun RatingStars(rating: Int, modifier: Modifier = Modifier, size: Dp = 14.dp, color: Color = MaterialTheme.colorScheme.tertiary) {
    val empty = color.copy(alpha = 0.25f)
    Row(modifier.semantics { contentDescription = "$rating of 5" }, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        for (i in 1..5) {
            Box(Modifier.size(size).drawBehind {
                val c = if (i <= rating) color else empty
                val path = Path()
                val r = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f + r * 0.06f)
                for (k in 0 until 10) {
                    val rad = if (k % 2 == 0) r else r * 0.45f
                    val a = -PI / 2 + k * PI / 5
                    val p = Offset(center.x + (rad * cos(a)).toFloat(), center.y + (rad * sin(a)).toFloat())
                    if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                path.close()
                drawPath(path, c)
            })
        }
    }
}

/**
 * Bean thumbnail: a bean glyph on a tint of the roast colour. Pass [photo] to replace the glyph with the bean's
 * single optional photo.
 */
@Composable
fun BeanThumb(
    roast: RoastLevel,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    photo: (@Composable () -> Unit)? = null,
) {
    val roastColor = TazzaTheme.extra.roast[roast.ordinal]
    val tint = androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerLow, roastColor, 0.24f)
    Box(
        modifier.size(size).clip(if (size > 60.dp) MaterialTheme.shapes.large else MaterialTheme.shapes.medium).background(tint),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) photo() else Box(Modifier.size(size * 0.56f).drawBehind {
            val w = this.size.width
            val stroke = Stroke(width = w * 0.075f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            rotate(40f) {
                drawOval(roastColor, topLeft = Offset(w * 0.2f, w * 0.0f), size = Size(w * 0.6f, w * 1.0f), style = stroke)
            }
            val p = Path().apply {
                moveTo(w * 0.7f, w * 0.2f)
                cubicTo(w * 0.35f, w * 0.35f, w * 0.65f, w * 0.5f, w * 0.5f, w * 0.52f)
                cubicTo(w * 0.4f, w * 0.55f, w * 0.5f, w * 0.75f, w * 0.25f, w * 0.8f)
            }
            drawPath(p, roastColor, style = stroke)
        })
    }
}

/** Minus and plus around a value, for grind settings. */
@Composable
fun TazzaStepper(
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier, shape = RoundedCornerShape(percent = 50), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepButton("−", onDecrease)
            Text(value, Modifier.width(84.dp), style = Tabular.merge(MaterialTheme.typography.labelLarge), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            StepButton("+", onIncrease)
        }
    }
}

@Composable
private fun RowScope.StepButton(symbol: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, Modifier.size(36.dp)) { Text(symbol, fontSize = 18.sp) }
}
