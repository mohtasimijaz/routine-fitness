package io.github.mohtasimijaz.routinefitness.ui.screens

import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.domain.progress.Badge
import io.github.mohtasimijaz.routinefitness.domain.progress.BadgeStatus
import io.github.mohtasimijaz.routinefitness.i18n.keepLeftToRight
import io.github.mohtasimijaz.routinefitness.ui.components.RfAlertDialog
import io.github.mohtasimijaz.routinefitness.ui.components.RfCard
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.onboarding.currentLocale
import io.github.mohtasimijaz.routinefitness.ui.onboarding.planDate
import io.github.mohtasimijaz.routinefitness.ui.plan.howRes
import io.github.mohtasimijaz.routinefitness.ui.plan.icon
import io.github.mohtasimijaz.routinefitness.ui.plan.lineRes
import io.github.mohtasimijaz.routinefitness.ui.plan.titleRes
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme
import java.time.format.DateTimeFormatter

/**
 * Every badge in a 3-column shelf: earned ones in gold with the day, locked ones grey with
 * how far along they are. Tapping one explains it.
 */
@Composable
internal fun BadgesCard(shelf: List<BadgeStatus>) {
    val colors = RoutineFitnessTheme.colors
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    RfCard {
        Column(modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(modifier = Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.progress_badges),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.progress_badges_count, shelf.count { it.earned }, shelf.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                )
            }
            shelf.withIndex().chunked(COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (index, status) ->
                        BadgeCell(status, index, onClick = { open = index }, modifier = Modifier.weight(1f))
                    }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    open?.let { index -> shelf.getOrNull(index)?.let { BadgeDialog(it, onDismiss = { open = null }) } }
}

private const val COLUMNS = 3

@Composable
private fun BadgeCell(status: BadgeStatus, index: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = RoutineFitnessTheme.colors
    // Badges pop in one after another when the shelf first appears.
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 45L)
        appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
    }
    val locale = currentLocale()
    val title = stringResource(status.badge.titleRes())
    val earnedOn = status.earnedOn
    val detail = if (earnedOn != null) {
        earnedOn.format(DateTimeFormatter.ofPattern("d MMM", locale))
    } else {
        keepLeftToRight("${status.progress}/${status.target}")
    }
    val description = if (earnedOn != null) {
        stringResource(R.string.badge_cd_earned, title, earnedOn.planDate(locale))
    } else {
        stringResource(R.string.badge_cd_locked, title, status.progress, status.target)
    }
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .graphicsLayer {
                val v = appear.value
                scaleX = 0.8f + 0.2f * v
                scaleY = 0.8f + 0.2f * v
                alpha = v.coerceIn(0f, 1f)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Medal(status, size = 52)
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = if (status.earned) colors.ink else colors.inkSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall,
            color = if (status.earned) colors.energyInk else colors.inkSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun Medal(status: BadgeStatus, size: Int) {
    val colors = RoutineFitnessTheme.colors
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(if (status.earned) colors.heroButton else colors.surfaceAlt, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (status.earned) status.badge.icon() else RfIcons.Lock,
            contentDescription = null,
            tint = if (status.earned) colors.heroButtonContent else colors.inkSecondary,
            modifier = Modifier.size((size * 0.5f).dp),
        )
    }
}

@Composable
private fun BadgeDialog(status: BadgeStatus, onDismiss: () -> Unit) {
    val locale = currentLocale()
    val earnedOn = status.earnedOn
    RfAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Medal(status, size = 64) },
        title = { Text(stringResource(status.badge.titleRes()), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (earnedOn != null) {
                    Text(stringResource(status.badge.lineRes()))
                    Text(stringResource(R.string.badge_earned_on, earnedOn.planDate(locale)), color = RoutineFitnessTheme.colors.energyInk)
                } else {
                    Text(stringResource(status.badge.howRes(), status.target))
                    // Perfect week counts the current plan week.
                    val soFar = if (status.badge == Badge.PerfectWeek) R.string.badge_week_so_far else R.string.badge_so_far
                    Text(stringResource(soFar, status.progress, status.target))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } },
    )
}
