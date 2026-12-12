package com.example.presentation.map

import android.content.Context
import android.graphics.RectF
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.AlertType
import com.example.domain.model.EmergencyAlert
import com.example.domain.model.OfflineMapRegion
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonLime
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PureIvory
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.WarmGrey
import com.example.ui.theme.WarningAmber
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import kotlin.math.hypot

private const val SOURCE_ALERTS = "sahaay-alerts-source"
private const val SOURCE_USER = "sahaay-user-source"
private const val LAYER_SOS = "sahaay-alerts-sos"
private const val LAYER_LANDSLIDE = "sahaay-alerts-landslide"
private const val LAYER_MEDICAL = "sahaay-alerts-medical"
private const val LAYER_GENERAL = "sahaay-alerts-general"
private const val LAYER_LABELS = "sahaay-alerts-labels"
private const val LAYER_USER = "sahaay-user-layer"

/**
 * Renders the Indian Himalayan offline map.
 * Supports:
 * 1) MapLibre Native SDK loading bundled `asset://map/himalaya_style.json` + GeoJSON disaster pins & tap selection
 * 2) Offline Topographical Vector Canvas (zero-network, deterministic, works everywhere including Robolectric)
 */
@Composable
fun HimalayanOfflineMapSurface(
    alerts: List<EmergencyAlert>,
    regions: List<OfflineMapRegion>,
    selectedAlertId: String?,
    centerLat: Double,
    centerLon: Double,
    userLocation: Pair<Double, Double>?,
    useMapLibreNative: Boolean,
    zoomLevel: Float,
    onSelectAlert: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapLibreAvailable = remember(context) { isMapLibreNativeSupported(context) }

    if (useMapLibreNative && mapLibreAvailable) {
        MapLibreOfflineSurface(
            alerts = alerts,
            userLocation = userLocation,
            centerLat = centerLat,
            centerLon = centerLon,
            zoomLevel = zoomLevel,
            onSelectAlert = onSelectAlert,
            modifier = modifier
        )
    } else {
        OfflineTopoCanvasMap(
            alerts = alerts,
            regions = regions,
            selectedAlertId = selectedAlertId,
            centerLat = centerLat,
            centerLon = centerLon,
            userLocation = userLocation,
            zoomMultiplier = zoomLevel,
            onSelectAlert = onSelectAlert,
            modifier = modifier
        )
    }
}

private fun isMapLibreNativeSupported(context: Context): Boolean {
    return runCatching {
        MapLibre.getInstance(context)
        true
    }.getOrDefault(false)
}

