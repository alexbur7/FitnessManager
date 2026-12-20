package ru.alexbur.fintess_manager.feature.progress.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal fun ChartHeader(onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).semantics { contentDescription = "Назад" }) {
            Box(Modifier.size(36.dp).background(AppColors.BgDayCell, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Text("<", color = AppColors.TextSecondary, fontSize = 16.sp)
            }
        }
        Text(
            "График веса",
            modifier = Modifier.padding(horizontal = 50.dp),
            color = AppColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

internal data class ChartSeries(
    val points: List<Offset>,
    val goal: Float?,
)

internal fun chartSeries(data: Progress): ChartSeries {
    if (data.history.isEmpty()) return ChartSeries(emptyList(), null)
    val values = data.history.map { it.tenths } + listOfNotNull(data.goalTenths)
    val min = values.min()
    val max = values.max()
    val start =
        data.history
            .first()
            .date
            .toEpochDays()
    val days =
        data.history
            .last()
            .date
            .toEpochDays() - start

    fun y(weight: Int) = if (max == min) 0.5f else 0.1f + 0.8f * (max - weight) / (max - min)
    val points =
        data.history.map {
            val x = if (days == 0) 0.5f else (it.date.toEpochDays() - start).toFloat() / days
            Offset(x, y(it.tenths))
        }
    return ChartSeries(points, data.goalTenths?.let(::y))
}

@Composable
internal fun WeightChart(data: Progress) {
    val series = remember(data) { chartSeries(data) }
    Column(Modifier.fillMaxWidth().card(18).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Текущий вес", color = AppColors.TextSecondary, fontSize = 12.sp)
                Text(kilograms(data.current), color = AppColors.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            data.delta?.let {
                Text(
                    formatDelta(it),
                    modifier =
                        Modifier
                            .background(AppColors.Green.copy(alpha = 0.13f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    color = AppColors.Green,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (series.points.isEmpty()) return@Column
        val goal = data.goalTenths?.let { "Цель ${kilograms(it)}" }.orEmpty()
        val description = "Вес от ${kilograms(data.start)} до ${kilograms(data.current)}. $goal"
        Spacer(Modifier.height(8.dp))
        Canvas(
            Modifier.fillMaxWidth().height(116.dp).semantics { contentDescription = description },
        ) {
            repeat(4) {
                val y = size.height * it / 3
                drawLine(AppColors.BgCardBorder, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            series.goal?.let {
                val y = size.height * it
                drawLine(AppColors.Green, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            val inset = 3.dp.toPx()
            var previous: Offset? = null
            for (point in series.points) {
                val current = Offset(inset + point.x * (size.width - 2 * inset), point.y * size.height)
                previous?.let { drawLine(AppColors.Purple, it, current, 3.dp.toPx()) }
                drawCircle(AppColors.Purple, inset, current)
                previous = current
            }
        }
        if (goal.isNotEmpty()) Text(goal, color = AppColors.Green, fontSize = 10.sp)
    }
}

@Preview
@Composable
private fun ChartPreview() {
    val points = listOf(836, 830, 824).mapIndexed { i, weight -> Weighing(LocalDate(2026, 6, 20 + i), weight) }
    WeightChart(Progress(750, 47, points))
}
