package com.hnesslink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hnesslink.R
import com.hnesslink.ui.theme.HnessColors

/** Music screen: now playing and two big controls. The player picker is in the header. */
@Composable
fun MusicScreen(vm: HnessViewModel) {
    val state by vm.mainState.collectAsStateWithLifecycle()
    val settingsState by vm.settingsState.collectAsStateWithLifecycle()
    val music = state.music
    val apps = settingsState.musicApps
    val selectedPackage = settingsState.settings.musicAppPackage
    val activePackage = music.activePackage
    val activeLabel = activePackage?.let { pkg ->
        apps.firstOrNull { it.packageName == pkg }?.label ?: pkg
    }
    val selectedLabel = when {
        selectedPackage.isNotBlank() -> apps.firstOrNull { it.packageName == selectedPackage }?.label ?: selectedPackage
        activeLabel != null -> activeLabel
        else -> stringResource(R.string.settings_music_auto)
    }
    var showPicker by remember { mutableStateOf(false) }
    val compact = LocalConfiguration.current.screenHeightDp < 480

    LaunchedEffect(Unit) {
        vm.refreshSettingsExtras()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HnessColors.Background)
            .statusBarsPadding(),
    ) {
        HnHeader(
            title = stringResource(R.string.rs_music),
            onBack = vm::back,
            compact = compact,
            trailing = {
                Row(
                    modifier = Modifier
                        .widthIn(max = 156.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { showPicker = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = HnessColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(text = "▾", fontSize = 14.sp, color = HnessColors.Accent)
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = music.title ?: stringResource(R.string.music_no_music),
                fontSize = if (compact) 24.sp else 38.sp,
                lineHeight = if (compact) 30.sp else 46.sp,
                color = HnessColors.TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = music.artist ?: stringResource(R.string.rs_music_hint),
                fontSize = if (compact) 16.sp else 19.sp,
                color = HnessColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HnActionButton(
                onClick = vm::togglePlayPause,
                modifier = Modifier.weight(1f),
                containerColor = HnessColors.Action,
                height = if (compact) 72 else 92,
            ) {
                Icon(
                    painter = painterResource(
                        if (music.playing) R.drawable.ic_pause else R.drawable.ic_play,
                    ),
                    contentDescription = stringResource(
                        if (music.playing) R.string.music_pause else R.string.music_play,
                    ),
                    tint = HnessColors.OnAction,
                    modifier = Modifier.size(if (compact) 32.dp else 40.dp),
                )
            }
            HnActionButton(
                onClick = vm::nextTrack,
                modifier = Modifier.weight(1f),
                containerColor = HnessColors.SurfaceVariant,
                height = if (compact) 72 else 92,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_next),
                    contentDescription = stringResource(R.string.music_next),
                    tint = HnessColors.TextPrimary,
                    modifier = Modifier.size(if (compact) 32.dp else 40.dp),
                )
            }
        }
        Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
        Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            containerColor = HnessColors.Surface,
            titleContentColor = HnessColors.TextPrimary,
            textContentColor = HnessColors.TextPrimary,
            title = { Text(stringResource(R.string.rs_active_player)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    MusicAppRow(
                        label = stringResource(R.string.settings_music_auto),
                        selected = selectedPackage.isBlank(),
                        onClick = {
                            vm.setMusicAppPackage("")
                            showPicker = false
                        },
                    )
                    apps.forEach { app ->
                        val label = if (app.packageName == activePackage) {
                            "${app.label} (${stringResource(R.string.rs_playing)})"
                        } else {
                            app.label
                        }
                        MusicAppRow(
                            label = label,
                            selected = selectedPackage == app.packageName,
                            onClick = {
                                vm.setMusicAppPackage(app.packageName)
                                showPicker = false
                            },
                        )
                    }
                    if (apps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.rs_no_music_apps),
                            fontSize = 16.sp,
                            color = HnessColors.TextSecondary,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.common_close), color = HnessColors.Accent)
                }
            },
        )
    }
}

@Composable
private fun MusicAppRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) HnessColors.SelectedSurface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) HnessColors.Accent else HnessColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Text(text = "✓", fontSize = 18.sp, color = HnessColors.Accent)
        }
    }
}
