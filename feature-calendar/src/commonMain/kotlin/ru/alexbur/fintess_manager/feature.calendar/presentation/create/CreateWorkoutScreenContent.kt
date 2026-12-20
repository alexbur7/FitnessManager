package ru.alexbur.fintess_manager.feature.calendar.presentation.create

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.calendar.presentation.content.SelectedDayGradient
import ru.alexbur.fintess_manager.feature.calendar.presentation.weekDays
import ru.alexbur.fintess_manager.uikit.AppColors

internal val fieldShape = RoundedCornerShape(14.dp)

internal fun Modifier.field(highlight: Boolean = false) =
    heightIn(min = 52.dp)
        .clip(fieldShape)
        .background(if (highlight) AppColors.BgCard else AppColors.BgDayCell)
        .border(1.dp, if (highlight) AppColors.Purple else AppColors.BgCardBorder, fieldShape)

@Composable
internal fun CreateWorkoutScreenContent(
    state: CreateWorkoutState,
    onAction: (CreateAction) -> Unit,
    onBack: () -> Unit,
) {
    var showDates by remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().background(AppColors.BgScreen).imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.BgDayCell)
                        .clickable(role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = "Назад" },
                    contentAlignment = Alignment.Center,
                ) { Text("‹", fontSize = 22.sp, color = AppColors.TextSecondary) }
                Text(
                    "Новая тренировка",
                    Modifier.padding(horizontal = 40.dp),
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    fontSize = 18.sp,
                )
            }

            FieldLabel("КЛИЕНТ")
            Box(
                Modifier
                    .fillMaxWidth()
                    .field(highlight = true)
                    .clickable(enabled = !state.busy, role = Role.Button) { onAction(CreateAction.OpenPicker) }
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                state.client?.let { ClientRow(it) }
                    ?: Text("Выберите клиента", color = AppColors.TextSecondary, fontSize = 15.sp)
            }

            FieldLabel("НАЗВАНИЕ")
            Input(
                state.title,
                "Название тренировки",
                "Например, кардио",
                Modifier.fillMaxWidth().field(highlight = true),
            ) { onAction(CreateAction.Title(it)) }

            FieldLabel("ДАТА И ВРЕМЯ")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .field()
                        .clickable(enabled = !state.busy, role = Role.Button) { showDates = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(formatDate(state.date), color = AppColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Input(state.time, "Время начала", "ЧЧ:ММ", Modifier.weight(1f).field(), time = true) {
                    onAction(CreateAction.Time(it))
                }
            }
            FieldLabel("ДНИ")
            DaySelection(state.date.week(), state.dates) { onAction(CreateAction.ToggleDay(it)) }

            state.error?.let {
                Text(it, Modifier.padding(top = 12.dp), color = AppColors.GradientRedOrangeStart, fontSize = 14.sp)
            }
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SelectedDayGradient)
                    .clickable(enabled = !state.busy, role = Role.Button) { onAction(CreateAction.Save) }
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when {
                        state.submitting -> "Создаём…"
                        state.dates.size == 1 -> "Создать тренировку"
                        else -> "Создать тренировки (${state.dates.size})"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
    state.picker?.let { ClientPicker(it, onAction) }
    if (showDates) {
        DatePicker(state.date, onDismiss = { showDates = false }) {
            onAction(CreateAction.Date(it))
            showDates = false
        }
    }
}

@Composable
private fun FieldLabel(label: String) {
    Text(
        label,
        Modifier.padding(top = 16.dp, bottom = 8.dp),
        fontSize = 10.sp,
        color = AppColors.TextSecondary,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
internal fun Input(
    value: String,
    description: String,
    placeholder: String,
    modifier: Modifier,
    time: Boolean = false,
    onChange: (String) -> Unit,
) {
    val size = if (time) 20.sp else 15.sp
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.semantics { contentDescription = description }.padding(horizontal = 16.dp),
        singleLine = true,
        cursorBrush = SolidColor(AppColors.Purple),
        keyboardOptions = KeyboardOptions(keyboardType = if (time) KeyboardType.Number else KeyboardType.Text),
        visualTransformation = if (time) TimeTransformation else VisualTransformation.None,
        textStyle =
            TextStyle(
                color = AppColors.TextPrimary,
                fontSize = size,
                fontWeight = if (time) FontWeight.Bold else FontWeight.Normal,
            ),
        decorationBox = { input ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, fontSize = size, color = AppColors.TextSecondary)
                input()
            }
        },
    )
}

private val TimeTransformation =
    VisualTransformation { value ->
        if (value.length < 3) {
            TransformedText(value, OffsetMapping.Identity)
        } else {
            TransformedText(
                AnnotatedString(value.text.take(2) + ":" + value.text.drop(2)),
                object : OffsetMapping {
                    override fun originalToTransformed(offset: Int) = if (offset > 2) offset + 1 else offset

                    override fun transformedToOriginal(offset: Int) = if (offset > 2) offset - 1 else offset
                },
            )
        }
    }

@Composable
private fun DaySelection(
    days: List<LocalDate>,
    selected: Set<LocalDate>,
    onClick: (LocalDate) -> Unit,
) {
    Row(Modifier.widthIn(max = 308.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEach { day ->
            val checked = day in selected
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .then(if (checked) Modifier.background(SelectedDayGradient) else Modifier.background(AppColors.BgDayCell))
                    .toggleable(checked, role = Role.Checkbox) { onClick(day) }
                    .semantics { contentDescription = formatDate(day) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    weekDays[day.dayOfWeek.ordinal],
                    fontSize = 11.sp,
                    color = if (checked) Color.White else AppColors.TextSecondary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
