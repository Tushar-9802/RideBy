package com.hnesslink

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hnesslink.ui.HnessLinkRoot
import com.hnesslink.ui.HnessViewModel
import com.hnesslink.ui.gridBackground
import com.hnesslink.ui.theme.HnessColors
import com.hnesslink.ui.theme.HnessLinkTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: HnessViewModel by viewModels {
        HnessViewModel.factory(application as HnessLinkApp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HnessColors.light = (application as HnessLinkApp).settings.state.value.lightMode
        setContent {
            LaunchedEffect(HnessColors.light) {
                val bars = if (HnessColors.light) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            var showSplash by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(900)
                showSplash = false
            }
            if (showSplash) {
                HnessLinkTheme { HnessSplash() }
            } else {
                val state by viewModel.settingsState.collectAsStateWithLifecycle()
                HnessLinkTheme(fontSize = state.settings.fontSize) {
                    HnessLinkRoot(viewModel)
                }
            }
        }
    }
}

/** Simple splash: dark screen with the HnessLink route mark. */
@Composable
private fun HnessSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .gridBackground(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_brand_mark),
                contentDescription = stringResource(R.string.app_name),
                colorFilter = if (HnessColors.light) ColorFilter.tint(HnessColors.TextPrimary) else null,
                modifier = Modifier.size(132.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = HnessColors.TextPrimary,
            )
        }
    }
}
