package kg.cameras.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kg.cameras.BuildConfig
import kg.cameras.R
import kg.cameras.data.UpdateChecker

fun Context.openUrl(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

@Composable
fun AboutDialog(
    update: UpdateState,
    onCheckUpdates: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(stringResource(R.string.about_description))
                Text(
                    stringResource(R.string.author, BuildConfig.AUTHOR),
                    fontWeight = FontWeight.SemiBold,
                )

                OutlinedButton(
                    onClick = { context.openUrl(UpdateChecker.repoUrl) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Code, null)
                    Text(stringResource(R.string.open_github), Modifier.padding(start = 8.dp))
                }

                when (update) {
                    is UpdateState.Available -> {
                        Text(
                            stringResource(R.string.update_available, update.info.versionName),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Button(
                            onClick = { context.openUrl(update.info.apkUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.SystemUpdate, null)
                            Text(stringResource(R.string.download), Modifier.padding(start = 8.dp))
                        }
                    }
                    UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.checking_updates), Modifier.padding(start = 12.dp))
                    }
                    else -> {
                        if (update == UpdateState.UpToDate) {
                            Text(stringResource(R.string.up_to_date), color = MaterialTheme.colorScheme.primary)
                        }
                        if (update == UpdateState.Error) {
                            Text(stringResource(R.string.update_error), color = MaterialTheme.colorScheme.error)
                        }
                        Button(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.SystemUpdate, null)
                            Text(stringResource(R.string.check_updates), Modifier.padding(start = 8.dp))
                        }
                    }
                }

                SourcesCredit()
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

/** Плашка в списке камер, если найдена новая версия. */
@Composable
fun UpdateBanner(info: UpdateChecker.UpdateInfo, onLater: () -> Unit) {
    val context = LocalContext.current
    Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Text(
                stringResource(R.string.update_available, info.versionName),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onLater) { Text(stringResource(R.string.later)) }
            TextButton(onClick = { context.openUrl(info.apkUrl) }) { Text(stringResource(R.string.download)) }
        }
    }
}
