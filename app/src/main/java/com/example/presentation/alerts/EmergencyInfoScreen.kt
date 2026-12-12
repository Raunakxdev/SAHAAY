package com.example.presentation.alerts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.StatusPillBadge
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyInfoScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = SoftIvory,
        topBar = {
            TopAppBar(
                title = { Text("Emergency Info & Protocols", color = MidnightBlack) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("emergency_info_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = MidnightBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SoftIvory)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SahaayCard {
                        Image(
                            painter = painterResource(id = R.drawable.img_rescue_operation),
                            contentDescription = "Indian mountain disaster rescue team coordinating along Himalayan trail",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "SAHAAY — ${stringResource(R.string.tagline)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Offline-first disaster alert terminal built for Uttarakhand, Himachal Pradesh, Jammu & Kashmir, Ladakh, Sikkim, and Arunachal Pradesh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }

                // India National & Mountain Helplines
                item {
                    SahaayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "India Emergency Helplines",
                                style = MaterialTheme.typography.titleMedium,
                                color = MidnightBlack
                            )
                            StatusPillBadge("CELLULAR REQUIRED", EmergencyRed, PureIvory)
                        }
                        Spacer(Modifier.height(10.dp))
                        HelplineRow("112", "National Emergency Response (ERSS)")
                        HelplineRow("1078", "NDMA Disaster Management Helpline")
                        HelplineRow("1070", "State Disaster Control Room (SDRF)")
                        HelplineRow("108", "Emergency Medical Ambulance")
                        HelplineRow("1073", "Highway Accident / Mountain Road Aid")
                    }
                }

                // Landslide Safety Protocol with Real Road Photograph
                item {
                    SahaayCard {
                        Image(
                            painter = painterResource(id = R.drawable.img_landslide_road),
                            contentDescription = "Landslide-prone Himalayan mountain highway",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Landslide & Rockfall Offline Protocol",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "1. Move perpendicular away from the slide path toward stable ridge ground.\n" +
                                "2. Watch for sudden changes in stream turbidity, cracking tarmac, or tilting utility poles.\n" +
                                "3. Keep SAHAAY open in Offline Mode to log incoming LoRa sensor warnings even without mobile signal.\n" +
                                "4. Do not re-enter unstable mountain road corridors until SDRF/BRO clearance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }

                item {
                    SahaayCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Offline Operating Guarantees",
                                style = MaterialTheme.typography.titleMedium,
                                color = MidnightBlack
                            )
                            StatusPillBadge("OFFLINE READY", NeonLime, OnLimeInk)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "• All alerts, contacts, and bundled Himalayan maps operate in Airplane Mode.\n" +
                                "• Time Zone: Asia/Kolkata (IST) • Date: DD/MM/YYYY • Distance: km • Temp: °C.\n" +
                                "• SMS and remote gateway sync remain strictly optional and display explicit status when networks are absent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun HelplineRow(number: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SoftIvory)
            .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MidnightBlack,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = number,
            style = MaterialTheme.typography.titleSmall,
            color = EmergencyRed,
            fontWeight = FontWeight.Bold
        )
    }
}
