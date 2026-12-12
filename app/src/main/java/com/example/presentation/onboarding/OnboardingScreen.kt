package com.example.presentation.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.SahaayLogoMark
import com.example.presentation.components.StatusPillBadge
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onCompleted: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updatePhotoUri(uri.toString())
        }
    }

    Scaffold(
        containerColor = SoftIvory
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Brand Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SahaayLogoMark()
                        Column {
                            Text(
                                text = "SAHAAY",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MidnightBlack,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                        }
                    }
                    StatusPillBadge(
                        text = "Works Offline",
                        backgroundColor = NeonLime,
                        contentColor = OnLimeInk,
                        showDot = true
                    )
                }

                // Authentic Himalayan Landscape Hero Card
                SahaayCard {
                    Image(
                        painter = painterResource(id = R.drawable.img_himalayan_welcome),
                        contentDescription = "Himalayan mountain village emergency communication sector",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Welcome to SAHAAY",
                        style = MaterialTheme.typography.titleMedium,
                        color = MidnightBlack
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Get or send emergency help for mountain travel and disasters, even when there is no internet or mobile network.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = MidnightBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "No login needed. Works offline and in Airplane Mode.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MidnightBlack
                        )
                    }
                }

                // Optional Local Profile Setup
                SahaayCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Your Details (Optional)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MidnightBlack
                            )
                            Text(
                                text = stringResource(R.string.profile_local_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Generic Avatar Icon until user selects a photo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(SoftIvory)
                                .border(1.dp, WarmGrey, CircleShape)
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("onboarding_avatar_picker"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.photoUri != null) {
                                AsyncImage(
                                    model = state.photoUri,
                                    contentDescription = "Selected local profile photo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "Generic profile avatar",
                                    tint = MidnightBlack,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, WarmGrey),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MidnightBlack)
                        ) {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.photoUri == null) "Add Photo (Optional)" else "Change Photo")
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = state.fullName,
                        onValueChange = viewModel::updateFullName,
                        label = { Text("Your Name (Optional)") },
                        placeholder = { Text("Leave blank or enter your name") },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input"),
                        colors = sahaayFieldColors()
                    )

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.mobileInput,
                        onValueChange = viewModel::updateMobileInput,
                        label = { Text("Mobile Number (+91, Optional)") },
                        placeholder = { Text("+91 98XXXXXXXX") },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_mobile_input"),
                        colors = sahaayFieldColors()
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Emergency Contact (Optional)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MidnightBlack
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.emergencyContactName,
                        onValueChange = viewModel::updateEmergencyContactName,
                        label = { Text("Contact Name") },
                        placeholder = { Text("Family member or local responder") },
                        leadingIcon = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_ec_name_input"),
                        colors = sahaayFieldColors()
                    )

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.emergencyContactPhoneInput,
                        onValueChange = viewModel::updateEmergencyContactPhone,
                        label = { Text("Contact Mobile (+91)") },
                        placeholder = { Text("+91 98XXXXXXXX") },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_ec_phone_input"),
                        colors = sahaayFieldColors()
                    )

                    if (state.validationError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = EmergencyRed
                        )
                    }
                }

                // Continue & Skip Actions
                Button(
                    onClick = { viewModel.saveAndContinue(onCompleted) },
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("onboarding_continue_button"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonLime,
                        contentColor = MidnightBlack
                    )
                ) {
                    Text(
                        text = "Save & Continue Offline",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.skipSetup(onCompleted) },
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_skip_button"),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MidnightBlack),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PureIvory,
                        contentColor = MidnightBlack
                    )
                ) {
                    Text(
                        text = "Skip Profile Setup & Enter SAHAAY",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun sahaayFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SoftIvory,
    unfocusedContainerColor = SoftIvory,
    focusedBorderColor = MidnightBlack,
    unfocusedBorderColor = WarmGrey,
    focusedTextColor = MidnightBlack,
    unfocusedTextColor = MidnightBlack,
    focusedLabelColor = MidnightBlack,
    unfocusedLabelColor = MutedSlate
)
