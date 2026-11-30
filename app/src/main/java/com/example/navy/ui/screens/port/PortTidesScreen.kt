package com.example.navy.ui.screens.port

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.model.TideDaySummary
import com.example.navy.data.model.TideTable
import com.example.navy.ui.theme.TideCurveColor
import com.example.navy.ui.theme.TideHighColor
import com.example.navy.ui.theme.TideLowColor

@Composable
fun PortTidesScreen(
    tideTables: List<TideTable>,
    activeTideTable: TideTable?,
    onSelectTideTable: (String) -> Unit
) {
    var expandedDay by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Tábua de Marés do Porto de Santos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Maré Alta: atracação autorizada • Maré Baixa: bloqueada por restrição de calado (RN002)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tideTables, key = { it.id }) { table ->
                    FilterChip(
                        selected = table.isActive,
                        onClick = { onSelectTideTable(table.id) },
                        label = {
                            Text(
                                text = table.displayName,
                                fontWeight = if (table.isActive) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        item {
            Text(
                text = "Dias 1 a 30 — Status Diário (Toque no dia para ver curva 30/30 min):",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        val days = activeTideTable?.days ?: emptyList()
        items(days, key = { "${activeTideTable?.id}-${it.dayNumber}" }) { day ->
            TideDayCard(
                day = day,
                monthName = activeTideTable?.displayName ?: "",
                expanded = expandedDay == day.dayNumber,
                onClick = {
                    expandedDay = if (expandedDay == day.dayNumber) null else day.dayNumber
                }
            )
        }
    }
}

@Composable
private fun TideDayCard(
    day: TideDaySummary,
    monthName: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val badgeColor = if (day.isLowTideBlocked) TideLowColor else TideHighColor
    val statusText = if (day.isLowTideBlocked) "MARÉ BAIXA (BLOQUEADO)" else "MARÉ ALTA (LIBERADO)"

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (day.isLowTideBlocked) {
                TideLowColor.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (day.isLowTideBlocked) TideLowColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dia %02d de $monthName".format(day.dayNumber),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Altura: ${"%.2f".format(day.minHeight)}m a ${"%.2f".format(day.maxHeight)}m (${day.measurements.size} medições de 30 em 30 min)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }

            if (expanded && day.measurements.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                val lineColor = if (day.isLowTideBlocked) TideLowColor else TideCurveColor
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val linePath = Path()
                    val fillPath = Path()
                    day.measurements.forEachIndexed { idx, m ->
                        val x = (idx / (day.measurements.size - 1).coerceAtLeast(1).toFloat()) * w
                        val yNorm = ((m.height - 0.1) / 2.0).coerceIn(0.0, 1.0).toFloat()
                        val y = h - yNorm * (h - 8.dp.toPx()) - 4.dp.toPx()
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(w, h)
                    fillPath.close()
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.3f), Color.Transparent))
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawLine(
                        color = lineColor.copy(alpha = 0.3f),
                        start = Offset(0f, h - 1f),
                        end = Offset(w, h - 1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("00:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("06:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("12:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("18:00", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("23:30", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
