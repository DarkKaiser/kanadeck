package com.darkkaiser.kanadeck.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.darkkaiser.kanadeck.BuildConfig
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.model.KanaFontStyle
import com.darkkaiser.kanadeck.data.model.ThemeMode
import com.darkkaiser.kanadeck.ui.theme.toFontFamily
import kotlinx.coroutines.launch

private enum class ClearDialogType {
    STATS,
    BOOKMARKS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var pendingClearDialog by remember { mutableStateOf<ClearDialogType?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SettingsEvent.DataCleared) {
                snackbarHostState.showSnackbar(context.getString(R.string.settings_cleared_snackbar))
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Study Preferences
            SettingsSection(title = stringResource(R.string.settings_section_study)) {
                SwitchPreferenceRow(
                    title = stringResource(R.string.settings_always_show_reading),
                    description = stringResource(R.string.settings_always_show_reading_desc),
                    checked = prefs.alwaysShowReading,
                    onCheckedChange = viewModel::setAlwaysShowReading
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SwitchPreferenceRow(
                    title = stringResource(R.string.settings_vibrate),
                    description = stringResource(R.string.settings_vibrate_desc),
                    checked = prefs.vibrateOnCardChange,
                    onCheckedChange = viewModel::setVibrateOnCardChange
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SwitchPreferenceRow(
                    title = stringResource(R.string.settings_auto_tts),
                    description = stringResource(R.string.settings_auto_tts_desc),
                    checked = prefs.autoPlayTts,
                    onCheckedChange = viewModel::setAutoPlayTts
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_font_style),
                        style = MaterialTheme.typography.titleMedium
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = prefs.fontStyle == KanaFontStyle.SERIF,
                            onClick = { viewModel.setFontStyle(KanaFontStyle.SERIF) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) {
                            Text(stringResource(R.string.settings_font_serif))
                        }
                        SegmentedButton(
                            selected = prefs.fontStyle == KanaFontStyle.SANS_SERIF,
                            onClick = { viewModel.setFontStyle(KanaFontStyle.SANS_SERIF) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) {
                            Text(stringResource(R.string.settings_font_sans))
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_font_preview_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "あ い う · ア イ ウ · しゃ",
                                fontFamily = prefs.fontStyle.toFontFamily(),
                                fontSize = 24.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Appearance
            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme_mode),
                        style = MaterialTheme.typography.titleMedium
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val modes = listOf(
                            ThemeMode.SYSTEM to R.string.settings_theme_system,
                            ThemeMode.LIGHT to R.string.settings_theme_light,
                            ThemeMode.DARK to R.string.settings_theme_dark
                        )
                        modes.forEachIndexed { index, (mode, labelRes) ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, modes.size)
                            ) {
                                Text(stringResource(labelRes))
                            }
                        }
                    }
                }
            }

            // Data Management
            SettingsSection(title = stringResource(R.string.settings_section_data)) {
                ActionPreferenceRow(
                    title = stringResource(R.string.settings_clear_stats),
                    description = stringResource(R.string.settings_clear_stats_desc),
                    isDestructive = true,
                    onClick = { pendingClearDialog = ClearDialogType.STATS }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActionPreferenceRow(
                    title = stringResource(R.string.settings_clear_bookmarks),
                    description = stringResource(R.string.settings_clear_bookmarks_desc),
                    isDestructive = true,
                    onClick = { pendingClearDialog = ClearDialogType.BOOKMARKS }
                )
            }

            // App Info
            SettingsSection(title = stringResource(R.string.settings_section_info)) {
                ActionPreferenceRow(
                    title = stringResource(R.string.settings_version_title),
                    description = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME}",
                    isDestructive = false,
                    onClick = null
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ActionPreferenceRow(
                    title = stringResource(R.string.settings_contact_title),
                    description = stringResource(R.string.settings_contact_summary),
                    isDestructive = false,
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = "mailto:darkkaiser78@hotmail.com".toUri()
                            putExtra(Intent.EXTRA_SUBJECT, "[KanaDeck] Feedback")
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("email", "darkkaiser78@hotmail.com")
                                )
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.settings_contact_copied_snackbar)
                                    )
                                }
                            }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    pendingClearDialog?.let { dialogType ->
        AlertDialog(
            onDismissRequest = { pendingClearDialog = null },
            title = {
                Text(
                    text = stringResource(
                        if (dialogType == ClearDialogType.STATS) {
                            R.string.settings_clear_stats
                        } else {
                            R.string.settings_clear_bookmarks
                        }
                    )
                )
            },
            text = {
                Text(
                    text = stringResource(
                        if (dialogType == ClearDialogType.STATS) {
                            R.string.settings_clear_stats_confirm
                        } else {
                            R.string.settings_clear_bookmarks_confirm
                        }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (dialogType) {
                            ClearDialogType.STATS -> viewModel.clearStudyStats()
                            ClearDialogType.BOOKMARKS -> viewModel.clearBookmarks()
                        }
                        pendingClearDialog = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.reset),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClearDialog = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun SwitchPreferenceRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionPreferenceRow(
    title: String,
    description: String,
    isDestructive: Boolean,
    onClick: (() -> Unit)?
) {
    val modifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    } else {
        Modifier.fillMaxWidth()
    }

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
