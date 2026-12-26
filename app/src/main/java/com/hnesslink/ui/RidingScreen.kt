package com.hnesslink.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hnesslink.R
import com.hnesslink.nav.NavigationInfo
import com.hnesslink.ui.theme.HnessColors
import kotlinx.coroutines.delay
import java.util.Locale

private const val SPEED_STALE_MS = 5_000L

private class RidingAction(val label: String, val detail: String?, val run: () -> Unit)

/** Splits "Turn right onto Ring Road" into "Turn right onto" and "Ring Road". */
internal fun splitStreet(instruction: String): Pair<String, String> {
    val match = Regex("""^(.*?\b(?:onto|on|toward|towards))\s+(.+)$""", RegexOption.IGNORE_CASE).find(instruction.trim())
        ?: return "" to instruction.trim()
    return match.groupValues[1] to match.groupValues[2]
}

/** Reads the turn without the street name, so "Cleft Road" is not a left turn. */
internal fun turnFor(instruction: String): TurnType =
    turnTypeFor(splitStreet(instruction).first.ifEmpty { instruction })

/** Splits "350 m" into "350" and "m". */
internal fun splitDistance(distance: String): Pair<String, String> {
    val number = distance.trim().takeWhile { it.isDigit() || it == '.' || it == ',' }
    return number to distance.trim().removePrefix(number).trim()
}

/** Turn guidance for riding: distance, arrow, street and speed, plus four rows for the bike keys. */
@Composable
fun RidingScreen(vm: HnessViewModel, info: NavigationInfo) {
    val state by vm.mainState.collectAsStateWithLifecycle()
    val compact = LocalConfiguration.current.screenHeightDp < 480
    LiveLocationEffect(vm)

    val petrol = stringResource(R.string.ride_petrol)
    val music = state.music
    val actions = listOf(
        RidingAction(
            stringResource(R.string.rs_music),
            music.title?.let { if (music.playing) it else stringResource(R.string.ride_paused) },
            vm::togglePlayPause,
        ),
        RidingAction(stringResource(R.string.home_calls), null) { vm.navigate(Route(AppScreen.CALL)) },
        RidingAction(petrol, stringResource(R.string.ride_in_maps)) { vm.searchNearby(petrol) },
        RidingAction(stringResource(R.string.ride_open_maps), null, vm::openMapApp),
    )
    var selected by remember { mutableIntStateOf(0) }
    val onKey = rememberUpdatedState<(ScreenKeyEvent) -> Unit> { key ->
        when (key) {
            ScreenKeyEvent.UP -> selected = (selected - 1 + actions.size) % actions.size
            ScreenKeyEvent.DOWN -> selected = (selected + 1) % actions.size
            ScreenKeyEvent.ENTER -> actions[selected].run()
            ScreenKeyEvent.BACK -> vm.back()
        }
    }
    LaunchedEffect(Unit) {
        vm.screenKeyEvents.collect { onKey.value(it) }
    }

    val rows: @Composable () -> Unit = {
        actions.forEachIndexed { index, action ->
            HnMenuRow(action.label, action.detail, selected = index == selected, onClick = action.run)
        }
    }
    val screen = Modifier
        .fillMaxSize()
        .gridBackground()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 24.dp)
    if (compact) {
        Row(screen, horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            Column(Modifier.weight(1f)) { Guidance(vm, info, compact = true) }
            Column(Modifier.weight(1f)) { rows() }
        }
    } else {
        Column(screen) {
            Column(Modifier.weight(1f)) { Guidance(vm, info, compact = false) }
            rows()
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun Guidance(vm: HnessViewModel, info: NavigationInfo, compact: Boolean) {
    val live by vm.liveMapState.collectAsStateWithLifecycle()
    val now by produceState(SystemClock.elapsedRealtime()) {
        while (true) {
            delay(1_000)
            value = SystemClock.elapsedRealtime()
        }
    }
    val fresh = live.speedAtMs > 0L && now - live.speedAtMs < SPEED_STALE_MS
    val speed = if (fresh) String.format(Locale.US, "%.0f", live.speedKmh) else "–"
    val (number, unit) = splitDistance(info.distance)
    val (lead, street) = splitStreet(info.instruction)

    if (number.isNotEmpty()) {
        BigNumber(number, unit, if (compact) 64 else 104)
    }
    if (info.voiceOnly) {
        Text(
            text = stringResource(R.string.ride_no_turn),
            fontSize = 16.sp,
            color = HnessColors.TextSecondary,
        )
    } else {
        Icon(
            painter = painterResource(turnIcon(info.instruction)),
            contentDescription = null,
            tint = HnessColors.Accent,
            modifier = Modifier.size(if (compact) 64.dp else 132.dp),
        )
    }
    if (lead.isNotEmpty()) {
        Text(text = lead, fontSize = 17.sp, color = HnessColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Text(
        text = street,
        fontSize = if (compact) 22.sp else 30.sp,
        lineHeight = if (compact) 26.sp else 35.sp,
        fontWeight = FontWeight.Bold,
        color = HnessColors.TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(if (compact) 4.dp else 12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        BigNumber(speed, "km/h", if (compact) 36 else 60)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            if (info.eta.isNotBlank()) {
                Text(text = info.eta, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = HnessColors.TextPrimary)
            }
            if (info.tripSummary.isNotBlank()) {
                Text(
                    text = info.tripSummary,
                    fontSize = 15.sp,
                    color = HnessColors.TextSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun BigNumber(number: String, unit: String, size: Int) {
    Row {
        Text(
            text = number,
            fontSize = size.sp,
            lineHeight = (size * 1.1f).sp,
            fontWeight = FontWeight.Bold,
            color = HnessColors.TextPrimary,
            maxLines = 1,
            modifier = Modifier.alignByBaseline(),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = unit,
            fontSize = (size * 0.35f).coerceAtLeast(18f).sp,
            color = HnessColors.TextPrimary,
            maxLines = 1,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

private fun turnIcon(instruction: String): Int = when (turnFor(instruction)) {
    TurnType.LEFT -> R.drawable.ic_turn_left
    TurnType.RIGHT -> R.drawable.ic_turn_right
    TurnType.UTURN -> R.drawable.ic_turn_uturn
    TurnType.ROUNDABOUT -> R.drawable.ic_turn_roundabout
    TurnType.STRAIGHT -> R.drawable.ic_turn_straight
}
