package com.uiui.calculator.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.uiui.calculator.domain.AngleUnit
import com.uiui.calculator.domain.MathGraphSpec
import com.uiui.calculator.domain.MathNotesEngine
import com.uiui.calculator.domain.MathNotesEvaluationResult
import com.uiui.calculator.theme.FlexVariant
import com.uiui.calculator.theme.GlassActionButton
import com.uiui.calculator.theme.GlassButtonGroup
import com.uiui.calculator.theme.GlassCard
import com.uiui.calculator.theme.GlassGroupDivider
import com.uiui.calculator.theme.GlassStyle
import com.uiui.calculator.theme.LiquidGlassTheme
import com.uiui.calculator.theme.flexInteraction
import com.uiui.calculator.theme.liquidGlassEffect
import com.uiui.calculator.theme.rememberFlexState
import java.util.Locale
import kotlin.math.abs

private data class MathNoteTemplate(
    val title: String,
    val content: String
)

private val mathNoteTemplates = listOf(
    MathNoteTemplate(
        title = "Budget",
        content = "harga = 25000\nqty = 4\ndiskon = 0.1\ntotal = harga * qty * (1 - diskon) ="
    ),
    MathNoteTemplate(
        title = "y = sin(x)",
        content = "y = sin(x) * 2"
    ),
    MathNoteTemplate(
        title = "y = x² − 4",
        content = "y = x^2 - 4"
    ),
    MathNoteTemplate(
        title = "y = cos(x)",
        content = "y = cos(x) + 0.5 * x"
    )
)

fun formatMathNotesSummary(evaluation: MathNotesEvaluationResult): String {
    return evaluation.lines.mapNotNull { line ->
        when {
            line.inlineResult != null -> {
                val expr = line.rawLine.trim().removeSuffix("=").trim()
                "$expr = ${line.inlineResult}"
            }
            line.graphExpression != null -> "y = ${line.graphExpression}"
            else -> null
        }
    }.joinToString(separator = "\n")
}

