package io.github.mohtasimijaz.routinefitness.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import io.github.mohtasimijaz.routinefitness.ui.theme.pageGlow
import io.github.mohtasimijaz.routinefitness.ui.player.ActiveWorkouts
import io.github.mohtasimijaz.routinefitness.data.PlanEraser
import io.github.mohtasimijaz.routinefitness.reminder.Reminders
import io.github.mohtasimijaz.routinefitness.data.log.WeightEntry
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.Manifest
import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.mohtasimijaz.routinefitness.R
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import io.github.mohtasimijaz.routinefitness.ui.screens.MealScreen
import io.github.mohtasimijaz.routinefitness.domain.plan.withSwaps
import io.github.mohtasimijaz.routinefitness.domain.plan.PlanDay
import io.github.mohtasimijaz.routinefitness.domain.plan.MealPortion
import io.github.mohtasimijaz.routinefitness.domain.plan.DayMeals
import io.github.mohtasimijaz.routinefitness.data.library.MealLibrary
import io.github.mohtasimijaz.routinefitness.data.log.MealSwap
import io.github.mohtasimijaz.routinefitness.data.log.AppDatabase
import io.github.mohtasimijaz.routinefitness.data.log.WorkoutSession
import io.github.mohtasimijaz.routinefitness.data.log.forPlan
import io.github.mohtasimijaz.routinefitness.ui.player.PlayerScreen
import io.github.mohtasimijaz.routinefitness.ui.screens.ExerciseScreen
import io.github.mohtasimijaz.routinefitness.data.profile.UserProfile
import io.github.mohtasimijaz.routinefitness.domain.progress.CalorieCheck
import io.github.mohtasimijaz.routinefitness.data.settings.AppSettings
import io.github.mohtasimijaz.routinefitness.data.settings.ThemeMode
import io.github.mohtasimijaz.routinefitness.i18n.AppLanguage
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.OnboardingFlow
import io.github.mohtasimijaz.routinefitness.ui.plan.PlanReadyScreen
import io.github.mohtasimijaz.routinefitness.ui.plan.rememberPlan
import io.github.mohtasimijaz.routinefitness.ui.screens.WorkoutScreen
import java.time.LocalDate
import io.github.mohtasimijaz.routinefitness.ui.screens.DietScreen
import io.github.mohtasimijaz.routinefitness.ui.screens.PlanScreen
import io.github.mohtasimijaz.routinefitness.ui.screens.ProgressScreen
import io.github.mohtasimijaz.routinefitness.ui.screens.SettingsScreen
import io.github.mohtasimijaz.routinefitness.ui.screens.PhotoCreditsScreen
import io.github.mohtasimijaz.routinefitness.ui.screens.TodayScreen
import io.github.mohtasimijaz.routinefitness.ui.screens.TodayActivity
import io.github.mohtasimijaz.routinefitness.data.log.DailyCheck
import io.github.mohtasimijaz.routinefitness.data.log.DayChecks
import io.github.mohtasimijaz.routinefitness.domain.progress.finishedWorkouts
import kotlinx.coroutines.flow.flowOf
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme

/** Screen addresses inside the app. */
private object Routes {
    const val TODAY = "today"
    const val PLAN = "plan"
    const val DIET = "diet"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val PHOTO_CREDITS = "photo_credits"
    const val EDIT_PROFILE = "edit_profile"
    const val NEW_PLAN = "new_plan"
    const val WORKOUT = "workout/{day}"
    const val PLAYER = "player/{day}"
    const val EXERCISE = "exercise/{id}"
    const val MEAL = "meal/{day}/{position}"

    fun meal(date: LocalDate, position: Int) = "meal/${date.toEpochDay()}/$position"

    fun exercise(id: String) = "exercise/$id"

    fun player(date: LocalDate) = "player/${date.toEpochDay()}"

    fun workout(date: LocalDate) = "workout/${date.toEpochDay()}"
}

/** The four tabs in the bottom menu, in display order. */
private enum class Tab(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    Today(Routes.TODAY, R.string.tab_today, RfIcons.Today),
    Plan(Routes.PLAN, R.string.tab_plan, RfIcons.Plan),
    Diet(Routes.DIET, R.string.tab_diet, RfIcons.Diet),
    Progress(Routes.PROGRESS, R.string.tab_progress, RfIcons.Progress),
}