@Composable
private fun MapLibreOfflineSurface(
    alerts: List<EmergencyAlert>,
    userLocation: Pair<Double, Double>?,
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Float,
    onSelectAlert: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnSelectAlert by rememberUpdatedState(onSelectAlert)
    var styleError by remember { mutableStateOf<String?>(null) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleLoaded by remember { mutableStateOf(false) }

    val alertsGeoJson = remember(alerts) { buildAlertsGeoJson(alerts) }
    val userGeoJson = remember(userLocation) { buildUserGeoJson(userLocation) }

    val mapView = remember {
        MapView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            onCreate(null)
            getMapAsync { map ->
                mapRef = map
                map.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(centerLat, centerLon))
                    .zoom((5.5 + zoomLevel).coerceIn(4.0, 14.0))
                    .build()

                map.addOnMapClickListener { latLng ->
                    val screenPt = map.projection.toScreenLocation(latLng)
                    val tapBox = RectF(
                        screenPt.x - 44f,
                        screenPt.y - 44f,
                        screenPt.x + 44f,
                        screenPt.y + 44f
                    )
                    val features = map.queryRenderedFeatures(
                        tapBox,
                        LAYER_SOS,
                        LAYER_LANDSLIDE,
                        LAYER_MEDICAL,
                        LAYER_GENERAL
                    )
                    val tappedId = features.firstOrNull()?.getStringProperty("alertId")
                    if (!tappedId.isNullOrBlank()) {
                        currentOnSelectAlert(tappedId)
                        true
                    } else {
                        false
                    }
                }

                runCatching {
                    map.setStyle(Style.Builder().fromUri("asset://map/himalaya_style.json")) { style ->
                        installOrUpdateAlertLayers(style, alertsGeoJson, userGeoJson)
                        styleLoaded = true
                    }
                }.onFailure { err ->
                    styleError = err.message
                }
            }
        }
    }

    LaunchedEffect(styleLoaded, alertsGeoJson, userGeoJson) {
        if (styleLoaded) {
            mapRef?.getStyle { style ->
                installOrUpdateAlertLayers(style, alertsGeoJson, userGeoJson)
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onDestroy() }
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                view.getMapAsync { map ->
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(centerLat, centerLon))
                        .zoom((5.5 + zoomLevel).coerceIn(4.0, 14.0))
                        .build()
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        if (styleError != null) {
            Text(
                text = "Offline MapLibre Vector Fallback",
                style = MaterialTheme.typography.labelSmall,
                color = MidnightBlack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PureIvory)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

private fun installOrUpdateAlertLayers(
    style: Style,
    alertsGeoJson: String,
    userGeoJson: String
) {
    val existingAlertSource = style.getSourceAs<GeoJsonSource>(SOURCE_ALERTS)
    if (existingAlertSource != null) {
        existingAlertSource.setGeoJson(alertsGeoJson)
    } else {
        style.addSource(GeoJsonSource(SOURCE_ALERTS, alertsGeoJson))
        style.addLayer(
            CircleLayer(LAYER_SOS, SOURCE_ALERTS)
                .withFilter(Expression.eq(Expression.get("alertType"), Expression.literal("SOS")))
                .withProperties(
                    PropertyFactory.circleColor("#E54848"),
                    PropertyFactory.circleRadius(10f),
                    PropertyFactory.circleStrokeWidth(2.5f),
                    PropertyFactory.circleStrokeColor("#FFFEF8")
                )
        )
        style.addLayer(
            CircleLayer(LAYER_LANDSLIDE, SOURCE_ALERTS)
                .withFilter(Expression.eq(Expression.get("alertType"), Expression.literal("LANDSLIDE")))
                .withProperties(
                    PropertyFactory.circleColor("#E9A23B"),
                    PropertyFactory.circleRadius(9f),
                    PropertyFactory.circleStrokeWidth(2.5f),
                    PropertyFactory.circleStrokeColor("#17191A")
                )
        )
        style.addLayer(
            CircleLayer(LAYER_MEDICAL, SOURCE_ALERTS)
                .withFilter(Expression.eq(Expression.get("alertType"), Expression.literal("MEDICAL")))
                .withProperties(
                    PropertyFactory.circleColor("#17191A"),
                    PropertyFactory.circleRadius(9f),
                    PropertyFactory.circleStrokeWidth(3f),
                    PropertyFactory.circleStrokeColor("#B7F34A")
                )
        )
        style.addLayer(
            CircleLayer(LAYER_GENERAL, SOURCE_ALERTS)
                .withFilter(Expression.eq(Expression.get("alertType"), Expression.literal("GENERAL")))
                .withProperties(
                    PropertyFactory.circleColor("#737A64"),
                    PropertyFactory.circleRadius(8f),
                    PropertyFactory.circleStrokeWidth(2f),
                    PropertyFactory.circleStrokeColor("#FFFEF8")
                )
        )
        style.addLayer(
            SymbolLayer(LAYER_LABELS, SOURCE_ALERTS)
                .withProperties(
                    PropertyFactory.textField(Expression.get("label")),
                    PropertyFactory.textSize(11f),
                    PropertyFactory.textOffset(arrayOf(0f, 1.5f)),
                    PropertyFactory.textColor("#17191A"),
                    PropertyFactory.textHaloColor("#FFFEF8"),
                    PropertyFactory.textHaloWidth(1.5f),
                    PropertyFactory.textAllowOverlap(true)
                )
        )
    }

    val existingUserSource = style.getSourceAs<GeoJsonSource>(SOURCE_USER)
    if (existingUserSource != null) {
        existingUserSource.setGeoJson(userGeoJson)
    } else {
        style.addSource(GeoJsonSource(SOURCE_USER, userGeoJson))
        style.addLayer(
            CircleLayer(LAYER_USER, SOURCE_USER).withProperties(
                PropertyFactory.circleColor("#17191A"),
                PropertyFactory.circleRadius(6f),
                PropertyFactory.circleStrokeWidth(4f),
                PropertyFactory.circleStrokeColor("#B7F34A")
            )
        )
    }
}

private fun buildAlertsGeoJson(alerts: List<EmergencyAlert>): String {
    val features = alerts.mapNotNull { alert ->
        val lat = alert.latitude ?: return@mapNotNull null
        val lon = alert.longitude ?: return@mapNotNull null
        val id = escapeJson(alert.alertId)
        val type = escapeJson(alert.alertType.name)
        val labelText = if (alert.isDemo) "${alert.alertType.shortCode} (DEMO)" else alert.alertType.shortCode
        """{"type":"Feature","geometry":{"type":"Point","coordinates":[$lon,$lat]},"properties":{"alertId":"$id","alertType":"$type","label":"${escapeJson(labelText)}","isDemo":${alert.isDemo}}}"""
    }
    return """{"type":"FeatureCollection","features":[${features.joinToString(",")}]}"""
}

private fun buildUserGeoJson(userLocation: Pair<Double, Double>?): String {
    if (userLocation == null) return """{"type":"FeatureCollection","features":[]}"""
    return """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"Point","coordinates":[${userLocation.second},${userLocation.first}]},"properties":{}}]}"""
}

private fun escapeJson(raw: String): String =
    raw.replace("\\", "\\\\").replace("\"", "\\\"")

@Composable
private fun OfflineTopoCanvasMap(
    alerts: List<EmergencyAlert>,
    regions: List<OfflineMapRegion>,
    selectedAlertId: String?,
    centerLat: Double,
    centerLon: Double,
    userLocation: Pair<Double, Double>?,
    zoomMultiplier: Float,
    onSelectAlert: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var panOffset by remember(centerLat, centerLon) { mutableStateOf(Offset.Zero) }
    var gestureZoom by remember { mutableFloatStateOf(1f) }
    val effectiveZoom = (zoomMultiplier * gestureZoom).coerceIn(0.65f, 4.5f)

    // Bounding box covering Indian Himalayan arc (J&K/Ladakh to Arunachal Pradesh)
    val minLon = 73.5
    val maxLon = 96.5
    val minLat = 26.5
    val maxLat = 36.0

    var markerScreenPositions by remember { mutableStateOf<List<Pair<String, Offset>>>(emptyList()) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SoftIvory)
            .border(1.dp, WarmGrey, RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    panOffset += pan
                    gestureZoom = (gestureZoom * zoom).coerceIn(0.65f, 4.5f)
                }
            }
            .pointerInput(alerts, panOffset, effectiveZoom) {
                detectTapGestures { tapOffset ->
                    val hit = markerScreenPositions.minByOrNull { (_, pos) ->
                        hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                    }
                    if (hit != null && hypot(hit.second.x - tapOffset.x, hit.second.y - tapOffset.y) <= 44f) {
                        onSelectAlert(hit.first)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun project(lat: Double, lon: Double): Offset {
                val baseX = ((lon - minLon) / (maxLon - minLon)).toFloat() * w
                val baseY = (1f - ((lat - minLat) / (maxLat - minLat)).toFloat()) * h
                val centerX = ((centerLon - minLon) / (maxLon - minLon)).toFloat() * w
                val centerY = (1f - ((centerLat - minLat) / (maxLat - minLat)).toFloat()) * h
                val dx = (baseX - centerX) * effectiveZoom + w / 2f + panOffset.x
                val dy = (baseY - centerY) * effectiveZoom + h / 2f + panOffset.y
                return Offset(dx, dy)
            }

            // Topographical contour lines (decorative terrain ridges)
            val contourColor = OutlineVariant.copy(alpha = 0.55f)
            for (latStep in 27..35) {
                val p1 = project(latStep.toDouble(), minLon)
                val p2 = project(latStep.toDouble(), maxLon)
                drawLine(contourColor, p1, p2, strokeWidth = 1f)
            }
            for (lonStep in 75..95 step 3) {
                val p1 = project(minLat, lonStep.toDouble())
                val p2 = project(maxLat, lonStep.toDouble())
                drawLine(contourColor, p1, p2, strokeWidth = 1f)
            }

            // Himalayan ridge elevation contour bands
            val ridgePath = Path().apply {
                val p0 = project(34.5, 74.0)
                val p1 = project(32.5, 77.5)
                val p2 = project(30.6, 79.6)
                val p3 = project(28.0, 88.5)
                val p4 = project(27.8, 93.0)
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
            }
            drawPath(
                path = ridgePath,
                color = SurfaceContainerHigh,
                style = Stroke(width = 24f * effectiveZoom.coerceAtMost(2f))
            )

            // NH-7 & NH-5 mountain highway corridors
            val highwayEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            val nh7Points = listOf(30.08 to 78.26, 30.40 to 79.32, 30.55 to 79.56, 30.74 to 79.49)
            for (i in 0 until nh7Points.lastIndex) {
                drawLine(
                    color = MutedSlate,
                    start = project(nh7Points[i].first, nh7Points[i].second),
                    end = project(nh7Points[i + 1].first, nh7Points[i + 1].second),
                    strokeWidth = 3f,
                    pathEffect = highwayEffect
                )
            }

            // Sector nodes (Chamoli, Kinnaur, Leh, Mangan, Tawang, Anantnag)
            regions.forEach { region ->
                val pos = project(region.centerLat, region.centerLon)
                if (pos.x in -40f..(w + 40f) && pos.y in -40f..(h + 40f)) {
                    drawCircle(color = MidnightBlack, radius = 6f, center = pos)
                    drawCircle(color = NeonLime, radius = 3f, center = pos)
                    drawSectorLabel(textMeasurer, region.stateName, pos + Offset(8f, -14f))
                }
            }

            // User approximate GPS reticle if granted
            userLocation?.let { (uLat, uLon) ->
                val uPos = project(uLat, uLon)
                drawCircle(color = NeonLime.copy(alpha = 0.3f), radius = 18f, center = uPos)
                drawCircle(color = MidnightBlack, radius = 6f, center = uPos)
            }

            // Alert Markers
            val positions = mutableListOf<Pair<String, Offset>>()
            alerts.forEach { alert ->
                val lat = alert.latitude ?: return@forEach
                val lon = alert.longitude ?: return@forEach
                val pos = project(lat, lon)
                positions += alert.alertId to pos
                val isSelected = alert.alertId == selectedAlertId

                val markerColor = when (alert.alertType) {
                    AlertType.SOS -> EmergencyRed
                    AlertType.LANDSLIDE -> WarningAmber
                    AlertType.FLOOD -> Color(0xFF2196F3)
                    AlertType.FIRE -> EmergencyRed
                    AlertType.MEDICAL -> MidnightBlack
                    AlertType.GENERAL -> MutedSlate
                }

                if (isSelected) {
                    drawCircle(
                        color = NeonLime,
                        radius = 24f,
                        center = pos
                    )
                }

                when (alert.alertType) {
                    AlertType.SOS -> {
                        drawCircle(color = EmergencyRed.copy(alpha = 0.25f), radius = 20f, center = pos)
                        drawCircle(color = markerColor, radius = 12f, center = pos)
                        drawCircle(color = PureIvory, radius = 4f, center = pos)
                    }
                    AlertType.LANDSLIDE -> {
                        val triangle = Path().apply {
                            moveTo(pos.x, pos.y - 14f)
                            lineTo(pos.x - 13f, pos.y + 10f)
                            lineTo(pos.x + 13f, pos.y + 10f)
                            close()
                        }
                        drawPath(triangle, color = WarningAmber)
                        drawPath(triangle, color = MidnightBlack, style = Stroke(width = 2.5f))
                    }
                    AlertType.FLOOD, AlertType.FIRE -> {
                        drawCircle(color = markerColor, radius = 12f, center = pos)
                    }
                    AlertType.MEDICAL -> {
                        drawCircle(color = MidnightBlack, radius = 12f, center = pos)
                        drawLine(NeonLime, pos - Offset(5f, 0f), pos + Offset(5f, 0f), strokeWidth = 3f)
                        drawLine(NeonLime, pos - Offset(0f, 5f), pos + Offset(0f, 5f), strokeWidth = 3f)
                    }
                    AlertType.GENERAL -> {
                        drawCircle(color = markerColor, radius = 10f, center = pos)
                    }
                }

                val tag = if (alert.isDemo) "DEMO" else alert.deviceId.takeLast(4)
                drawMarkerTag(textMeasurer, tag, pos + Offset(12f, -8f), alert.isDemo)
            }
            markerScreenPositions = positions
        }

        // Topographic legend badge
        Text(
            text = "HIMALAYAN OFFLINE VECTOR • SCALE ~${(180 / effectiveZoom).toInt()} km",
            style = MaterialTheme.typography.labelSmall,
            color = MidnightBlack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(PureIvory.copy(alpha = 0.94f))
                .border(1.dp, WarmGrey, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSectorLabel(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MutedSlate
        )
    )
    if (topLeft.x >= 0 && topLeft.y >= 0 && topLeft.x + result.size.width <= size.width) {
        drawText(result, topLeft = topLeft)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMarkerTag(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    isDemo: Boolean
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDemo) PureIvory else MidnightBlack
        )
    )
    val pad = 4f
    if (topLeft.x >= 0 && topLeft.y >= 0 && topLeft.x + result.size.width + pad * 2 <= size.width) {
        drawRect(
            color = if (isDemo) MidnightBlack else NeonLime,
            topLeft = topLeft - Offset(pad, 2f),
            size = androidx.compose.ui.geometry.Size(
                result.size.width + pad * 2,
                result.size.height + 4f
            )
        )
        drawText(result, topLeft = topLeft)
    }
}