@Composable
fun MathNotesScreen(
    notesText: String,
    evaluation: MathNotesEvaluationResult,
    angleUnit: AngleUnit,
    onUpdateNotes: (String) -> Unit,
    onInsertTemplate: (String) -> Unit,
    onClearNotes: () -> Unit,
    onOpenModeMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val context = LocalContext.current
    val view = LocalView.current

    val pillFill = if (traits.isDark) colors.systemGray5.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.84f)
    val evaluatedLines = remember(evaluation) {
        evaluation.lines.filter { it.inlineResult != null || it.graphExpression != null }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(mathNoteTemplates) { tpl ->
                    val chipFlex = rememberFlexState()
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .flexInteraction(chipFlex, variant = FlexVariant.Menu)
                            .liquidGlassEffect(
                                shape = Capsule(),
                                tintColor = pillFill,
                                style = GlassStyle.Regular,
                                pressGlow = chipFlex.pressGlow,
                                touchX = chipFlex.touchX,
                                touchY = chipFlex.touchY,
                                dispersion = 0.022f
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onInsertTemplate(tpl.content)
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ ${tpl.title}",
                            style = typography.footnote.copy(fontWeight = FontWeight.Medium),
                            color = colors.label
                        )
                    }
                }
            }

            if (notesText.isNotBlank()) {
                val clearFlex = rememberFlexState()
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .flexInteraction(clearFlex, variant = FlexVariant.Menu)
                        .liquidGlassEffect(
                            shape = Capsule(),
                            tintColor = colors.systemRed.copy(alpha = 0.22f),
                            style = GlassStyle.Clear,
                            pressGlow = clearFlex.pressGlow,
                            touchX = clearFlex.touchX,
                            touchY = clearFlex.touchY
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button
                        ) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onClearNotes()
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Clear",
                        style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.systemRed
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 14.dp)
        ) {
            item(key = "editor_card") {
                val editorShape = RoundedRectangle(22.dp)
                val editorSurface = if (traits.isDark) colors.systemGray6 else Color.White
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(editorShape)
                        .background(editorSurface)
                        .border(0.6.dp, colors.separator, editorShape)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MATH NOTES",
                            style = typography.caption1.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.systemOrange
                        )
                        Text(
                            text = "Akhiri baris dengan = atau tulis y = f(x)",
                            style = typography.caption1,
                            color = colors.tertiaryLabel
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp)) {
                        if (notesText.isEmpty()) {
                            Text(
                                text = "Contoh:\nharga = 25000\nqty = 4\ntotal = harga * qty =\n\ny = sin(x) * 2",
                                style = typography.body.copy(
                                    lineHeight = 25.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.tertiaryLabel
                            )
                        }
                        BasicTextField(
                            value = notesText,
                            onValueChange = onUpdateNotes,
                            textStyle = typography.body.copy(
                                color = colors.label,
                                lineHeight = 25.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(colors.systemOrange),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (evaluatedLines.isNotEmpty()) {
                item(key = "results_card") {
                    GlassCard(cornerRadius = 20.dp) {
                        evaluatedLines.forEachIndexed { idx, lineEval ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = lineEval.rawLine.trim().removeSuffix("=").trim(),
                                    style = typography.subheadline.copy(fontFeatureSettings = "tnum"),
                                    color = colors.secondaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                if (lineEval.inlineResult != null) {
                                    Text(
                                        text = "= ${lineEval.inlineResult}",
                                        style = typography.headline.copy(fontFeatureSettings = "tnum"),
                                        color = colors.systemOrange,
                                        maxLines = 1
                                    )
                                } else if (lineEval.graphExpression != null) {
                                    Text(
                                        text = "2D Graph ↓",
                                        style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.systemBlue
                                    )
                                }
                            }
                            if (idx < evaluatedLines.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .height(0.6.dp)
                                        .background(colors.separator)
                                )
                            }
                        }
                    }
                }
            }

            items(items = evaluation.graphs, key = { "graph_${it.lineIndex}_${it.expression}" }) { spec ->
                MathNotesGraphCard(
                    spec = spec,
                    angleUnit = angleUnit
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val modeFlex = rememberFlexState()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .flexInteraction(modeFlex, variant = FlexVariant.LiquidLens)
                    .liquidGlassEffect(
                        shape = Capsule(),
                        tintColor = colors.digitKeySurface,
                        style = GlassStyle.Regular,
                        pressGlow = modeFlex.pressGlow,
                        touchX = modeFlex.touchX,
                        touchY = modeFlex.touchY,
                        dispersion = 0.032f
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button
                    ) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onOpenModeMenu()
                    },
                contentAlignment = Alignment.Center
            ) {
                CalculatorModeGlyph(color = colors.digitKeyContent, modifier = Modifier.size(22.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${evaluation.variables.size} var • ${evaluation.graphs.size} graph",
                    style = typography.caption1.copy(fontFeatureSettings = "tnum"),
                    color = colors.secondaryLabel
                )
                GlassActionButton(
                    label = "Copy results",
                    pendingLabel = "Copying",
                    successLabel = "Copied",
                    errorLabel = "Copy failed",
                    enabled = evaluatedLines.isNotEmpty(),
                    tinted = false,
                    height = 48.dp,
                    resetAfterMs = 2400L,
                    resetKey = notesText,
                    onAction = {
                        val summary = formatMathNotesSummary(evaluation)
                        check(summary.isNotBlank()) { "Nothing to copy" }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Math Notes", summary))
                    }
                )
            }
        }
    }
}

