package app.gytg.core.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Zeile „Updates“ für die Einstellungen: zeigt die installierte Version und einen Knopf.
 * Ein Druck sucht sofort nach einem Update; gibt es eins, startet direkt der Download der APK.
 * [app] = "vault", "mind", "move" oder "home".
 */
@Composable
fun UpdateSettingsItem(app: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = remember { GytgUpdate.currentVersion(context) ?: "?" }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<GytgUpdate.CheckResult?>(null) }

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.gytg_update_title), style = MaterialTheme.typography.titleMedium)
            val status = when (val r = result) {
                null -> stringResource(R.string.gytg_update_version, version)
                is GytgUpdate.CheckResult.Available -> stringResource(R.string.gytg_update_downloading, r.info.version)
                GytgUpdate.CheckResult.UpToDate -> stringResource(R.string.gytg_update_up_to_date, version)
                GytgUpdate.CheckResult.DebugBuild -> stringResource(R.string.gytg_update_debug)
                GytgUpdate.CheckResult.Failed -> stringResource(R.string.gytg_update_failed)
            }
            Text(
                text = if (busy) stringResource(R.string.gytg_update_searching) else status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Button(
            enabled = !busy,
            onClick = {
                busy = true
                scope.launch {
                    val r = GytgUpdate.checkNow(context, app)
                    result = r
                    busy = false
                    if (r is GytgUpdate.CheckResult.Available) GytgUpdate.open(context, r.info)
                }
            },
        ) { Text(stringResource(R.string.gytg_update_button)) }
    }
}
