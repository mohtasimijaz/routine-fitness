package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.ui.components.RfIconButton
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons
import io.github.mohtasimijaz.routinefitness.ui.photos.PhotoCache
import io.github.mohtasimijaz.routinefitness.ui.photos.PhotoCredits
import io.github.mohtasimijaz.routinefitness.ui.photos.RfPhoto
import io.github.mohtasimijaz.routinefitness.ui.theme.RoutineFitnessTheme

/** Every photo in the app with its photographer; tapping one opens its Pexels page in the browser. */
@Composable
fun PhotoCreditsScreen(onBack: () -> Unit) {
    val colors = RoutineFitnessTheme.colors
    val uriHandler = LocalUriHandler.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RfIconButton(icon = RfIcons.Back, contentDescription = stringResource(R.string.cd_back), onClick = onBack)
                Text(
                    text = stringResource(R.string.photo_credits_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.photo_credits_intro),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        items(PhotoCredits.all, key = { it.res }) { credit ->
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        // Fixed https links to pexels.com only (from the generated list).
                        .clickable(role = Role.Button) { if (credit.url.startsWith("https://www.pexels.com/")) uriHandler.openUri(credit.url) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    RfPhoto(
                        res = credit.res,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                        widthPx = PhotoCache.THUMB_WIDTH,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = credit.photographer, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                        Text(text = stringResource(R.string.photo_credits_source), style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
                HorizontalDivider(color = colors.line)
            }
        }
    }
}