@Composable
private fun MathNotesGraphCard(
    spec: MathGraphSpec,
    angleUnit: AngleUnit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val typography = LiquidGlassTheme.typography
    val traits = LiquidGlassTheme.traits
    val context = LocalContext.current
    val view = LocalView.current

    var xRange by remember(spec.expression) { mutableFloatStateOf(6f) } // [-xRange, +xRange]
    var scrubbedX by remember(spec.expression) { mutableStateOf<Double?>(null) }

    val scrubbedY = remember(scrubbedX, spec, angleUnit) {
        scrubbedX?.let { x ->
            MathNotesEngine.sampleFunctionAt(spec.expression, x, spec.variablesSnapshot, angleUnit)
        }
    }

    val pillFill = if (traits.isDark) colors.systemGray5.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.78f)
    val graphPanelShape = RoundedRectangle(22.dp)
    val graphPanelSurface = if (traits.isDark) colors.systemGray6 else Color.White

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(graphPanelShape)
            .background(graphPanelSurface)
            .border(0.6.dp, colors.separator, graphPanelShape)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.label,
                    style = typography.subheadline.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val coordText = if (scrubbedX != null && scrubbedY != null && scrubbedY.isFinite()) {
                    String.format(Locale.US, "x = %.2f,  y = %.2f", scrubbedX, scrubbedY)
                } else {
                    String.format(Locale.US, "Range: [−%.0f, +%.0f] • Geser grafik untuk cek titik", xRange, xRange)
                }
                Text(
                    text = coordText,
                    style = typography.caption1.copy(fontFeatureSettings = "tnum"),
                    color = if (scrubbedX != null) colors.systemOrange else colors.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            GlassButtonGroup(
                tintColor = pillFill,
                modifier = Modifier.height(32.dp)
            ) {
                GraphZoomItem("−") {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    xRange = (xRange * 1.45f).coerceAtMost(40f)
                }
                GlassGroupDivider(height = 16.dp)
                GraphZoomItem("1×") {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    xRange = 6f
                    scrubbedX = null
                }
                GlassGroupDivider(height = 16.dp)
                GraphZoomItem("+") {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    xRange = (xRange / 1.45f).coerceAtLeast(1.5f)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val gridColor = colors.separator.copy(alpha = 0.35f)
        val axisColor = colors.secondaryLabel.copy(alpha = 0.65f)
        val curveColor = colors.systemOrange
        val curveGlowColor = colors.systemOrange.copy(alpha = 0.25f)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedRectangle(14.dp))
                .background(if (traits.isDark) Color.Black.copy(alpha = 0.65f) else colors.systemGray6.copy(alpha = 0.65f))
                .pointerInput(xRange, spec.expression) {
                    detectTapGestures { offset ->
                        val normX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        scrubbedX = (-xRange + normX * (2f * xRange)).toDouble()
                    }
                }
                .pointerInput(xRange, spec.expression) {
                    detectHorizontalDragGestures(
                        onDragEnd = {},
                        onHorizontalDrag = { change, _ ->
                            val normX = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            scrubbedX = (-xRange + normX * (2f * xRange)).toDouble()
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            val yRange = xRange * (h / w.coerceAtLeast(1f))

            fun toScreenX(x: Double): Float = (((x + xRange) / (2.0 * xRange)) * w).toFloat()
            fun toScreenY(y: Double): Float = (((yRange - y) / (2.0 * yRange)) * h).toFloat()

            val step = when {
                xRange <= 3f -> 0.5
                xRange <= 10f -> 1.0
                xRange <= 24f -> 2.0
                else -> 5.0
            }
            var gx = -kotlin.math.floor(xRange / step) * step
            while (gx <= xRange) {
                val sx = toScreenX(gx)
                drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                gx += step
            }
            var gy = -kotlin.math.floor(yRange / step) * step
            while (gy <= yRange) {
                val sy = toScreenY(gy)
                drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                gy += step
            }

            val originX = toScreenX(0.0)
            val originY = toScreenY(0.0)
            drawLine(axisColor, Offset(0f, originY), Offset(w, originY), strokeWidth = 1.8f)
            drawLine(axisColor, Offset(originX, 0f), Offset(originX, h), strokeWidth = 1.8f)

            // Break path on large vertical jumps to avoid drawing asymptote lines.
            val samples = 240
            val path = Path()
            var penDown = false
            var lastSy = 0f

            for (i in 0..samples) {
                val x = -xRange + (2.0 * xRange) * (i.toDouble() / samples)
                val y = MathNotesEngine.sampleFunctionAt(spec.expression, x, spec.variablesSnapshot, angleUnit)
                if (y == null || !y.isFinite() || abs(y) > yRange * 4.0) {
                    penDown = false
                    continue
                }
                val sx = toScreenX(x)
                val sy = toScreenY(y)
                if (penDown && abs(sy - lastSy) > h * 0.85f) {
                    penDown = false
                }
                if (!penDown) {
                    path.moveTo(sx, sy)
                    penDown = true
                } else {
                    path.lineTo(sx, sy)
                }
                lastSy = sy
            }

            drawPath(
                path = path,
                color = curveGlowColor,
                style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = path,
                color = curveColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val sxVal = scrubbedX
            val syVal = scrubbedY
            if (sxVal != null && syVal != null && syVal.isFinite()) {
                val px = toScreenX(sxVal)
                val py = toScreenY(syVal)
                drawLine(
                    color = curveColor.copy(alpha = 0.45f),
                    start = Offset(px, 0f),
                    end = Offset(px, h),
                    strokeWidth = 1.4f
                )
                if (py in -20f..(h + 20f)) {
                    drawCircle(color = curveColor.copy(alpha = 0.30f), radius = 14f, center = Offset(px, py))
                    drawCircle(color = curveColor, radius = 6.5f, center = Offset(px, py))
                    drawCircle(color = Color.White, radius = 2.6f, center = Offset(px, py))
                }
            }
        }
    }
}

@Composable
private fun GraphZoomItem(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = LiquidGlassTheme.typography.caption1.copy(fontWeight = FontWeight.SemiBold),
            color = LiquidGlassTheme.colors.label
        )
    }
}
