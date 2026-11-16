package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.ui.components.EmptyStateCard
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHeader
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Shared layout for the four main tabs: scrollable column with the screen header first. */
@Composable
private fun TabScreenLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        content()
    }
}

@Composable
private fun EmptyTab(title: String, icon: ImageVector, emptyTitle: String, emptyBody: String) {
    TabScreenLayout {
        ScreenHeader(title = title)
        EmptyStateCard(icon = icon, title = emptyTitle, body = emptyBody)
    }
}

@Composable
fun TodayScreen(name: String, onOpenSettings: () -> Unit) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val now = LocalDateTime.now()
    val greeting = stringResource(
        when (now.hour) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    )
    // Urdu uses the Arabic comma "،"; English a normal comma.
    val datePattern = if (locale.language == "ur") "EEEE، d MMMM" else "EEEE, d MMMM"
    val date = now.format(DateTimeFormatter.ofPattern(datePattern, locale))

    val title = if (name.isBlank()) greeting else stringResource(R.string.greeting_with_name, greeting, name)

    TabScreenLayout {
        ScreenHeader(
            title = title,
            overline = date,
            action = {
                RfIconButton(
                    icon = RfIcons.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    onClick = onOpenSettings,
                )
            },
        )
        EmptyStateCard(
            icon = RfIcons.Workout,
            // Setup is done; the day-by-day plan arrives with the plan generator (step 6c).
            title = stringResource(R.string.today_ready_title),
            body = stringResource(R.string.today_ready_body),
        )
    }
}

@Composable
fun PlanScreen() = EmptyTab(
    title = stringResource(R.string.plan_title),
    icon = RfIcons.Plan,
    emptyTitle = stringResource(R.string.plan_empty_title),
    emptyBody = stringResource(R.string.plan_empty_body),
)

@Composable
fun DietScreen() = EmptyTab(
    title = stringResource(R.string.diet_title),
    icon = RfIcons.Diet,
    emptyTitle = stringResource(R.string.diet_empty_title),
    emptyBody = stringResource(R.string.diet_empty_body),
)

@Composable
fun ProgressScreen() = EmptyTab(
    title = stringResource(R.string.progress_title),
    icon = RfIcons.Progress,
    emptyTitle = stringResource(R.string.progress_empty_title),
    emptyBody = stringResource(R.string.progress_empty_body),
)
