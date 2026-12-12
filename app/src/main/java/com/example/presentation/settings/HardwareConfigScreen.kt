package com.example.presentation.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.TransportKind
import com.example.presentation.components.SahaayCard
import com.example.presentation.components.StatusPillBadge
import com.example.presentation.components.connectionStateColors
import com.example.presentation.onboarding.sahaayFieldColors
import com.example.presentation.profile.UserViewModel
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OnLimeInk
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmGrey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HardwareConfigScreen(
    viewModel: UserViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedTransport by remember(state.gatewayConfig.preferredTransport) {
        mutableStateOf(state.gatewayConfig.preferredTransport)
    }
    var bleMac by remember(state.gatewayConfig.bleDeviceMac) {
        mutableStateOf(state.gatewayConfig.bleDeviceMac)
    }
    var lanHost by remember(state.gatewayConfig.lanHost) {
        mutableStateOf(state.gatewayConfig.lanHost)
    }
    var mqttUrl by remember(state.gatewayConfig.mqttBrokerUrl) {
        mutableStateOf(state.gatewayConfig.mqttBrokerUrl)
    }
    var restUrl by remember(state.gatewayConfig.restEndpointUrl) {
        mutableStateOf(state.gatewayConfig.restEndpointUrl)
    }

    var packetJsonInput by remember {
        mutableStateOf(
            """{"alert_id":"HW-TEST-101","device_id":"SAHAAY-DEVICE-001","gateway_id":"GATEWAY-001","alert_type":"LANDSLIDE","message":"Sensor displacement threshold crossed on NH-7","latitude":30.4021,"longitude":79.3210,"source":"hardware","status":"RECEIVED"}"""
        )
    }

    val blePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.probeTransport(TransportKind.BLUETOOTH_LE)
    }

    Scaffold(
        containerColor = SoftIvory,
        topBar = {
            TopAppBar(
                title = { Text("Connect Device", color = MidnightBlack) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("hardware_back_button")) {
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
                            painter = painterResource(id = R.drawable.img_lora_gateway),
                            contentDescription = "Outdoor weatherproof LoRa gateway mast in Himalayas",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "LoRa & ESP-NOW Hardware Pipeline",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${com.example.hardware.protocol.SahaayHardwareStack.PIPELINE_CHAIN}\nOptional gateway SMS/LTE uplink: SIM7600 module. Physical hardware is required for live over-the-air telemetry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.gatewayMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MidnightBlack
                        )
                        if (state.hardwareStages.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            state.hardwareStages.forEach { stage ->
                                val (stageBg, stageFg) = connectionStateColors(stage.connectionState)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stage.role.displayTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MidnightBlack
                                        )
                                        Text(
                                            text = stage.role.protocolBadge,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSlate
                                        )
                                    }
                                    StatusPillBadge(
                                        text = stage.connectionState.displayLabel,
                                        backgroundColor = stageBg,
                                        contentColor = stageFg,
                                        borderColor = WarmGrey
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.feedbackMessage != null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(NeonLime)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = state.feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = OnLimeInk
                            )
                        }
                    }
                }

                items(state.adapterDescriptors, key = { it.transportKind.name }) { adapter ->
                    val isSelected = selectedTransport == adapter.transportKind
                    val (badgeBg, badgeFg) = connectionStateColors(adapter.connectionState)
                    SahaayCard(
                        borderColor = if (isSelected) MidnightBlack else WarmGrey,
                        onClick = { selectedTransport = adapter.transportKind }
                    ) {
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
                                Icon(
                                    imageVector = when (adapter.transportKind) {
                                        TransportKind.BLUETOOTH_LE -> Icons.Outlined.Bluetooth
                                        TransportKind.USB_SERIAL -> Icons.Outlined.Usb
                                        TransportKind.LOCAL_LAN -> Icons.Outlined.Lan
                                        else -> Icons.Outlined.Sensors
                                    },
                                    contentDescription = null,
                                    tint = MidnightBlack
                                )
                                Text(
                                    text = adapter.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MidnightBlack
                                )
                            }
                            StatusPillBadge(
                                text = adapter.connectionState.displayLabel,
                                backgroundColor = badgeBg,
                                contentColor = badgeFg,
                                borderColor = WarmGrey
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = adapter.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = adapter.readiness.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MidnightBlack
                            )
                            Text(
                                text = adapter.endpointSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }
                }

                // Configuration & Probe Card for selected adapter
                item {
                    SahaayCard {
                        Text(
                            text = "Configure ${selectedTransport.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                        Spacer(Modifier.height(10.dp))

                        when (selectedTransport) {
                            TransportKind.BLUETOOTH_LE -> {
                                OutlinedTextField(
                                    value = bleMac,
                                    onValueChange = { bleMac = it },
                                    label = { Text("Paired BLE Gateway MAC") },
                                    placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = sahaayFieldColors()
                                )
                                Spacer(Modifier.height(8.dp))
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    OutlinedButton(
                                        onClick = {
                                            blePermissionsLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.BLUETOOTH_SCAN,
                                                    Manifest.permission.BLUETOOTH_CONNECT
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text("Grant Nearby Devices (BLE) Permission", color = MidnightBlack)
                                    }
                                }
                            }
                            TransportKind.USB_SERIAL -> {
                                Text(
                                    text = "USB-OTG Serial Baud: 115200 bps (8N1). Connect a Heltec/RAK SX1262 transceiver via USB-OTG.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                            TransportKind.LOCAL_LAN -> {
                                OutlinedTextField(
                                    value = lanHost,
                                    onValueChange = { lanHost = it },
                                    label = { Text("Local Field Gateway IP") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = sahaayFieldColors()
                                )
                            }
                            TransportKind.MQTT -> {
                                OutlinedTextField(
                                    value = mqttUrl,
                                    onValueChange = { mqttUrl = it },
                                    label = { Text("MQTT Broker URI") },
                                    placeholder = { Text("tcp://192.168.4.1:1883") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = sahaayFieldColors()
                                )
                            }
                            TransportKind.HTTP_REST -> {
                                OutlinedTextField(
                                    value = restUrl,
                                    onValueChange = { restUrl = it },
                                    label = { Text("Gateway REST Base URL") },
                                    placeholder = { Text("http://192.168.4.1:8080") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = sahaayFieldColors()
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.probeTransport(selectedTransport) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("hardware_probe_button"),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, MidnightBlack)
                            ) {
                                Text("Probe Interface", color = MidnightBlack)
                            }
                            Button(
                                onClick = {
                                    viewModel.connectGateway(
                                        state.gatewayConfig.copy(
                                            preferredTransport = selectedTransport,
                                            bleDeviceMac = bleMac,
                                            lanHost = lanHost,
                                            mqttBrokerUrl = mqttUrl,
                                            restEndpointUrl = restUrl
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("hardware_connect_button"),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonLime,
                                    contentColor = MidnightBlack
                                )
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save & Connect", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Gateway JSON Payload Validator Sandbox
                item {
                    SahaayCard(modifier = Modifier.testTag("hardware_payload_validator_card")) {
                        Text(
                            text = "Gateway Packet Validator Sandbox",
                            style = MaterialTheme.typography.titleMedium,
                            color = MidnightBlack
                        )
                        Text(
                            text = "Tests the SAHAAY Alert Validation pipeline (duplicate rejection, missing GPS, schema check, Room SQLite save & notification).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = packetJsonInput,
                            onValueChange = { packetJsonInput = it },
                            label = { Text("Common LoRa Gateway JSON Payload") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            colors = sahaayFieldColors()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.ingestTestHardwarePayload(packetJsonInput) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("hardware_validate_ingest_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MidnightBlack,
                                contentColor = NeonLime
                            )
                        ) {
                            Text("Validate & Ingest Gateway Packet", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
