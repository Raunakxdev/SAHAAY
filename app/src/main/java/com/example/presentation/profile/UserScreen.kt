package com.example.presentation.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.presentation.components.SahaayCard
import com.example.presentation.onboarding.sahaayFieldColors
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.OnWarningAmberContainer
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey
import com.example.ui.theme.WarningAmberContainer

@Composable
fun UserScreen(
    viewModel: UserViewModel,
    onOpenTechnicalSettings: () -> Unit,
    onProfileResetToOnboarding: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.clearFeedback()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftIvory),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .testTag("user_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MidnightBlack
                )
            }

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

            // 1. Name & Mobile Number (No fake user information)
            item {
                SahaayCard(modifier = Modifier.testTag("user_profile_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(SoftIvory)
                                    .border(1.dp, WarmGrey, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.profile.photoUri != null) {
                                    AsyncImage(
                                        model = state.profile.photoUri,
                                        contentDescription = "Your profile photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = "Profile icon",
                                        tint = MidnightBlack,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = state.profile.fullName.ifBlank { "Name Not Set" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MidnightBlack
                                )
                                Text(
                                    text = state.profile.mobileNumber.ifBlank { "Mobile Number: Not Set" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                        }

                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("user_edit_profile_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit name and mobile", tint = MidnightBlack)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.profile_local_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }

            // 2. Emergency Contacts (for SMS when mobile network is available)
            item {
                SahaayCard(modifier = Modifier.testTag("user_emergency_contacts_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, tint = MidnightBlack)
                            Text(
                                text = "Emergency Contacts",
                                style = MaterialTheme.typography.titleMedium,
                                color = MidnightBlack
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddContactDialog = true },
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("add_emergency_contact_button"),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, MidnightBlack),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (state.telemetry.isAirplaneMode || !state.telemetry.cellularSimReady) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(WarningAmberContainer)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = if (state.telemetry.isAirplaneMode) {
                                    stringResource(R.string.sms_airplane_warning)
                                } else {
                                    stringResource(R.string.sms_no_sim_warning)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = OnWarningAmberContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (state.contacts.isEmpty()) {
                        Text(
                            text = "No contacts added yet. Add trusted numbers to text during an emergency when mobile signal is available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    } else {
                        state.contacts.forEach { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SoftIvory)
                                    .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MidnightBlack
                                    )
                                    Text(
                                        text = "${contact.phoneNumber} • ${contact.relation}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.deleteEmergencyContact(contact.id) },
                                    modifier = Modifier.testTag("delete_contact_${contact.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove contact",
                                        tint = EmergencyRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Notification Settings
            item {
                SahaayCard(modifier = Modifier.testTag("user_notifications_card")) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MidnightBlack)
                        Text(
                            text = "Notification Settings",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Choose which emergency alerts notify you on this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.heightIn(min = 44.dp),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, WarmGrey)
                        ) {
                            Text("Allow Phone Notifications", color = MidnightBlack)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    val prefs = state.notificationPrefs
                    PrefToggleRow("SOS Alerts", prefs.sosAlertsEnabled) {
                        viewModel.updateNotificationPrefs(prefs.copy(sosAlertsEnabled = it))
                    }
                    PrefToggleRow("Landslide Warnings", prefs.landslideWarningsEnabled) {
                        viewModel.updateNotificationPrefs(prefs.copy(landslideWarningsEnabled = it))
                    }
                    PrefToggleRow("Medical Help", prefs.medicalAlertsEnabled) {
                        viewModel.updateNotificationPrefs(prefs.copy(medicalAlertsEnabled = it))
                    }
                    PrefToggleRow("Vibration", prefs.vibrationEnabled) {
                        viewModel.updateNotificationPrefs(prefs.copy(vibrationEnabled = it))
                    }
                }
            }

            // 4. Language
            item {
                SahaayCard(modifier = Modifier.testTag("user_language_card")) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = MidnightBlack)
                        Text(
                            text = "Language",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "English" to "language_chip_english",
                            "हिन्दी (Hindi)" to "language_chip_hindi"
                        ).forEach { (lang, tag) ->
                            val selected = state.profile.appLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setAppLanguage(lang) },
                                label = {
                                    Text(
                                        text = lang,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.testTag(tag),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonLime,
                                    selectedLabelColor = MidnightBlack,
                                    containerColor = SoftIvory,
                                    labelColor = MidnightBlack
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Time & Units: India (IST, km, °C)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }

            // 5. Device & Technical Settings Entry
            item {
                SahaayCard(
                    onClick = onOpenTechnicalSettings,
                    modifier = Modifier.testTag("profile_technical_settings_button")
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
                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = MidnightBlack)
                            Column {
                                Text(
                                    text = "Device & Technical Settings",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MidnightBlack
                                )
                                Text(
                                    text = "Connect device, offline map settings, update saved data & helplines",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Open Device and Technical Settings",
                            tint = MidnightBlack
                        )
                    }
                }
            }

            // 6. Logout
            item {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("user_logout_button"),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PureIvory,
                        contentColor = EmergencyRed
                    )
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Logout", fontWeight = FontWeight.SemiBold)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentName = state.profile.fullName,
            currentMobile = state.profile.mobileNumber,
            currentPhotoUri = state.profile.photoUri,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, mobile, uri ->
                viewModel.saveProfileEdits(name, mobile, uri)
                showEditProfileDialog = false
            }
        )
    }

    if (showAddContactDialog) {
        AddEmergencyContactDialog(
            onDismiss = { showAddContactDialog = false },
            onAdd = { name, phone, relation ->
                viewModel.addEmergencyContact(name, phone, relation, state.contacts.isEmpty())
                showAddContactDialog = false
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = PureIvory,
            title = { Text("Logout?", color = MidnightBlack) },
            text = {
                Text(
                    "Clears your name and mobile number from this phone and disconnects any sync server. Your saved emergency alerts will remain on your phone.",
                    color = MutedSlate
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logoutFromBackend()
                        viewModel.resetLocalProfile(onProfileResetToOnboarding)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmergencyRed,
                        contentColor = PureIvory
                    )
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = MidnightBlack)
                }
            }
        )
    }
}

@Composable
private fun PrefToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MidnightBlack
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightBlack,
                checkedTrackColor = NeonLime,
                uncheckedThumbColor = MidnightBlack,
                uncheckedTrackColor = WarmGrey
            )
        )
    }
}

@Composable
private fun EditProfileDialog(
    currentName: String,
    currentMobile: String,
    currentPhotoUri: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var mobile by remember { mutableStateOf(currentMobile) }
    var photoUri by remember { mutableStateOf(currentPhotoUri) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureIvory,
        title = { Text("Edit Your Profile", color = MidnightBlack) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(if (photoUri == null) "Choose Photo" else "Change Photo")
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Mobile Number (+91)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, mobile, photoUri) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = MidnightBlack)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MidnightBlack)
            }
        }
    )
}

@Composable
private fun AddEmergencyContactDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureIvory,
        title = { Text("Add Emergency Contact", color = MidnightBlack) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Contact Name") },
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number (+91)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
                OutlinedTextField(
                    value = relation,
                    onValueChange = { relation = it },
                    label = { Text("Relation (e.g. Family, Friend)") },
                    singleLine = true,
                    colors = sahaayFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, phone, relation) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = MidnightBlack)
            ) {
                Text("Save Contact", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MidnightBlack)
            }
        }
    )
}
