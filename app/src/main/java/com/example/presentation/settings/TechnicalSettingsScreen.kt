package com.example.presentation.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ConnectionStateLabel
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.StatusPillBadge
import com.example.presentation.onboarding.sahaayFieldColors
import com.example.presentation.profile.UserViewModel
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey
import com.example.utils.IndiaFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicalSettingsScreen(
    viewModel: UserViewModel,
    onBack: () -> Unit,
    onOpenHardwareSetup: () -> Unit,
    onOpenMapSettings: () -> Unit,
    onOpenEmergencyInfo: () -> Unit,
    onProfileResetToOnboarding: () -> Unit
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showBackendAuthDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val isDeviceConnected = state.gatewayState == ConnectionStateLabel.CONNECTED

    Scaffold(
        containerColor = SoftIvory,
        topBar = {
            TopAppBar(
                title = { Text("Device & Technical Settings", color = MidnightBlack) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("technical_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = MidnightBlack
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SoftIvory)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SoftIvory),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.feedbackMessage != null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(NeonLime)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = OnLimeInk,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::clearFeedback) {
                                Text("OK", color = MidnightBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 1. Connect Device (LoRa Hardware, Bluetooth LE, USB, Wi-Fi/MQTT)
                item {
                    SahaayCard(
                        onClick = onOpenHardwareSetup,
                        modifier = Modifier.testTag("user_hardware_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Router, contentDescription = null, tint = MidnightBlack)
                                Column {
                                    Text(
                                        text = "Connect Device (LoRa / Radio)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MidnightBlack
                                    )
                                    Text(
                                        text = "${state.gatewayConfig.preferredTransport.displayName} • " +
                                            if (isDeviceConnected) "Connected" else "Device Not Connected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                            }
                            StatusPillBadge(
                                text = "OPEN",
                                backgroundColor = NeonLime,
                                contentColor = OnLimeInk
                            )
                        }
                    }
                }

                // 2. Offline Map Downloads & Engine Settings
                item {
                    SahaayCard(
                        onClick = onOpenMapSettings,
                        modifier = Modifier.testTag("technical_map_settings_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Map, contentDescription = null, tint = MidnightBlack)
                                Column {
                                    Text(
                                        text = "Offline Map Settings & Tile Downloads",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MidnightBlack
                                    )
                                    Text(
                                        text = "Download Himalayan map regions, adjust zoom, or toggle MapLibre Native",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                            }
                            StatusPillBadge(
                                text = "MAPS",
                                backgroundColor = SoftIvory,
                                contentColor = MidnightBlack,
                                borderColor = WarmGrey
                            )
                        }
                    }
                }

                // 3. Update Saved Data (Server Synchronization, MQTT/API/Backend)
                item {
                    SahaayCard(modifier = Modifier.testTag("user_backend_sync_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MidnightBlack)
                                Column {
                                    Text(
                                        text = "Update Saved Data (Server Sync)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MidnightBlack
                                    )
                                    Text(
                                        text = if (state.backendSession.isAuthenticated) {
                                            "Connected: ${state.backendSession.authenticatedMobile} • ${state.backendSession.serverBaseUrl}"
                                        } else {
                                            "Offline mode (${state.pendingSyncCount} item(s) waiting to sync)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                            }
                            StatusPillBadge(
                                text = if (state.backendSession.isAuthenticated) "CONNECTED" else "OFFLINE",
                                backgroundColor = if (state.backendSession.isAuthenticated) NeonLime else SoftIvory,
                                contentColor = if (state.backendSession.isAuthenticated) OnLimeInk else MidnightBlack,
                                borderColor = WarmGrey
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        val lastSyncText = state.backendSession.lastSyncEpochMs?.let {
                            "Last updated: ${IndiaFormatters.formatDateTimeIst(it)}"
                        } ?: "Not synced yet — Demo alerts never upload"
                        Text(
                            text = "$lastSyncText • Pending queue: ${state.pendingSyncCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )

                        if (state.backendSession.isAuthenticated) {
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Auto-Update When Internet Returns",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MidnightBlack
                                )
                                Switch(
                                    checked = state.backendSession.autoSyncEnabled,
                                    onCheckedChange = viewModel::setAutoSyncEnabled,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MidnightBlack,
                                        checkedTrackColor = NeonLime,
                                        uncheckedThumbColor = MidnightBlack,
                                        uncheckedTrackColor = WarmGrey
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (state.backendSession.isAuthenticated) {
                                Button(
                                    onClick = viewModel::syncNow,
                                    enabled = !state.isSyncingOrAuthenticating,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("user_sync_now_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonLime,
                                        contentColor = MidnightBlack
                                    )
                                ) {
                                    Text(
                                        if (state.isSyncingOrAuthenticating) "Updating..." else "Update Saved Data",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = viewModel::logoutFromBackend,
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("user_backend_logout_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, MidnightBlack),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                                ) {
                                    Text("Disconnect")
                                }
                            } else {
                                Button(
                                    onClick = { showBackendAuthDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .testTag("user_backend_connect_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MidnightBlack,
                                        contentColor = NeonLime
                                    )
                                ) {
                                    Text("Connect / Login to Sync Server (Optional)", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (state.backendSession.isAuthenticated) {
                    item {
                        Button(
                            onClick = viewModel::sendTestPush,
                            enabled = !state.isSyncingOrAuthenticating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MidnightBlack,
                                contentColor = NeonLime
                            )
                        ) {
                            Text(
                                if (state.isSyncingOrAuthenticating) "Sending..." else "Send Test Notification",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 4. SMS Delivery Logs (if any)
                if (state.smsLogs.isNotEmpty()) {
                    item {
                        SahaayCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Sms, contentDescription = null, tint = MidnightBlack)
                                Text(
                                    text = "Recent SMS Logs",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MidnightBlack
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            state.smsLogs.take(5).forEach { log ->
                                Text(
                                    text = "${log.recipientPhone} • ${log.state.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                        }
                    }
                }

                // 5. Helplines, Local Storage & Data Reset
                item {
                    SahaayCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MidnightBlack)
                            Text(
                                text = "Offline Storage & Diagnostics",
                                style = MaterialTheme.typography.titleSmall,
                                color = MidnightBlack
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "• Alerts stored offline in SQLite Room: ${state.totalAlertsStored}\n" +
                                "• Personal info and contacts stay on your phone unless you connect a server or send SMS.\n" +
                                "• Ready for Android 7.0 (API 24) through Android 16 (API 36).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenEmergencyInfo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("user_emergency_info_button"),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, WarmGrey),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Emergency Helplines & App Guide")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showResetConfirmDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("user_reset_profile_button"),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmergencyRed)
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Reset Local Profile")
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showBackendAuthDialog) {
        BackendAuthDialog(
            initialUrl = state.backendSession.serverBaseUrl,
            initialName = state.profile.fullName,
            initialMobile = state.profile.mobileNumber,
            onDismiss = { showBackendAuthDialog = false },
            onRegister = { name, mobile, password, url ->
                viewModel.registerWithBackend(name, mobile, password, url)
                showBackendAuthDialog = false
            },
            onLogin = { mobile, password, url ->
                viewModel.loginWithBackend(mobile, password, url)
                showBackendAuthDialog = false
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = PureIvory,
            title = { Text("Reset Local Profile?", color = MidnightBlack) },
            text = {
                Text(
                    "Clears your locally saved name, mobile number, and photo and returns to the welcome screen. Saved alerts remain on your phone.",
                    color = MutedSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        viewModel.resetLocalProfile(onProfileResetToOnboarding)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmergencyRed,
                        contentColor = PureIvory
                    )
                ) {
                    Text("Reset Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel", color = MidnightBlack)
                }
            }
        )
    }
}

@Composable
private fun BackendAuthDialog(
    initialUrl: String,
    initialName: String,
    initialMobile: String,
    onDismiss: () -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onLogin: (String, String, String) -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(initialUrl) }
    var name by remember { mutableStateOf(initialName) }
    var mobile by remember { mutableStateOf(initialMobile) }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureIvory,
        title = {
            Text(
                if (isRegister) "Register on SAHAAY Server" else "Login to SAHAAY Server",
                color = MidnightBlack
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Optional: Connect to your local or cloud SAHAAY server to sync saved alerts across devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { isRegister = false },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!isRegister) NeonLime else PureIvory,
                            contentColor = MidnightBlack
                        ),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Login") }
                    OutlinedButton(
                        onClick = { isRegister = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isRegister) NeonLime else PureIvory,
                            contentColor = MidnightBlack
                        ),
                        shape = RoundedCornerShape(999.dp)
                    ) { Text("Register") }
                }
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server Base URL") },
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
                if (isRegister) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        colors = sahaayFieldColors()
                    )
                }
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Mobile (+91)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (6+ chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isRegister) {
                        onRegister(name, mobile, password, serverUrl)
                    } else {
                        onLogin(mobile, password, serverUrl)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = MidnightBlack)
            ) {
                Text(if (isRegister) "Register" else "Login", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MidnightBlack)
            }
        }
    )
}
