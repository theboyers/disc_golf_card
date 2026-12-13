package com.discgolf.card.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.discgolf.card.R
import com.discgolf.card.data.RoundTag
import com.discgolf.card.ui.theme.DiscGolfCardTheme
import com.discgolf.card.ui.theme.Space

@Composable
fun tagLabel(tag: RoundTag): String = stringResource(
    when (tag) {
        RoundTag.SINGLES -> R.string.tag_singles
        RoundTag.TEAM -> R.string.tag_team
        RoundTag.MATCH -> R.string.tag_match
        RoundTag.SKINS -> R.string.tag_skins
        RoundTag.PDGA -> R.string.tag_pdga
        RoundTag.CLUB -> R.string.tag_club
    }
)

@Composable
fun AppFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colorScheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label) },
        modifier = modifier.minimumInteractiveComponentSize(),
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        } else {
            null
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colorScheme.primaryContainer,
            selectedLabelColor = colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = colorScheme.onPrimaryContainer
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagChips(
    selected: Set<RoundTag>,
    onToggle: (RoundTag) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        RoundTag.entries.forEach { tag ->
            AppFilterChip(
                label = tagLabel(tag),
                selected = tag in selected,
                onClick = { onToggle(tag) },
                enabled = enabled
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TagChipsPreview() {
    DiscGolfCardTheme {
        TagChips(
            selected = setOf(RoundTag.SINGLES, RoundTag.CLUB),
            onToggle = {}
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TagChipsDarkPreview() {
    DiscGolfCardTheme(darkTheme = true) {
        TagChips(
            selected = emptySet(),
            onToggle = {}
        )
    }
}
