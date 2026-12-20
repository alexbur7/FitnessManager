package ru.alexbur.fintess_manager.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.presentation.CalendarRoute
import ru.alexbur.fintess_manager.feature.calendar.presentation.CreateWorkoutRoute
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsRoute
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientsRoute
import ru.alexbur.fintess_manager.feature.clients.presentation.trainers.TrainerDetailRoute
import ru.alexbur.fintess_manager.feature.clients.presentation.trainers.TrainerDetailScreenFactory
import ru.alexbur.fintess_manager.feature.clients.presentation.trainers.TrainersRoute
import ru.alexbur.fintess_manager.feature.clients.presentation.trainers.TrainersScreenFactory
import ru.alexbur.fintess_manager.feature.progress.presentation.ProgressRoute
import ru.alexbur.fintess_manager.feature.progress.presentation.ProgressScreenFactory
import ru.alexbur.fintess_manager.feature.progress.presentation.WeightChartRoute
import ru.alexbur.fintess_manager.feature.progress.presentation.WeightChartScreenFactory
import ru.alexbur.fintess_manager.presentation.account.ProfileRoute
import ru.alexbur.fintess_manager.presentation.account.ProfileScreenFactory
import ru.alexbur.fintess_manager.presentation.factory.CalendarComposeScreenFactory
import ru.alexbur.fintess_manager.presentation.factory.ClientsComposeScreenFactory
import ru.alexbur.fintess_manager.presentation.factory.create
import ru.alexbur.fintess_manager.presentation.rememberNavigator
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal fun MainScreen(viewModel: MainViewModel = koinViewModel()) {
    val role by viewModel.role.collectAsStateWithLifecycle()
    role?.let { active -> key(active) { RoleTabs(active, viewModel::currentDate) } }
}

@Composable
private fun RoleTabs(
    role: ActiveRole,
    currentDate: () -> String,
) {
    var currentTab by rememberSaveable { mutableStateOf(BottomNavTab.Schedule) }
    var createWorkout by rememberSaveable { mutableStateOf(false) }
    ActiveTabContent(currentTab) { tab ->
        val controller = rememberNavController()
        val entry by controller.currentBackStackEntryAsState()
        val destination = entry?.destination
        val fullScreen =
            destination != null && (
                destination.hasRoute<CreateWorkoutRoute>() ||
                    destination.hasRoute<WeightChartRoute>() || destination.hasRoute<ClientTrainingsRoute>()
            )
        val start =
            when (tab) {
                BottomNavTab.Schedule, BottomNavTab.Workouts -> CalendarRoute::class
                BottomNavTab.Clients -> ClientsRoute::class
                BottomNavTab.Trainers -> TrainersRoute::class
                BottomNavTab.Progress -> ProgressRoute::class
                BottomNavTab.Profile -> ProfileRoute::class
            }
        Scaffold(
            backgroundColor = AppColors.BgScreen,
            bottomBar = {
                if (!fullScreen) {
                    MainBottomNavBar(
                        tabs = BottomNavTab.forRole(role),
                        currentTab = tab,
                        onTabSelected = { selected ->
                            if (selected == BottomNavTab.Workouts) {
                                currentTab = BottomNavTab.Schedule
                                createWorkout = true
                            } else {
                                currentTab = selected
                            }
                        },
                    )
                }
            },
        ) { padding ->
            val navigator = rememberNavigator(controller)
            NavHost(controller, startDestination = start, modifier = Modifier.padding(padding)) {
                when (tab) {
                    BottomNavTab.Schedule, BottomNavTab.Workouts -> {
                        CalendarComposeScreenFactory(this).create(navigator)
                    }

                    BottomNavTab.Clients -> {
                        ClientsComposeScreenFactory(this).create(navigator)
                    }

                    BottomNavTab.Trainers -> {
                        create<TrainersRoute>(navigator, TrainersScreenFactory())
                        create<TrainerDetailRoute>(navigator, TrainerDetailScreenFactory())
                    }

                    BottomNavTab.Progress -> {
                        create<ProgressRoute>(navigator, ProgressScreenFactory())
                        create<WeightChartRoute>(navigator, WeightChartScreenFactory())
                    }

                    BottomNavTab.Profile -> {
                        create<ProfileRoute>(navigator, ProfileScreenFactory())
                    }
                }
            }
            // The trainer menu offers the same action as the schedule's add button.
            LaunchedEffect(tab, createWorkout) {
                if (tab == BottomNavTab.Schedule && createWorkout) {
                    createWorkout = false
                    controller.navigate(CreateWorkoutRoute(currentDate())) { launchSingleTop = true }
                }
            }
        }
    }
}

@Composable
internal fun ActiveTabContent(
    tab: BottomNavTab,
    content: @Composable (BottomNavTab) -> Unit,
) {
    // Только видимый NavHost обрабатывает «Назад». Стек остальных вкладок сохраняет rememberNavController.
    val stateHolder = rememberSaveableStateHolder()
    stateHolder.SaveableStateProvider(tab.name) {
        content(tab)
    }
}

@Composable
private fun MainBottomNavBar(
    tabs: List<BottomNavTab>,
    currentTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(80.dp)
                .background(AppColors.BgNavBar)
                .drawBehind {
                    drawLine(
                        color = AppColors.BgCardBorder,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEach { tab ->
                TabItem(
                    tab = tab,
                    isSelected = tab == currentTab,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {
                    role = Role.Tab
                    selected = isSelected
                },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) AppColors.PurpleTabActive else AppColors.BgDayCell)
                    .semantics { contentDescription = tab.label },
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tab.label,
            color = if (isSelected) AppColors.Purple else AppColors.TextMuted,
            fontSize = 9.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
