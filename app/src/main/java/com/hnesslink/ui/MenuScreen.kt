package com.hnesslink.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hnesslink.R
import com.hnesslink.ble.BlePermissions
import com.hnesslink.ui.theme.HnessColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HomeTile(
    val labelRes: Int,
    val screen: AppScreen,
)

// Same order as HnessViewModel.MENU_TILES so the bike keys cycle in this order.
private val HOME_TILES = listOf(
    HomeTile(R.string.home_maps, AppScreen.NAVIGATION),
    HomeTile(R.string.home_calls, AppScreen.CALL),
    HomeTile(R.string.rs_message, AppScreen.MESSAGE),
    HomeTile(R.string.rs_music, AppScreen.MUSIC),
    HomeTile(R.string.rs_camera, AppScreen.CAMERA),
    HomeTile(R.string.rs_volume, AppScreen.VOLUME),
    HomeTile(R.string.rs_trip_history, AppScreen.RIDES),
    HomeTile(R.string.rs_settings, AppScreen.SETTINGS),
    HomeTile(R.string.rs_assistant, AppScreen.ASSISTANT),
)

internal fun homeLabelRes(index: Int): Int? = HOME_TILES.getOrNull(index)?.labelRes

/** HnessLink home: large clock, bike state and a plain text menu. */
@Composable
fun MenuScreen(vm: HnessViewModel) {
    val context = LocalContext.current
    val state by vm.mainState.collectAsStateWithLifecycle()
    val selected by vm.menuSelection.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val configuration = LocalConfiguration.current
    val compact = configuration.screenHeightDp < 480

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        vm.refreshSystemState()
        vm.refreshWeather()
    }

    LaunchedEffect(Unit) {
        if (state.hasLocation && state.weather.current == null) vm.refreshWeather()
    }

    LaunchedEffect(selected) {
        try {
            val target = selected.coerceIn(0, HOME_TILES.size - 1)
            val layout = listState.layoutInfo
            val row = layout.visibleItemsInfo.firstOrNull { it.index == target }
            val visible = row != null && row.offset >= 0 && row.offset + row.size <= layout.viewportEndOffset
            if (!visible) listState.animateScrollToItem(target)
        } catch (_: Exception) {
            // Ignore scroll errors on a short screen.
        }
    }

    val weather = state.weather.current
    val weatherText = if (weather != null) {
        String.format(Locale.US, "%.0f°C %s", weather.temperatureC, weather.condition)
    } else {
        stringResource(R.string.rs_tap_for_weather)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .gridBackground()
            .statusBarsPadding(),
    ) {
        if (state.showDisconnectedBanner) {
            DisconnectedBanner(onReconnect = { vm.navigate(Route(AppScreen.CONNECTION)) })
        }

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clickable { vm.navigate(Route(AppScreen.CONNECTION)) }
                        .padding(vertical = if (compact) 8.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (state.connected) HnessColors.Connected else HnessColors.Disconnected,
                            ),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            if (state.connected) R.string.rs_bike_connected else R.string.rs_bike_disconnected,
                        ),
                        fontSize = 14.sp,
                        color = HnessColors.TextPrimary,
                        maxLines = 1,
                    )
                }
                Text(
                    text = weatherText,
                    fontSize = 14.sp,
                    color = HnessColors.TextSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (BlePermissions.hasLocation(context)) {
                                vm.refreshWeather()
                            } else {
                                locationLauncher.launch(BlePermissions.locationRequestable())
                            }
                        }
                        .padding(start = 16.dp, top = 14.dp, bottom = 14.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                HomeClock(compact = compact, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable { vm.setLightMode(!HnessColors.light) },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_contrast),
                        contentDescription = stringResource(
                            if (HnessColors.light) R.string.home_use_dark else R.string.home_use_light,
                        ),
                        tint = HnessColors.TextPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                bottom = 24.dp,
            ),
        ) {
            itemsIndexed(HOME_TILES) { index, tile ->
                val isSelected = index == selected
                val onClick = {
                    vm.selectMenuTile(index)
                    if (tile.screen == AppScreen.ASSISTANT) {
                        vm.openGoogleAssistant()
                    } else {
                        vm.navigate(Route(tile.screen))
                    }
                }
                val detail = when (tile.screen) {
                    AppScreen.NAVIGATION -> state.navigationInfo?.let { nav ->
                        if (nav.voiceOnly) {
                            stringResource(R.string.nav_voice_only)
                        } else {
                            listOf(nav.distance, nav.instruction).filter { it.isNotBlank() }.joinToString(" · ")
                        }
                    }
                    AppScreen.CALL -> state.recentCalls.firstOrNull()?.name
                    AppScreen.MUSIC -> state.music.title
                    else -> null
                }
                HnMenuRow(
                    label = stringResource(tile.labelRes),
                    detail = detail,
                    selected = isSelected,
                    onClick = onClick,
                )
            }
        }
    }
}

/** Large clock with its own state so only this header redraws when the minute changes. */
@Composable
private fun HomeClock(compact: Boolean, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(10_000)
        }
    }

    Column(modifier = modifier) {
        Text(
            text = timeFormat.format(Date(now)),
            fontSize = if (compact) 44.sp else 88.sp,
            lineHeight = if (compact) 48.sp else 96.sp,
            letterSpacing = (-0.04).em,
            color = HnessColors.TextPrimary,
            maxLines = 1,
        )
        Text(
            text = dateFormat.format(Date(now)),
            fontSize = if (compact) 14.sp else 16.sp,
            color = HnessColors.TextSecondary,
            maxLines = 1,
        )
    }
}
