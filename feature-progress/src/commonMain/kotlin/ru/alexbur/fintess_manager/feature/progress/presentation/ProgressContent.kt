package ru.alexbur.fintess_manager.feature.progress.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Button
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing
import ru.alexbur.fintess_manager.feature.progress.resources.Res
import ru.alexbur.fintess_manager.feature.progress.resources.progress_add
import ru.alexbur.fintess_manager.uikit.AppColors

internal fun Modifier.card(radius: Int = 16): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return clip(shape).background(AppColors.BgCard).border(1.dp, AppColors.BgCardBorder, shape)
}

@Composable
internal fun ProgressScreenContent(
    state: ProgressViewState,
    chart: Boolean,
    onEdit: (String) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
    onOpenChart: () -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(AppColors.BgScreen).imePadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
    ) {
        item {
            if (chart) {
                ChartHeader(onBack)
                Spacer(Modifier.height(48.dp))
            } else {
                Text("Мой прогресс", color = AppColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Клиент",
                    modifier =
                        Modifier
                            .background(AppColors.PurpleTabActive, RoundedCornerShape(9.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    color = AppColors.Purple,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        val data = state.progress
        if (data == null) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (state.loading) {
                        CircularProgressIndicator(color = AppColors.Purple)
                    } else {
                        Text("Не удалось загрузить прогресс", color = AppColors.TextPrimary)
                        Button(onClick = onRetry) { Text("Повторить") }
                    }
                }
            }
            return@LazyColumn
        }
        if (state.loading) {
            item { LinearProgressIndicator(Modifier.fillMaxWidth(), color = AppColors.Purple) }
        } else if (state.loadFailed) {
            item {
                Column {
                    Text("Не удалось обновить прогресс", color = AppColors.TextPrimary)
                    Button(onClick = onRetry) { Text("Повторить") }
                }
            }
        }
        if (chart) {
            item { WeightChart(data) }
        } else {
            item { Summary(data, !state.saving, onOpenChart) }
            item {
                Spacer(Modifier.height(26.dp))
                WeightEntry(state, onEdit, onSave)
            }
        }
        item {
            Spacer(Modifier.height(if (chart) 14.dp else 19.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Stat("Старт", formatWeight(data.start))
                Stat("Сейчас", formatWeight(data.current), color = AppColors.Purple)
                Stat("Мин", formatWeight(data.minimum), color = AppColors.Green)
            }
            Spacer(Modifier.height(if (chart) 18.dp else 12.dp))
        }
        if (data.history.isEmpty()) {
            item { Text("Измерений пока нет", color = AppColors.TextSecondary) }
        }
        itemsIndexed(data.history.asReversed(), key = { _, it -> it.date.toEpochDays() }) { i, point ->
            HistoryRow(dateLabel(point.date, state.today), point.tenths, i == 0, i == data.history.lastIndex)
        }
    }
}

@Composable
private fun Summary(
    data: Progress,
    enabled: Boolean,
    onOpenChart: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Stat(
            "Текущий вес",
            kilograms(data.current),
            modifier =
                Modifier.clickable(
                    enabled = enabled,
                    onClickLabel = "Открыть график веса",
                    role = Role.Button,
                    onClick = onOpenChart,
                ),
            large = true,
        )
        val goal = data.goalTenths
        Stat("Цель", if (goal != null && goal % 10 == 0) "${goal / 10} кг" else kilograms(goal), large = true)
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Stat("Тренировок", data.workouts.toString(), large = true)
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun RowScope.Stat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = AppColors.TextPrimary,
    large: Boolean = false,
) {
    Column(
        Modifier
            .weight(1f)
            .heightIn(min = if (large) 74.dp else 60.dp)
            .card(if (large) 16 else 14)
            .then(modifier)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = if (large) 12.dp else 8.dp, vertical = 9.dp),
    ) {
        Text(label, color = AppColors.TextSecondary, fontSize = 10.sp, fontWeight = if (large) FontWeight.Bold else FontWeight.Normal)
        Spacer(Modifier.height(if (large) 5.dp else 3.dp))
        Text(value, color = color, fontSize = if (large) 22.sp else 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WeightEntry(
    state: ProgressViewState,
    onEdit: (String) -> Unit,
    onSave: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val submit = {
        if (parseTenths(state.input) != null) focus.clearFocus()
        onSave()
    }
    Text("ЗАФИКСИРОВАТЬ ВЕС, КГ", color = AppColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val shape = RoundedCornerShape(16.dp)
        BasicTextField(
            value = state.input,
            onValueChange = onEdit,
            enabled = !state.saving,
            modifier =
                Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .background(AppColors.BgDayCell, shape)
                    .border(1.dp, if (state.invalid) AppColors.GradientRedOrangeStart else AppColors.Purple, shape)
                    .semantics { contentDescription = "Вес в килограммах" },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            textStyle = TextStyle(color = AppColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(AppColors.Purple),
            decorationBox = { field ->
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (state.input.isEmpty()) {
                        Text(
                            state.progress?.current?.let { formatWeight(it) } ?: "0.0",
                            color = AppColors.TextSecondary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    field()
                }
            },
        )
        Box(
            Modifier
                .size(52.dp)
                .clip(shape)
                .clickable(enabled = !state.saving && !state.loading, role = Role.Button, onClick = submit)
                .semantics { contentDescription = "Сохранить вес за сегодня" },
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(Res.drawable.progress_add), contentDescription = null, modifier = Modifier.fillMaxSize())
            if (state.saving) {
                CircularProgressIndicator(Modifier.size(22.dp), color = AppColors.TextPrimary)
            } else {
                Text("+", fontSize = 22.sp, color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (state.invalid) {
        Text("Введите вес от 0,1 до 999,9 кг с точностью до 0,1 кг", color = AppColors.GradientRedOrangeStart, fontSize = 13.sp)
    }
}

@Composable
private fun HistoryRow(
    label: String,
    weight: Int,
    first: Boolean,
    last: Boolean,
) {
    val top = if (first) 16.dp else 0.dp
    val bottom = if (last) 16.dp else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    Column(Modifier.fillMaxWidth().background(AppColors.BgCard, shape).padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 42.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, modifier = Modifier.weight(1f), color = AppColors.TextSecondary, fontSize = 14.sp)
            Text(kilograms(weight), color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        if (!last) Divider(color = AppColors.BgCardBorder)
    }
}

@Preview
@Composable
private fun ProgressPreview() {
    val date = LocalDate(2026, 6, 25)
    val sample = Progress(750, 47, listOf(Weighing(date, 824)))
    ProgressScreenContent(ProgressViewState(date, sample, loading = false, input = "82.4"), false, {}, {}, {}, {}, {})
}