@Composable
fun RoutineFitnessApp(
    settings: AppSettings,
    profile: UserProfile?,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWorkoutSoundChange: (Boolean) -> Unit,
    onNotificationsAsked: () -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onEndPlan: () -> Unit,
) {
    // Shown once after setup, and again after "Change your answers".
    var showPlanReady by rememberSaveable { mutableStateOf(false) }

    // First launch: setup questions before anything else.
    if (profile == null) {
        OnboardingFlow(
            savedProfile = null,
            language = settings.language,
            onLanguageChange = onLanguageChange,
            onFinish = { created ->
                onSaveProfile(created.copy(planCreatedAtMillis = System.currentTimeMillis()))
                showPlanReady = true
            },
        )
        return
    }

    if (showPlanReady) {
        PlanReadyScreen(profile = profile, onContinue = { showPlanReady = false })
        return
    }

    // Built in the background once per set of answers, then shared by every tab.
    // After "Delete plan" the person's details stay, but there is no plan until a new one is made.
    val hasPlan = profile.planActive
    val plan = if (hasPlan) rememberPlan(profile) else null
    val navController = rememberNavController()
    val openWorkout: (LocalDate) -> Unit = { date -> navController.navigate(Routes.workout(date)) }
    val startWorkout: (LocalDate) -> Unit = { date -> navController.navigate(Routes.player(date)) }

    // Finished and in-progress workouts, saved on the phone.
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).workoutLogDao() }
    val sessions by remember(dao) { dao.observeSessions() }.collectAsState(initial = emptyList())
    val sessionByDay = remember(sessions, profile.planCreatedAtMillis) {
        // Only workouts started since this plan was made; a finished one counts even if the day was started again later.
        sessions.forPlan(profile.planCreatedAtMillis).groupBy { it.epochDay }.mapValues { (_, list) -> list.firstOrNull { it.finishedAtMillis != null } ?: list.first() }
    }
    val sessionFor: (LocalDate) -> WorkoutSession? = { date -> sessionByDay[date.toEpochDay()] }
    val isDone: (LocalDate) -> Boolean = { date -> sessionByDay[date.toEpochDay()]?.finishedAtMillis != null }

    // Meals the user swapped, by day and position.
    val swapDao = remember { AppDatabase.get(context).mealSwapDao() }
    val swapRows by remember(swapDao) { swapDao.observeSwaps() }.collectAsState(initial = emptyList())
    val swapsByDay: Map<Long, Map<Int, MealPortion>> = remember(swapRows) {
        swapRows.groupBy { it.epochDay }.mapValues { (_, rows) ->
            rows.mapNotNull { row -> MealLibrary.byId(row.mealId)?.let { row.position to MealPortion(it, row.quarters) } }.toMap()
        }
    }
    val mealsFor: (PlanDay) -> DayMeals = { day -> day.meals.withSwaps(swapsByDay[day.date.toEpochDay()].orEmpty()) }
    val isSwapped: (LocalDate, Int) -> Boolean = { date, position -> swapsByDay[date.toEpochDay()]?.containsKey(position) == true }
    val openMeal: (LocalDate, Int) -> Unit = { date, position -> navController.navigate(Routes.meal(date, position)) }
    val scope = rememberCoroutineScope()
    // Swaps belong to one plan: saving new answers builds a new plan, so they are cleared.
    val saveProfile: (UserProfile) -> Unit = { updated ->
        onSaveProfile(CalorieCheck.carryOver(profile, updated))
        scope.launch {
            swapDao.clear()
            AppDatabase.get(context).dailyCheckDao().clear()
        }
    }

    // "Delete plan": plan data goes, the person's details and weight log stay (see PlanEraser).
    val createPlan: () -> Unit = { navController.navigate(Routes.NEW_PLAN) }
    val deletePlan: () -> Unit = {
        scope.launch {
            PlanEraser(
                deleteWorkouts = dao::deleteAll,
                deleteMealSwaps = swapDao::clear,
                deleteDailyChecks = AppDatabase.get(context).dailyCheckDao()::clear,
                cancelReminder = { Reminders.schedule(context, null) },
                forgetActiveWorkout = ActiveWorkouts::reset,
                endPlan = onEndPlan,
            ).deletePlan()
        }
    }

    // Today: sets of today's workout (for its ring), and the walk and meals ticked off.
    val todayDate = LocalDate.now()
    val todaySession = sessionFor(todayDate)
    val todaySets by remember(todaySession?.id) {
        todaySession?.let { dao.observeSetsForSession(it.id) } ?: flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    val checkDao = remember { AppDatabase.get(context).dailyCheckDao() }
    val checkRows by remember(checkDao, todayDate) { checkDao.observeDay(todayDate.toEpochDay()) }.collectAsState(initial = emptyList())
    val planFinished = remember(sessions, profile.planCreatedAtMillis) { sessions.forPlan(profile.planCreatedAtMillis).finishedWorkouts() }
    val todayActivity = TodayActivity(planFinished = planFinished, todaySets = todaySets, checks = DayChecks.of(checkRows))
    val setCheck: (DailyCheck, Boolean) -> Unit = { check, done ->
        scope.launch { if (done) checkDao.save(check) else checkDao.remove(check.epochDay, check.kind, check.position) }
    }

    // Weight log for Progress.
    val weightDao = remember { AppDatabase.get(context).weightDao() }
    val weights by remember(weightDao) { weightDao.observeAll() }.collectAsState(initial = emptyList())

    // Daily reminder: keep the alarm in step with the saved time, and ask once for the
    // notification permission (Android 13+) when a reminder is on.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val askForNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Reminders.canNotify(context)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(profile.reminderTime, hasPlan) {
        Reminders.schedule(context, profile.reminderTime.takeIf { hasPlan })
        if (hasPlan && profile.reminderTime != null && !settings.notificationsAsked) {
            onNotificationsAsked()
            askForNotifications()
        }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = Tab.entries.any { tab -> currentDestination?.route == tab.route }

    Scaffold(
        // Page colour with a faint glow at the top (drawn here so every tab and detail page shares it).
        modifier = Modifier.background(RoutineFitnessTheme.colors.background).pageGlow(RoutineFitnessTheme.colors),
        containerColor = Color.Transparent,
        bottomBar = {
            if (showBottomBar) {
                BottomBar(
                    isSelected = { tab -> currentDestination?.hierarchy?.any { it.route == tab.route } == true },
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            // Standard tab behaviour: one copy of each tab, remembered scroll state.
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                // Screens inside only add the insets left over (e.g. the keyboard).
                .consumeWindowInsets(innerPadding),
            enterTransition = { fadeIn(tween(durationMillis = 220)) },
            exitTransition = { fadeOut(tween(durationMillis = 160)) },
            popEnterTransition = { fadeIn(tween(durationMillis = 220)) },
            popExitTransition = { fadeOut(tween(durationMillis = 160)) },
        ) {
            composable(Routes.TODAY) {
                TodayScreen(
                    name = profile.name,
                    plan = plan,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenWorkout = openWorkout,
                    onStartWorkout = startWorkout,
                    sessionFor = sessionFor,
                    mealsFor = mealsFor,
                    isSwapped = isSwapped,
                    onOpenMeal = openMeal,
                    onOpenDiet = {
                        navController.navigate(Routes.DIET) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNewPlan = createPlan,
                    hasPlan = hasPlan,
                    activity = todayActivity,
                    onWalkDone = { date, done -> setCheck(DailyCheck(date.toEpochDay(), DailyCheck.KIND_WALK), done) },
                    onMealEaten = { date, position, eaten -> setCheck(DailyCheck(date.toEpochDay(), DailyCheck.KIND_MEAL, position), eaten) },
                )
            }
            composable(Routes.PLAN) {
                PlanScreen(
                    plan = plan,
                    isDone = isDone,
                    onOpenWorkout = openWorkout,
                    hasPlan = hasPlan,
                    onCreatePlan = createPlan,
                    onDeletePlan = deletePlan,
                )
            }
            composable(Routes.DIET) {
                DietScreen(
                    plan = plan,
                    mealsFor = mealsFor,
                    isSwapped = isSwapped,
                    onOpenMeal = openMeal,
                    hasPlan = hasPlan,
                    onCreatePlan = createPlan,
                )
            }
            composable(
                route = Routes.MEAL,
                arguments = listOf(
                    navArgument("day") { type = NavType.LongType },
                    navArgument("position") { type = NavType.IntType },
                ),
            ) { entry ->
                val date = LocalDate.ofEpochDay(entry.arguments?.getLong("day") ?: LocalDate.now().toEpochDay())
                val position = entry.arguments?.getInt("position") ?: 0
                MealScreen(
                    plan = plan,
                    date = date,
                    position = position,
                    swaps = swapsByDay[date.toEpochDay()].orEmpty(),
                    onSwap = { portion ->
                        scope.launch {
                            if (portion == null) {
                                swapDao.remove(date.toEpochDay(), position)
                            } else {
                                swapDao.save(MealSwap(date.toEpochDay(), position, portion.meal.id, portion.quarters))
                            }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.WORKOUT,
                arguments = listOf(navArgument("day") { type = NavType.LongType }),
            ) { entry ->
                val date = LocalDate.ofEpochDay(entry.arguments?.getLong("day") ?: LocalDate.now().toEpochDay())
                WorkoutScreen(
                    plan = plan,
                    date = date,
                    session = sessionFor(date),
                    onStart = { startWorkout(date) },
                    onOpenExercise = { id -> navController.navigate(Routes.exercise(id)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.EXERCISE) { entry ->
                ExerciseScreen(
                    exerciseId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = Routes.PLAYER,
                arguments = listOf(navArgument("day") { type = NavType.LongType }),
            ) { entry ->
                val date = LocalDate.ofEpochDay(entry.arguments?.getLong("day") ?: LocalDate.now().toEpochDay())
                PlayerScreen(
                    plan = plan,
                    date = date,
                    dao = dao,
                    weightUnit = profile.weightUnit,
                    soundOn = settings.workoutSound,
                    onToggleSound = { onWorkoutSoundChange(!settings.workoutSound) },
                    onOpenExercise = { id -> navController.navigate(Routes.exercise(id)) },
                    sessions = sessions,
                    onExit = {
                        // Back to Today, whichever screen the workout was started from.
                        navController.navigate(Routes.TODAY) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Routes.PROGRESS) {
                ProgressScreen(
                    plan = plan,
                    sessions = sessions,
                    weights = weights,
                    onLogWeight = { kg -> scope.launch { weightDao.save(WeightEntry(LocalDate.now().toEpochDay(), kg)) } },
                    onApplyCalorieChange = { change -> onSaveProfile(CalorieCheck.apply(profile, change, LocalDate.now())) },
                    profile = profile,
                    hasPlan = hasPlan,
                    onCreatePlan = createPlan,
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    onLanguageChange = onLanguageChange,
                    onThemeModeChange = onThemeModeChange,
                    onChangeAnswers = { navController.navigate(Routes.EDIT_PROFILE) },
                    profile = profile,
                    // Reminder time and units don't change the plan, so meal swaps are kept.
                    onUpdateProfile = onSaveProfile,
                    onReminderTurnedOn = askForNotifications,
                    onNewPlan = { navController.navigate(Routes.NEW_PLAN) },
                    onDeletePlan = {
                        deletePlan()
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() },
                    onOpenPhotoCredits = { navController.navigate(Routes.PHOTO_CREDITS) },
                )
            }
            composable(Routes.PHOTO_CREDITS) {
                PhotoCreditsScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.EDIT_PROFILE) {
                OnboardingFlow(
                    savedProfile = profile,
                    language = settings.language,
                    onLanguageChange = onLanguageChange,
                    onFinish = { updated ->
                        // Same plan with changed answers: its workouts still count.
                        saveProfile(updated.copy(planCreatedAtMillis = profile.planCreatedAtMillis))
                        navController.popBackStack()
                        showPlanReady = true
                    },
                    onCancel = { navController.popBackStack() },
                )
            }
            composable(Routes.NEW_PLAN) {
                // A new plan: all questions answered again from empty, starting today.
                OnboardingFlow(
                    savedProfile = profile,
                    language = settings.language,
                    onLanguageChange = onLanguageChange,
                    onFinish = { updated ->
                        // A new plan: workouts done before this moment belong to the old plan.
                        saveProfile(updated.copy(planCreatedAtMillis = System.currentTimeMillis()))
                        navController.popBackStack()
                        showPlanReady = true
                    },
                    onCancel = { navController.popBackStack() },
                    // Every answer starts empty, from step 1.
                    startFresh = true,
                )
            }
        }
    }
}

@Composable
private fun BottomBar(
    isSelected: (Tab) -> Boolean,
    onSelect: (Tab) -> Unit,
) {
    val colors = RoutineFitnessTheme.colors
    Column {
        HorizontalDivider(color = colors.line)
        NavigationBar(
            containerColor = colors.surface,
            contentColor = colors.inkSecondary,
            tonalElevation = 0.dp,
        ) {
            Tab.entries.forEach { tab ->
                val selected = isSelected(tab)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(imageVector = tab.icon, contentDescription = null) },
                    label = {
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.primaryInk,
                        selectedTextColor = colors.primaryInk,
                        indicatorColor = colors.primarySoft,
                        unselectedIconColor = colors.inkSecondary,
                        unselectedTextColor = colors.inkSecondary,
                    ),
                )
            }
        }
    }
}
