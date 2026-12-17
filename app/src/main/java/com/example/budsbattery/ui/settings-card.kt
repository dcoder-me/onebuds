package com.example.budsbattery.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.budsbattery.R
import com.example.budsbattery.data.liveUpdateFlow
import com.example.budsbattery.data.saveLiveUpdate
import com.example.budsbattery.service.refreshSurfaces
import kotlinx.coroutines.launch


/** Asks for the permissions the app needs. Shown only while one is missing. */
@Composable
fun PermissionCard() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasSetupPermissions(context)) }
    // Re-checked on every return, so a permission granted in Settings hides the card
    LifecycleResumeEffect(Unit) {
        granted = hasSetupPermissions(context)
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasSetupPermissions(context)
        // Android hides the dialog after two denials, so the only way left is Settings
        if (!granted) {
            showToast(context, R.string.allow_in_settings)
            openAppSettings(context)
        }
    }
    if (granted) return
    GroupCard {
        GroupRow(stringResource(R.string.permissions_title), stringResource(R.string.permissions_body)) {
            AllowButton { launcher.launch(SETUP_PERMISSIONS) }
        }
    }
}

/** On/off switches: Live Update and the launcher icon. */
@Composable
fun SettingsCard() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(stringResource(R.string.section_settings))
        GroupCard {
            LiveUpdateRow()
            RowDivider()
            IconRow()
        }
    }
}

// Blue glass capsule, like the system's inline buttons; it squishes under the finger like every other control
@Composable
private fun AllowButton(onClick: () -> Unit) {
    val palette = LocalOsPalette.current
    Text(
        text = stringResource(R.string.action_allow),
        color = Color.White,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .jelly(pressScale = KEY_PRESS_SCALE)
            .clip(CircleShape)
            .background(palette.accent)
            .touchGlow(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
private fun LiveUpdateRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by remember { liveUpdateFlow(context.applicationContext) }.collectAsState(initial = true)
    var allowed by remember { mutableStateOf(canPinToTop(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = canPinToTop(context)
        onPauseOrDispose { }
    }
    // On only when both the app wants it and Android allows it, so the switch never claims what the phone refuses
    val on = enabled && allowed
    val body = when {
        on -> R.string.live_update_on
        enabled -> R.string.live_update_blocked
        else -> R.string.live_update_off
    }
    GroupRow(stringResource(R.string.live_update_title), stringResource(body)) {
        OsSwitch(
            checked = on,
            onCheckedChange = { checked ->
                scope.launch {
                    saveLiveUpdate(context, checked)
                    refreshSurfaces(context.applicationContext)
                }
                if (checked && !allowed) openPinSettings(context)
            },
        )
    }
}

@Composable
private fun IconRow() {
    val context = LocalContext.current
    var visible by remember { mutableStateOf(isLauncherIconVisible(context)) }
    GroupRow(stringResource(R.string.show_app_icon), stringResource(R.string.show_app_icon_body)) {
        OsSwitch(
            checked = visible,
            onCheckedChange = { checked ->
                setLauncherIconVisible(context, checked)
                visible = checked
            },
        )
    }
}
