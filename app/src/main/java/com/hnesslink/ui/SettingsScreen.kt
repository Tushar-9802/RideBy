package com.hnesslink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hnesslink.FontSizeSetting
import com.hnesslink.MapApp
import com.hnesslink.R
import com.hnesslink.PhotoSize
import com.hnesslink.ble.CameraAppService
import com.hnesslink.ui.theme.HnessColors

private enum class SettingsDialog { MUSIC, MAP, FONT, WHATS_NEW, ABOUT }

private enum class SettingsRow { NAV_APP, MUSIC_APP, FONT_SIZE, NETWORK, KEEP_SCREEN_ON, LIGHT_MODE,
    CAMERA_APP, PHOTO_SIZE, SPEAK_MENU, BIKE, WHATS_NEW, ABOUT }

/** Settings screen: map app, music app, font, network, screen, bike connection and About. */
@Composable
fun SettingsScreen(vm: HnessViewModel) {
    val state by vm.settingsState.collectAsStateWithLifecycle()
    val settings = state.settings
    val compact = LocalConfiguration.current.screenHeightDp < 480
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    var dialogSel by remember { mutableIntStateOf(0) }
    var selectedRow by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    val musicLabel = when {
        settings.musicAppPackage.isBlank() -> stringResource(R.string.settings_music_auto)
        else -> state.musicApps.firstOrNull { it.packageName == settings.musicAppPackage }?.label
            ?: settings.musicAppPackage
    }
    val autoMusicLabel = stringResource(R.string.settings_music_auto)
    val musicOptions = listOf(autoMusicLabel to settings.musicAppPackage.isBlank()) +
        state.musicApps.map { it.label to (settings.musicAppPackage == it.packageName) }
    val mapOptions = MapApp.entries.map { it.label to (settings.mapApp == it) }
    val fontOptions = FontSizeSetting.entries.map { it.label to (settings.fontSize == it) }

    val cameraApp = vm.cameraApp
    val canPickSize = cameraApp?.sizeButton != null && settings.useCameraApp
    val rows = SettingsRow.entries.filter { row ->
        when (row) {
            SettingsRow.CAMERA_APP -> cameraApp != null
            SettingsRow.PHOTO_SIZE -> canPickSize
            else -> true
        }
    }
    val current = rows[selectedRow.coerceIn(0, rows.lastIndex)]

    fun openRow(row: SettingsRow) {
        when (row) {
            SettingsRow.NAV_APP -> {
                dialogSel = MapApp.entries.indexOf(settings.mapApp).coerceAtLeast(0)
                dialog = SettingsDialog.MAP
            }
            SettingsRow.MUSIC_APP -> {
                dialogSel = if (settings.musicAppPackage.isBlank()) {
                    0
                } else {
                    state.musicApps.indexOfFirst { it.packageName == settings.musicAppPackage }
                        .let { if (it < 0) 0 else it + 1 }
                }
                dialog = SettingsDialog.MUSIC
            }
            SettingsRow.FONT_SIZE -> {
                dialogSel = FontSizeSetting.entries.indexOf(settings.fontSize).coerceAtLeast(0)
                dialog = SettingsDialog.FONT
            }
            SettingsRow.NETWORK -> vm.setNetworkEnabled(!settings.networkEnabled)
            SettingsRow.KEEP_SCREEN_ON -> vm.setKeepScreenOn(!settings.keepScreenOn)
            SettingsRow.LIGHT_MODE -> vm.setLightMode(!settings.lightMode)
            SettingsRow.CAMERA_APP -> vm.setUseCameraApp(!settings.useCameraApp)
            SettingsRow.PHOTO_SIZE -> vm.setPhotoSize(if (settings.photoSize == PhotoSize.MP50) PhotoSize.MP12 else PhotoSize.MP50)
            SettingsRow.SPEAK_MENU -> vm.setSpeakMenu(!settings.speakMenu)
            SettingsRow.BIKE -> vm.navigate(Route(AppScreen.CONNECTION))
            SettingsRow.WHATS_NEW -> {
                dialogSel = 0
                dialog = SettingsDialog.WHATS_NEW
            }
            SettingsRow.ABOUT -> {
                dialogSel = 0
                dialog = SettingsDialog.ABOUT
            }
        }
    }

    fun selectDialogOption(index: Int) {
        when (dialog) {
            SettingsDialog.MUSIC -> {
                if (index == 0) {
                    vm.setMusicAppPackage("")
                } else {
                    state.musicApps.getOrNull(index - 1)?.let { vm.setMusicAppPackage(it.packageName) }
                }
                dialog = null
            }
            SettingsDialog.MAP -> {
                MapApp.entries.getOrNull(index)?.let { vm.setMapApp(it) }
                dialog = null
            }
            SettingsDialog.FONT -> {
                FontSizeSetting.entries.getOrNull(index)?.let { vm.setFontSize(it) }
                dialog = null
            }
            SettingsDialog.WHATS_NEW -> dialog = null
            SettingsDialog.ABOUT -> dialog = null
            null -> Unit
        }
    }

    fun optionCount(): Int = when (dialog) {
        SettingsDialog.MUSIC -> musicOptions.size
        SettingsDialog.MAP -> mapOptions.size
        SettingsDialog.FONT -> fontOptions.size
        SettingsDialog.WHATS_NEW -> 1
        SettingsDialog.ABOUT -> 1
        null -> 0
    }

    val currentOnKey = rememberUpdatedState<(ScreenKeyEvent) -> Unit> { key ->
        if (dialog != null) {
            val count = optionCount()
            when (key) {
                ScreenKeyEvent.UP -> if (count > 0) dialogSel = (dialogSel - 1 + count) % count
                ScreenKeyEvent.DOWN -> if (count > 0) dialogSel = (dialogSel + 1) % count
                ScreenKeyEvent.ENTER -> selectDialogOption(dialogSel)
                ScreenKeyEvent.BACK -> dialog = null
            }
        } else {
            when (key) {
                ScreenKeyEvent.UP ->
                    selectedRow = (selectedRow - 1 + rows.size) % rows.size
                ScreenKeyEvent.DOWN ->
                    selectedRow = (selectedRow + 1) % rows.size
                ScreenKeyEvent.ENTER -> openRow(current)
                ScreenKeyEvent.BACK -> vm.back()
            }
        }
    }
    LaunchedEffect(Unit) {
        vm.screenKeyEvents.collect { currentOnKey.value(it) }
    }
    LaunchedEffect(selectedRow) {
        try {
            scrollState.animateScrollTo((selectedRow * 88 * density.density).toInt())
        } catch (_: Exception) {
            // Ignore scroll errors on a short screen.
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .gridBackground()
            .statusBarsPadding(),
    ) {
        HnHeader(
            title = stringResource(R.string.rs_settings),
            onBack = vm::back,
            compact = compact,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
                .padding(top = if (compact) 4.dp else 8.dp),
                    ) {
            HnSectionLabel(stringResource(R.string.rs_quick_settings))
            HnListRow(
                title = stringResource(R.string.settings_nav_app),
                subtitle = settings.mapApp.label,
                selected = current == SettingsRow.NAV_APP,
                onClick = { openRow(SettingsRow.NAV_APP) },
            )

            Spacer(Modifier.height(2.dp))
            HnSectionLabel(stringResource(R.string.rs_advanced_settings))
            HnListRow(
                title = stringResource(R.string.rs_active_player),
                subtitle = musicLabel,
                selected = current == SettingsRow.MUSIC_APP,
                onClick = { openRow(SettingsRow.MUSIC_APP) },
            )
            HnListRow(
                title = stringResource(R.string.settings_font_size),
                subtitle = settings.fontSize.label,
                selected = current == SettingsRow.FONT_SIZE,
                onClick = { openRow(SettingsRow.FONT_SIZE) },
            )
            HnToggleRow(
                title = stringResource(R.string.settings_network_access),
                subtitle = stringResource(
                    if (settings.networkEnabled) R.string.settings_network_on else R.string.settings_network_off,
                ),
                checked = settings.networkEnabled,
                onToggle = { openRow(SettingsRow.NETWORK) },
                selected = current == SettingsRow.NETWORK,
            )
            HnToggleRow(
                title = stringResource(R.string.settings_keep_screen_on),
                subtitle = stringResource(
                    if (settings.keepScreenOn) {
                        R.string.settings_keep_screen_on_desc
                    } else {
                        R.string.settings_off
                    },
                ),
                checked = settings.keepScreenOn,
                onToggle = { openRow(SettingsRow.KEEP_SCREEN_ON) },
                selected = current == SettingsRow.KEEP_SCREEN_ON,
            )
            HnToggleRow(
                title = stringResource(R.string.settings_light_mode),
                subtitle = stringResource(
                    if (settings.lightMode) R.string.settings_light_mode_desc else R.string.settings_off,
                ),
                checked = settings.lightMode,
                onToggle = { openRow(SettingsRow.LIGHT_MODE) },
                selected = current == SettingsRow.LIGHT_MODE,
            )
            if (cameraApp != null) {
                HnToggleRow(
                    title = cameraApp.label,
                    subtitle = stringResource(
                        when {
                            !settings.useCameraApp -> R.string.settings_off
                            CameraAppService.isOn -> R.string.settings_camera_app_on
                            else -> R.string.settings_camera_app_access
                        },
                    ),
                    checked = settings.useCameraApp,
                    onToggle = { openRow(SettingsRow.CAMERA_APP) },
                    selected = current == SettingsRow.CAMERA_APP,
                )
            }
            if (canPickSize) {
                HnListRow(
                    title = stringResource(R.string.settings_photo_size),
                    subtitle = settings.photoSize.label,
                    selected = current == SettingsRow.PHOTO_SIZE,
                    onClick = { openRow(SettingsRow.PHOTO_SIZE) },
                )
            }
            HnToggleRow(
                title = stringResource(R.string.settings_speak_menu),
                subtitle = stringResource(
                    if (settings.speakMenu) R.string.settings_speak_menu_on else R.string.settings_off,
                ),
                checked = settings.speakMenu,
                onToggle = { openRow(SettingsRow.SPEAK_MENU) },
                selected = current == SettingsRow.SPEAK_MENU,
            )
            HnListRow(
                title = stringResource(R.string.rs_bike_connection),
                subtitle = stringResource(
                    if (state.connected) R.string.rs_connected else R.string.rs_not_connected,
                ),
                selected = current == SettingsRow.BIKE,
                onClick = { openRow(SettingsRow.BIKE) },
            )
            HnListRow(
                title = stringResource(R.string.settings_whats_new),
                subtitle = stringResource(R.string.whats_new_title),
                selected = current == SettingsRow.WHATS_NEW,
                onClick = { openRow(SettingsRow.WHATS_NEW) },
            )
            HnListRow(
                title = stringResource(R.string.settings_about),
                subtitle = stringResource(R.string.about_version),
                selected = current == SettingsRow.ABOUT,
                onClick = { openRow(SettingsRow.ABOUT) },
            )
            vm.phoneCamera.summary()?.let { summary ->
                Text(
                    text = stringResource(R.string.settings_own_camera, summary),
                    fontSize = 15.sp,
                    color = HnessColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            Text(
                text = stringResource(R.string.settings_battery_hint),
                fontSize = 15.sp,
                color = HnessColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(8.dp))
        Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
    }

    when (dialog) {
        SettingsDialog.MUSIC -> ChoiceDialog(
            title = stringResource(R.string.rs_active_player),
            options = musicOptions,
            selectedIndex = dialogSel,
            onDismiss = { dialog = null },
            onSelect = { index ->
                dialogSel = index
                selectDialogOption(index)
            },
        )

        SettingsDialog.MAP -> ChoiceDialog(
            title = stringResource(R.string.settings_nav_app),
            options = mapOptions,
            selectedIndex = dialogSel,
            onDismiss = { dialog = null },
            onSelect = { index ->
                dialogSel = index
                selectDialogOption(index)
            },
        )

        SettingsDialog.FONT -> ChoiceDialog(
            title = stringResource(R.string.settings_font_size),
            options = fontOptions,
            selectedIndex = dialogSel,
            onDismiss = { dialog = null },
            onSelect = { index ->
                dialogSel = index
                selectDialogOption(index)
            },
        )

        SettingsDialog.WHATS_NEW -> AlertDialog(
            onDismissRequest = { dialog = null },
            containerColor = HnessColors.Surface,
            titleContentColor = HnessColors.TextPrimary,
            textContentColor = HnessColors.TextPrimary,
            title = { Text(stringResource(R.string.whats_new_title)) },
            text = {
                Text(
                    text = stringResource(R.string.whats_new_body),
                    fontSize = 17.sp,
                    lineHeight = 26.sp,
                    color = HnessColors.TextPrimary,
                )
            },
            confirmButton = {
                TextButton(onClick = { dialog = null }) {
                    Text(stringResource(R.string.common_close), color = HnessColors.Accent)
                }
            },
        )

        SettingsDialog.ABOUT -> AlertDialog(
            onDismissRequest = { dialog = null },
            containerColor = HnessColors.Surface,
            titleContentColor = HnessColors.TextPrimary,
            textContentColor = HnessColors.TextPrimary,
            title = { Text(stringResource(R.string.settings_about)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = HnessColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_version),
                        fontSize = 17.sp,
                        color = HnessColors.TextSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        fontSize = 16.sp,
                        color = HnessColors.TextSecondary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { dialog = null }) {
                    Text(stringResource(R.string.common_close), color = HnessColors.Accent)
                }
            },
        )

        null -> Unit
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    selectedIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HnessColors.Surface,
        titleContentColor = HnessColors.TextPrimary,
        textContentColor = HnessColors.TextPrimary,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEachIndexed { index, (label, selected) ->
                    val rowSelected = selectedIndex == index
                    val shape = RoundedCornerShape(4.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(
                                if (rowSelected) HnessColors.Action else Color.Transparent,
                            )
                            .clickable { onSelect(index) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            fontSize = 18.sp,
                            fontWeight = if (rowSelected) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                selected && !rowSelected -> HnessColors.Accent
                                else -> rowTextColor(rowSelected)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Text(
                                text = "✓",
                                fontSize = 19.sp,
                                color = if (rowSelected) HnessColors.OnAction else HnessColors.Accent,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close), color = HnessColors.Accent)
            }
        },
    )
}
