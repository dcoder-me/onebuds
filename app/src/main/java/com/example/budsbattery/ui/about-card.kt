package com.example.budsbattery.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.budsbattery.R

/** About: what the app is and which version is installed, read from the package so it never goes stale. */
@Composable
fun AboutCard() {
    val context = LocalContext.current
    val version = remember { installedVersion(context) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(stringResource(R.string.section_about))
        GroupCard {
            GroupRow(stringResource(R.string.app_name), stringResource(R.string.about_body), leading = R.drawable.ic_buds)
            RowDivider()
            GroupRow(stringResource(R.string.about_version)) {
                Text(version, color = LocalOsPalette.current.secondary)
            }
        }
    }
}

private fun installedVersion(context: Context): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return versionLabel(info.versionName, info.longVersionCode)
}
