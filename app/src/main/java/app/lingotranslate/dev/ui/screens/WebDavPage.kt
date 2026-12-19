package app.lingotranslate.dev.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.lingotranslate.core.model.AppSettings
import app.lingotranslate.dev.R
import app.lingotranslate.dev.ui.components.IconBadge
import app.lingotranslate.dev.ui.components.SettingRow
import app.lingotranslate.dev.ui.components.SettingSwitchRow
import app.lingotranslate.dev.ui.components.StatusBanner
import app.lingotranslate.dev.ui.theme.ExpressiveShapes
import app.lingotranslate.dev.ui.viewmodel.SettingsViewModel
import app.lingotranslate.dev.ui.viewmodel.WebDavUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WebDavSettingsPage(
    settings: AppSettings,
    syncState: WebDavUiState,
    viewModel: SettingsViewModel
) {
    var url by rememberSaveable(settings.webDavUrl) { mutableStateOf(settings.webDavUrl) }
    var username by rememberSaveable(settings.webDavUsername) { mutableStateOf(settings.webDavUsername) }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val hasStoredPassword = settings.hasWebDavPassword
    val busy = syncState.isTesting || syncState.isSyncing
    val lastSyncText = if (settings.webDavLastSyncAt > 0L) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(settings.webDavLastSyncAt))
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.card(mirror = true, radius = 26.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        icon = Icons.Filled.CloudQueue,
                        size = 42.dp,
                        iconSize = 21.dp,
                        shape = ExpressiveShapes.byHash("webdav".hashCode()),
                        containerColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_row_webdav),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(text = stringResource(R.string.webdav_intro), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(R.string.webdav_local_first),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                )
            }
        }

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_url)) },
            placeholder = { Text(stringResource(R.string.webdav_url_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp)
        )
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_username)) },
            placeholder = { Text(stringResource(R.string.webdav_username_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp)
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.webdav_password)) },
            placeholder = {
                Text(
                    stringResource(
                        if (hasStoredPassword) R.string.webdav_password_keep else R.string.webdav_password_hint
                    )
                )
            },
            singleLine = true,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(R.string.settings_api_masked)
                    )
                }
            },
            shape = RoundedCornerShape(18.dp)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveShapes.card(mirror = false, radius = 24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column {
                SettingSwitchRow(
                    title = stringResource(R.string.webdav_auto_sync),
                    subtitle = stringResource(R.string.webdav_auto_sync_desc),
                    checked = settings.webDavAutoSync,
                    onCheckedChange = viewModel::setWebDavAutoSync,
                    leadingIcon = Icons.Filled.Sync
                )
                if (lastSyncText != null || settings.webDavLastStatus.isNotBlank() || syncState.lastMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        shape = ExpressiveShapes.card(mirror = true, radius = 18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.webdav_status),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (lastSyncText != null) {
                                    stringResource(R.string.webdav_last_sync, lastSyncText)
                                } else {
                                    stringResource(R.string.webdav_never_synced)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (settings.webDavLastStatus.isNotBlank()) {
                                Text(
                                    text = settings.webDavLastStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val inlineMessage = syncState.lastMessage
                            if (inlineMessage != null) {
                                Text(
                                    text = inlineMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (syncState.lastMessageIsError) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { viewModel.syncWebDav(url, username, password) },
                enabled = !busy,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = CircleShape
            ) {
                if (syncState.isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(17.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(stringResource(R.string.webdav_syncing))
                } else {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(stringResource(R.string.webdav_sync), fontWeight = FontWeight.Bold)
                }
            }
            FilledTonalButton(
                onClick = { viewModel.testWebDav(url, username, password) },
                enabled = !busy,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = CircleShape
            ) {
                if (syncState.isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(17.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(stringResource(R.string.webdav_testing))
                } else {
                    Text(stringResource(R.string.webdav_test), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { viewModel.saveWebDavConfig(url, username, password, settings.webDavAutoSync) },
                enabled = !busy,
                modifier = Modifier.weight(1f),
                shape = CircleShape
            ) {
                Text(stringResource(R.string.webdav_save))
            }
            TextButton(
                onClick = { viewModel.clearWebDavConfig() },
                enabled = !busy && (settings.webDavUrl.isNotBlank() || settings.hasWebDavPassword),
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.webdav_clear))
            }
        }

        StatusBanner(
            message = stringResource(R.string.webdav_tip_https) + " " + stringResource(R.string.webdav_security),
            icon = Icons.Filled.CloudQueue,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            iconTint = MaterialTheme.colorScheme.primary
        )
    }
}

private val CircleShape = RoundedCornerShape(50)
