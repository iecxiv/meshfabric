package iecxiv.meshfabric.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iecxiv.meshfabric.R
import iecxiv.meshfabric.update.ReleaseInfo
import iecxiv.meshfabric.update.UpdateChecker
import iecxiv.meshfabric.update.UpdateInstaller
import iecxiv.meshfabric.update.UpdatePrefs
import iecxiv.meshfabric.update.UpdateScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Opt-in update settings: switch (off by default, with consent dialog) + manual "Check now". */
@Composable
internal fun UpdateSettingsCard() {
    val app = LocalContext.current.applicationContext
    val prefs = remember(app) { UpdatePrefs(app) }
    val scope = rememberCoroutineScope()
    val currentCode = remember(app) { UpdateScheduler.currentVersionCode(app) }
    val fromFDroid = remember(app) { UpdateInstaller.installedFromFDroid(app) }

    var auto by remember { mutableStateOf(prefs.autoCheck) }
    var showConsent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val checkNow: () -> Unit = {
        scope.launch {
            busy = true
            message = null
            val result = runCatching { withContext(Dispatchers.IO) { UpdateChecker.fetchLatest() } }
            busy = false
            result.onSuccess { latest ->
                prefs.lastCheck = System.currentTimeMillis()
                if (latest != null && UpdateChecker.isNewer(latest, currentCode)) {
                    release = latest
                } else {
                    release = null
                    message = app.getString(R.string.upd_up_to_date)
                }
            }.onFailure { message = app.getString(R.string.upd_check_failed) }
        }
    }

    val install: (ReleaseInfo) -> Unit = { target ->
        scope.launch {
            if (!UpdateInstaller.canInstall(app)) {
                message = app.getString(R.string.upd_need_permission)
                app.startActivity(UpdateInstaller.permissionIntent(app))
                return@launch
            }
            busy = true
            progress = 0f
            message = null
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val file = UpdateChecker.download(app, target) { progress = it }
                    UpdateInstaller.install(app, file)
                }
            }
            busy = false
            progress = null
            result.onFailure { message = app.getString(R.string.upd_install_failed, it.message ?: "") }
        }
    }

    if (showConsent) iecxiv.meshfabric.ui.components.AppAlertDialog(
        onDismissRequest = { showConsent = false },
        title = { Text(stringResource(R.string.upd_consent_title), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Text(
                stringResource(R.string.upd_consent_msg) +
                    if (fromFDroid) "\n\n" + stringResource(R.string.upd_consent_fdroid) else ""
            )
        },
        confirmButton = {
            TextButton(onClick = {
                showConsent = false
                auto = true
                prefs.autoCheck = true
            }) { Text(stringResource(R.string.upd_enable), fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = { showConsent = false }) {
                Text(stringResource(R.string.cancel), fontWeight = FontWeight.Bold)
            }
        }
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = iecxiv.meshfabric.ui.theme.appCardColors(
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.upd_title), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        stringResource(R.string.upd_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = auto,
                    onCheckedChange = { on ->
                        if (on) showConsent = true else {
                            auto = false
                            prefs.autoCheck = false
                        }
                    }
                )
            }
            OutlinedButton(onClick = checkNow, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (busy) R.string.upd_checking else R.string.upd_check_now), fontSize = 13.sp)
            }
            release?.let { r ->
                Text(stringResource(R.string.upd_available, r.tag), fontWeight = FontWeight.Bold)
                if (r.notes.isNotBlank()) {
                    Text(
                        r.notes.take(400),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = { install(r) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.upd_install), fontSize = 13.sp)
                }
            }
            progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
