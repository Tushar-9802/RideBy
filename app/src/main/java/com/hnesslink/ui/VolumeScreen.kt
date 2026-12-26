package com.hnesslink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hnesslink.R
import com.hnesslink.ui.theme.HnessColors
import kotlin.math.roundToInt

/** Volume screen: one clear job with one big slider. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolumeScreen(vm: HnessViewModel) {
    val volumeState by vm.mediaVolumeState.collectAsStateWithLifecycle()
    val current = volumeState.first
    val max = volumeState.second.coerceAtLeast(1)
    val compact = LocalConfiguration.current.screenHeightDp < 480

    LaunchedEffect(Unit) {
        vm.refreshMediaVolume()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HnessColors.Background)
            .statusBarsPadding(),
    ) {
        HnHeader(
            title = stringResource(R.string.rs_volume),
            onBack = vm::back,
            compact = compact,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "${current * 100 / max}%",
                fontSize = if (compact) 48.sp else 96.sp,
                lineHeight = if (compact) 54.sp else 104.sp,
                color = HnessColors.TextPrimary,
            )
            Spacer(Modifier.height(if (compact) 8.dp else 28.dp))
            Slider(
                value = current.toFloat(),
                onValueChange = { value -> vm.setMediaVolume(value.roundToInt()) },
                valueRange = 0f..max.toFloat(),
                steps = (max - 1).coerceAtLeast(0),
                thumb = { Box(Modifier.size(width = 4.dp, height = 36.dp).background(HnessColors.Accent)) },
                track = { slider ->
                    val fraction = (slider.value / max).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(2.dp).background(HnessColors.Outline)) {
                        Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(HnessColors.Accent))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
    }
}
