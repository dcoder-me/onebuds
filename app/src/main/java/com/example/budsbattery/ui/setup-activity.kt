package com.example.budsbattery.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.budsbattery.R
import com.example.budsbattery.service.startBatteryRead
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

private val SCREEN_PADDING = 16.dp
private val SECTION_SPACING = 12.dp
private val TOP_BAR_HEIGHT = 64.dp
private val TITLE_SIZE = 34.sp
private val BAR_BUTTON_GAP = 10.dp
private val FROST_BLUR = 24.dp
private const val FROST_TINT = 0.55f
private val FROST_FADE = 20.dp

// The small title fades into the bar over this much scroll, as the large one slides under it
private val TITLE_FADE_DISTANCE = 56.dp

/** The app screen: large title, battery, noise control, connected devices, then settings. Also opens from the tile's long-press. */
class SetupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 15+ always draws behind the system bars, so the screen pads itself instead
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            BudsTheme { SetupScreen() }
        }
    }
}

// === NOTE: === Content scrolls under a floating glass bar, as in the system Phone and Messages apps; the bar
// blurs what passes beneath it, so the content is the haze source and the bar's buttons are the effect
@Composable
private fun SetupScreen() {
    val haze = remember { HazeState() }
    val scroll = rememberScrollState()
    Box(modifier = Modifier.fillMaxSize().background(LocalOsPalette.current.background)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(haze)
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = SCREEN_PADDING)
                .padding(top = TOP_BAR_HEIGHT, bottom = SCREEN_PADDING),
            verticalArrangement = Arrangement.spacedBy(SECTION_SPACING),
        ) {
            LargeTitle()
            PermissionCard()
            BatteryCard()
            NoiseCard()
            DevicesCard()
            SettingsCard()
        }
        TopFrost(haze)
        TopBar(haze, scroll)
    }
}

// Frosted strip behind the status bar and the buttons: full blur at the top, fading out toward the content,
// so scrolling cards melt into the bar instead of cutting off under it
@Composable
private fun TopFrost(haze: HazeState) {
    val palette = LocalOsPalette.current
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(statusBar + TOP_BAR_HEIGHT + FROST_FADE)
            .hazeEffect(haze) {
                backgroundColor = palette.background
                tints = listOf(HazeTint(palette.background.copy(alpha = FROST_TINT)))
                blurRadius = FROST_BLUR
                progressive = HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f)
            },
    )
}

@Composable
private fun LargeTitle() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) {
        Text(stringResource(R.string.app_name), fontSize = TITLE_SIZE, fontWeight = FontWeight.Medium, color = LocalOsPalette.current.label)
        BudsChip()
    }
}

@Composable
private fun TopBar(haze: HazeState, scroll: ScrollState) {
    val context = LocalContext.current
    val fadePx = with(LocalDensity.current) { TITLE_FADE_DISTANCE.toPx() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BAR_BUTTON_GAP),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = SCREEN_PADDING, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = LocalOsPalette.current.label,
            modifier = Modifier.padding(start = 4.dp).alpha((scroll.value / fadePx).coerceIn(0f, 1f)),
        )
        Spacer(Modifier.weight(1f))
        GlassCircleButton(R.drawable.ic_audio_share, stringResource(R.string.audio_sharing), haze) { openAudioSharing(context) }
        GlassCircleButton(R.drawable.ic_refresh, stringResource(R.string.refresh), haze) {
            startBatteryRead(context.applicationContext, refresh = true)
        }
    }
}
