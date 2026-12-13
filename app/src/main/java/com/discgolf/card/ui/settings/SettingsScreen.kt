package com.discgolf.card.ui.settings

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.discgolf.card.DiscGolfApp
import com.discgolf.card.R
import com.discgolf.card.data.ThemeMode
import com.discgolf.card.ui.theme.AppCard
import com.discgolf.card.ui.theme.AppTopBar
import com.discgolf.card.ui.theme.DiscGolfCardTheme
import com.discgolf.card.ui.theme.SectionLabel
import com.discgolf.card.ui.theme.Space

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as DiscGolfApp
    val themePreferences = app.themePreferences
    val mode by themePreferences.mode.collectAsStateWithLifecycle()

    SettingsContent(
        mode = mode,
        onModeChange = themePreferences::setMode,
        onBack = onBack
    )
}

@Composable
private fun SettingsContent(
    mode: ThemeMode,
    onModeChange: (ThemeMode) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings),
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.lg, vertical = Space.lg),
                verticalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                SectionLabel(text = stringResource(R.string.settings_theme))
                ThemeSection(mode = mode, onModeChange = onModeChange)
            }
        }
    }
}

@Composable
private fun ThemeSection(mode: ThemeMode, onModeChange: (ThemeMode) -> Unit) {
    AppCard {
        Column(modifier = Modifier.selectableGroup()) {
            ThemeOptionRow(
                label = stringResource(R.string.settings_theme_system),
                selected = mode == ThemeMode.SYSTEM,
                onClick = { onModeChange(ThemeMode.SYSTEM) }
            )
            ThemeOptionRow(
                label = stringResource(R.string.settings_theme_light),
                selected = mode == ThemeMode.LIGHT,
                onClick = { onModeChange(ThemeMode.LIGHT) }
            )
            ThemeOptionRow(
                label = stringResource(R.string.settings_theme_dark),
                selected = mode == ThemeMode.DARK,
                onClick = { onModeChange(ThemeMode.DARK) }
            )
        }
    }
}

@Composable
private fun ThemeOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .heightIn(min = Space.huge)
            .padding(horizontal = Space.lg, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(Space.md))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentPreview() {
    DiscGolfCardTheme {
        SettingsContent(mode = ThemeMode.SYSTEM, onModeChange = {}, onBack = {})
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsContentDarkPreview() {
    DiscGolfCardTheme(darkTheme = true) {
        SettingsContent(mode = ThemeMode.DARK, onModeChange = {}, onBack = {})
    }
}
