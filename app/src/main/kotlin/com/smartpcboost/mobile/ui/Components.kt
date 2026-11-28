package com.smartpcboost.mobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SpbCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Card(
    modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = CardBg)
) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() } }

/** Indicador circular. percent == null => "Não disponível" (sem arco). */
@Composable
fun Gauge(title: String, percent: Double?, color: Color = Neon, size: Dp = 96.dp, subtitle: String? = null) {
    val anim by animateFloatAsState(((percent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f), tween(400), label = "gauge")
    SpbCard {
        Text(title, color = Muted, fontSize = 12.sp)
        Box(Modifier.align(Alignment.CenterHorizontally).size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size)) {
                val sw = 10.dp.toPx()
                drawArc(Color(0xFF222A35), 135f, 270f, false, Offset(sw / 2, sw / 2), Size(this.size.width - sw, this.size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
                if (percent != null) drawArc(color, 135f, 270f * anim, false, Offset(sw / 2, sw / 2), Size(this.size.width - sw, this.size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
            }
            Text(if (percent == null) "—" else "%.0f%%".format(percent), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Text(subtitle ?: if (percent == null) "Não disponível" else "", color = Muted, fontSize = 11.sp)
    }
}

/** Gráfico de linha simples. Valores null interrompem o traço. */
@Composable
fun LineChart(title: String, values: List<Double?>, color: Color = Neon, maxY: Double? = null, unit: String = "", height: Dp = 110.dp) {
    SpbCard {
        val last = values.lastOrNull()
        Text("$title: " + (if (last == null) "Não disponível" else "%.1f %s".format(last, unit)), color = Muted, fontSize = 12.sp)
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val known = values.filterNotNull()
            if (known.size < 2) return@Canvas
            val top = maxY ?: maxOf(known.max(), 1e-9)
            val path = Path(); var pen = false
            values.forEachIndexed { i, v ->
                if (v == null) { pen = false; return@forEachIndexed }
                val x = size.width * i / (values.size - 1).coerceAtLeast(1)
                val y = size.height * (1f - (v / top).toFloat().coerceIn(0f, 1f))
                if (!pen) { path.moveTo(x, y); pen = true } else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

@Composable
fun Fact(label: String, value: String) = SpbCard {
    Text(label, color = Muted, fontSize = 12.sp)
    Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp), content = content
)
