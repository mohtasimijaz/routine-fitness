package io.github.mohtasimijaz.routinefitness.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.ui.components.EmptyStateCard
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHeader
import io.github.mohtasimijaz.routinefitness.ui.components.ScreenHorizontalPadding
import io.github.mohtasimijaz.routinefitness.ui.icons.RfIcons

/** Shared layout for the main tabs: scrollable column with the screen header first. */
@Composable
internal fun TabScreenLayout(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding)
            .padding(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        content = content,
    )
}

/** Progress tracking arrives in step 9. */
@Composable
fun ProgressScreen() = TabScreenLayout {
    ScreenHeader(title = stringResource(R.string.progress_title))
    EmptyStateCard(
        icon = RfIcons.Progress,
        title = stringResource(R.string.progress_empty_title),
        body = stringResource(R.string.progress_empty_body),
    )
}
