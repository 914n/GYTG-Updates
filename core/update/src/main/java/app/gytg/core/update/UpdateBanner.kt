package app.gytg.core.update

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * Hinweis „Update auf X verfügbar“ – oben in der App einsetzen, z. B. als erstes Element im Start-Bildschirm.
 * Zeigt nichts an, solange es kein Update gibt. [app] = "vault", "mind", "move" oder "home".
 */
@Composable
fun UpdateBanner(app: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var info by remember { mutableStateOf<UpdateInfo?>(null) }

    LaunchedEffect(app) {
        info = GytgUpdate.check(context, app)?.takeUnless { GytgUpdate.isSnoozed(context, it.version) }
    }

    val update = info ?: return
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.gytg_update_available, update.version),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
                GytgUpdate.snooze(context, update.version)
                info = null
            }) { Text(stringResource(R.string.gytg_update_later)) }
            Button(onClick = { GytgUpdate.open(context, update) }) {
                Text(stringResource(R.string.gytg_update_install))
            }
        }
    }
}
