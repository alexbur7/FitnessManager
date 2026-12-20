package ru.alexbur.fintess_manager.feature.clients.presentation.list.content

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Button
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexbur.fintess_manager.common_presentation.AvatarGradient
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientItem
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientsViewState
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal fun ClientsScreenContent(
    state: ClientsViewState,
    onLoadNextPage: (Int) -> Unit,
    onRetry: () -> Unit,
    onClientClick: (ClientItem) -> Unit,
    onSearch: (String) -> Unit,
    onInvite: () -> Unit,
    trainers: Boolean = false,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(AppColors.BgScreen)
                .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(28.dp))
        ClientsHeader(state.clientCount, trainers, onInvite)
        Spacer(modifier = Modifier.height(16.dp))
        SearchBar(state.query, onSearch, trainers)
        Spacer(modifier = Modifier.height(16.dp))
        if (state.isLoading) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppColors.Purple)
            }
        } else if (state.isError) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "Произошла ошибка", color = AppColors.TextPrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onRetry) {
                        Text(text = "Повторить")
                    }
                }
            }
        } else if (state.clients.isEmpty()) {
            Text(
                text =
                    when {
                        state.query.isNotBlank() -> "Ничего не найдено"
                        trainers -> "Добавьте тренера по коду приглашения"
                        else -> "Пригласите первого клиента"
                    },
                color = AppColors.TextSecondary,
            )
        } else {
            ClientsCard(
                trainers = trainers,
                clients = state.clients,
                onLoadNextPage = onLoadNextPage,
                onClientClick = onClientClick,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (state.nextPageFailed) {
                Button(onClick = { onLoadNextPage(state.clients.size) }) { Text("Загрузить ещё") }
            }
            if (state.isLoadingNextPage) CircularProgressIndicator(color = AppColors.Purple)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

internal fun formatClientCount(count: Int): String {
    val word =
        when {
            count % 100 in 11..14 -> "клиентов"
            count % 10 == 1 -> "клиент"
            count % 10 in 2..4 -> "клиента"
            else -> "клиентов"
        }
    return "$count $word"
}

@Composable
private fun ClientsHeader(
    clientCount: Int,
    trainers: Boolean,
    onInvite: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (trainers) "Тренеры" else "Мои клиенты",
                color = AppColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (trainers) "Клиент" else formatClientCount(clientCount),
                modifier =
                    if (trainers) {
                        Modifier
                            .background(AppColors.PurpleTabActive, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    } else {
                        Modifier
                    },
                color = if (trainers) Color(0xFF4F8EF7) else AppColors.TextSecondary,
                fontSize = if (trainers) 10.sp else 13.sp,
                fontWeight = FontWeight.Normal,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier =
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.Purple.copy(alpha = 0.07f))
                    .clickable(role = Role.Button, onClick = onInvite)
                    .border(
                        width = 1.dp,
                        color = AppColors.Purple,
                        shape = RoundedCornerShape(16.dp),
                    ).padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (trainers) "Добавить тренера" else "Пригласить клиента",
                color = AppColors.Purple,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onSearch: (String) -> Unit,
    trainers: Boolean,
) {
    val label = if (trainers) "Поиск тренера" else "Поиск клиентов"
    BasicTextField(
        value = query,
        onValueChange = onSearch,
        singleLine = true,
        cursorBrush = SolidColor(AppColors.Purple),
        textStyle = TextStyle(color = AppColors.TextPrimary, fontSize = 15.sp),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { contentDescription = label }
                .clip(RoundedCornerShape(14.dp))
                .background(AppColors.BgDayCell)
                .border(
                    width = 1.dp,
                    color = AppColors.BgCardBorder,
                    shape = RoundedCornerShape(14.dp),
                ).padding(horizontal = 20.dp),
        decorationBox = { input ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text("$label...", color = AppColors.TextSecondary, fontSize = 15.sp)
                input()
            }
        },
    )
}

internal fun nextPageOffset(
    totalItemsCount: Int,
    lastVisibleIndex: Int?,
): Int? {
    if (totalItemsCount == 0 || lastVisibleIndex == null) return null
    val itemsRemaining = totalItemsCount - 1 - lastVisibleIndex
    return totalItemsCount.takeIf { itemsRemaining <= 3 }
}

@Composable
private fun ClientsCard(
    trainers: Boolean,
    clients: List<ClientItem>,
    onLoadNextPage: (Int) -> Unit,
    onClientClick: (ClientItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val offset =
        remember(listState) {
            derivedStateOf {
                val layout = listState.layoutInfo
                nextPageOffset(layout.totalItemsCount, layout.visibleItemsInfo.lastOrNull()?.index)
            }
        }.value
    LaunchedEffect(offset) {
        if (offset != null) onLoadNextPage(offset)
    }
    val shape = RoundedCornerShape(18.dp)
    val card =
        Modifier
            .clip(shape)
            .background(AppColors.BgCard)
            .border(1.dp, AppColors.BgCardBorder, shape)
            .padding(horizontal = 16.dp)
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth().then(if (trainers) Modifier else card),
    ) {
        itemsIndexed(clients, key = { _, client -> client.id }) { index, client ->
            if (trainers && index > 0) Spacer(Modifier.height(8.dp))
            ClientRow(client, trainers, if (trainers) card else Modifier) { onClientClick(client) }
            if (!trainers && index < clients.lastIndex) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(AppColors.BgCardBorder),
                )
            }
        }
    }
}

@Composable
private fun ClientRow(
    client: ClientItem,
    trainers: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = (if (trainers) "Тренер " else "Клиент ") + client.name }
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ClientAvatar(
            initials = client.initials,
            gradient = client.avatarGradient,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = client.name,
                color = AppColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = client.subtitle,
                color = AppColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
            )
        }
        Text(
            text = ">",
            color = AppColors.TextMuted,
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

@Composable
internal fun ClientAvatar(
    initials: String,
    gradient: AvatarGradient,
) {
    val brush =
        when (gradient) {
            AvatarGradient.Purple -> {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF6C63FF), Color(0xFF8B5CF6)),
                )
            }

            AvatarGradient.RedOrange -> {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFF5C7A), Color(0xFFFF8C42)),
                )
            }

            AvatarGradient.GreenBlue -> {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF22D3A5), Color(0xFF4F8EF7)),
                )
            }

            AvatarGradient.PurplePink -> {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF8B5CF6), Color(0xFFEC4899)),
                )
            }
        }
    Box(
        modifier =
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(brush = brush),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
