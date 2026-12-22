package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.i18n.AppStrings
import com.example.model.GpsSignalState
import com.example.model.LatLngPoint
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandMint
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.InterFontFamily
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val TILE_PX = 256.0

@Composable
fun RouteMapView(
    routePoints: List<LatLngPoint>,
    currentLocation: LatLngPoint?,
    gpsSignalState: GpsSignalState,
    accuracyMeters: Float?,
    strings: AppStrings,
    isLiveTracking: Boolean,
    showControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Determine initial map anchor
    val anchorLat = currentLocation?.latitude ?: routePoints.lastOrNull()?.latitude
    val anchorLon = currentLocation?.longitude ?: routePoints.lastOrNull()?.longitude
    val hasCoordinates = anchorLat != null && anchorLon != null

    var zoomLevel by remember(routePoints.size > 1 && !isLiveTracking) {
        mutableIntStateOf(
            when {
                routePoints.size > 1 && !isLiveTracking -> estimateZoomForPoints(routePoints)
                else -> 16
            }
        )
    }

    var panOffsetX by remember(anchorLat, anchorLon, isLiveTracking) { mutableDoubleStateOf(0.0) }
    var panOffsetY by remember(anchorLat, anchorLon, isLiveTracking) { mutableDoubleStateOf(0.0) }

    val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val centerLat = if (hasCoordinates) {
        val baseLat = if (!isLiveTracking && routePoints.size >= 2) {
            (routePoints.minOf { it.latitude } + routePoints.maxOf { it.latitude }) / 2.0
        } else anchorLat!!
        val worldY = latToWorldY(baseLat, zoomLevel) + panOffsetY
        worldYToLat(worldY, zoomLevel)
    } else 0.0

    val centerLon = if (hasCoordinates) {
        val baseLon = if (!isLiveTracking && routePoints.size >= 2) {
            (routePoints.minOf { it.longitude } + routePoints.maxOf { it.longitude }) / 2.0
        } else anchorLon!!
        val worldX = lonToWorldX(baseLon, zoomLevel) + panOffsetX
        worldXToLon(worldX, zoomLevel)
    } else 0.0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFEAF1F8),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(hasCoordinates, zoomLevel) {
                    if (!hasCoordinates) return@pointerInput
                    detectTransformGestures { _, pan, zoom, _ ->
                        panOffsetX -= pan.x.toDouble()
                        panOffsetY -= pan.y.toDouble()
                        if (zoom > 1.25f && zoomLevel < 18) zoomLevel++
                        if (zoom < 0.78f && zoomLevel > 10) zoomLevel--
                    }
                }
        ) {
            // Subtle topographic fallback grid (always visible offline or while loading tiles)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 36.dp.toPx()
                val minorStep = 18.dp.toPx()
                val minorColor = Color(0xFFD5E1EE).copy(alpha = 0.45f)
                val majorColor = Color(0xFFBDD0E4).copy(alpha = 0.65f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(minorColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += minorStep
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(minorColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += minorStep
                }
                x = 0f
                while (x <= size.width) {
                    drawLine(majorColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                    x += step
                }
                y = 0f
                while (y <= size.height) {
                    drawLine(majorColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                    y += step
                }

                // Soft decorative compass arcs when idle without GPS fix
                if (!hasCoordinates) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = BrandBlue.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.42f,
                        center = center
                    )
                    drawCircle(
                        color = BrandBlue.copy(alpha = 0.16f),
                        radius = size.minDimension * 0.28f,
                        center = center,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                }
            }

            // Real OpenStreetMap slippy tiles when coordinates are available
            if (hasCoordinates) {
                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val widthPx = with(density) { maxWidth.toPx() }.toDouble()
                    val heightPx = with(density) { maxHeight.toPx() }.toDouble()
                    val centerWorldX = lonToWorldX(centerLon, zoomLevel)
                    val centerWorldY = latToWorldY(centerLat, zoomLevel)
                    val topLeftWorldX = centerWorldX - widthPx / 2.0
                    val topLeftWorldY = centerWorldY - heightPx / 2.0

                    val maxTileIndex = (1 shl zoomLevel) - 1
                    val startTileX = floor(topLeftWorldX / TILE_PX).toInt()
                    val endTileX = floor((topLeftWorldX + widthPx) / TILE_PX).toInt()
                    val startTileY = floor(topLeftWorldY / TILE_PX).toInt().coerceIn(0, maxTileIndex)
                    val endTileY = floor((topLeftWorldY + heightPx) / TILE_PX).toInt().coerceIn(0, maxTileIndex)
                    val tileSizeDp = with(density) { TILE_PX.toFloat().toDp() }

                    for (tx in startTileX..endTileX) {
                        val wrappedX = ((tx % (maxTileIndex + 1)) + (maxTileIndex + 1)) % (maxTileIndex + 1)
                        for (ty in startTileY..endTileY) {
                            val drawX = (tx * TILE_PX - topLeftWorldX).roundToInt()
                            val drawY = (ty * TILE_PX - topLeftWorldY).roundToInt()
                            val url = "https://tile.openstreetmap.org/$zoomLevel/$wrappedX/$ty.png"
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(url)
                                    .addHeader("User-Agent", "SportTrackerAndroid/1.0")
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                alpha = 0.88f,
                                modifier = Modifier
                                    .offset { IntOffset(drawX, drawY) }
                                    .size(tileSizeDp + 1.dp)
                            )
                        }
                    }

                    // Overlay GPS route polyline & markers
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (routePoints.size >= 2) {
                            val path = Path()
                            routePoints.forEachIndexed { idx, pt ->
                                val px = (lonToWorldX(pt.longitude, zoomLevel) - topLeftWorldX).toFloat()
                                val py = (latToWorldY(pt.latitude, zoomLevel) - topLeftWorldY).toFloat()
                                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            // White halo for crisp legibility on any map tile
                            drawPath(
                                path = path,
                                color = Color.White.copy(alpha = 0.9f),
                                style = Stroke(
                                    width = 9.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            drawPath(
                                path = path,
                                brush = Brush.linearGradient(listOf(BrandGreen, BrandBlue)),
                                style = Stroke(
                                    width = 5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Start pin
                            val first = routePoints.first()
                            val sx = (lonToWorldX(first.longitude, zoomLevel) - topLeftWorldX).toFloat()
                            val sy = (latToWorldY(first.latitude, zoomLevel) - topLeftWorldY).toFloat()
                            drawCircle(Color.White, radius = 8.dp.toPx(), center = Offset(sx, sy))
                            drawCircle(BrandGreen, radius = 5.5.dp.toPx(), center = Offset(sx, sy))

                            if (!isLiveTracking) {
                                val last = routePoints.last()
                                val ex = (lonToWorldX(last.longitude, zoomLevel) - topLeftWorldX).toFloat()
                                val ey = (latToWorldY(last.latitude, zoomLevel) - topLeftWorldY).toFloat()
                                drawCircle(Color.White, radius = 8.dp.toPx(), center = Offset(ex, ey))
                                drawCircle(BrandNavy, radius = 5.5.dp.toPx(), center = Offset(ex, ey))
                            }
                        }

                        // Current live pulsing marker
                        if (currentLocation != null) {
                            val cx = (lonToWorldX(currentLocation.longitude, zoomLevel) - topLeftWorldX).toFloat()
                            val cy = (latToWorldY(currentLocation.latitude, zoomLevel) - topLeftWorldY).toFloat()
                            if (isLiveTracking) {
                                drawCircle(
                                    color = BrandBlue.copy(alpha = pulseAlpha),
                                    radius = 12.dp.toPx() * pulseScale,
                                    center = Offset(cx, cy)
                                )
                            } else {
                                drawCircle(
                                    color = BrandBlue.copy(alpha = 0.2f),
                                    radius = 16.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }
                            drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(BrandBlue, radius = 6.dp.toPx(), center = Offset(cx, cy))
                        }
                    }
                }
            } else {
                // Clean empty vector hint centered on map canvas
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (gpsSignalState) {
                                GpsSignalState.NO_PERMISSION, GpsSignalState.DISABLED -> Icons.Filled.GpsOff
                                else -> Icons.Filled.GpsNotFixed
                            },
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = strings.mapOfflineGridHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandNavy.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // GPS Signal Status Badge (top-start)
            val (signalColor, signalBg, signalText, signalIcon) = when (gpsSignalState) {
                GpsSignalState.GOOD -> SignalStyle(BrandGreen, BrandMint, strings.gpsGood, Icons.Filled.GpsFixed)
                GpsSignalState.WEAK -> SignalStyle(Color(0xFFD97706), Color(0xFFFEF3C7), strings.gpsWeak, Icons.Filled.GpsNotFixed)
                GpsSignalState.SEARCHING -> SignalStyle(BrandBlue, Color.White.copy(alpha = 0.94f), strings.gpsSearching, Icons.Filled.GpsNotFixed)
                GpsSignalState.DISABLED -> SignalStyle(Color(0xFFDC2626), Color(0xFFFEE2E2), strings.gpsDisabled, Icons.Filled.GpsOff)
                GpsSignalState.NO_PERMISSION -> SignalStyle(Color(0xFFDC2626), Color(0xFFFEE2E2), strings.gpsNoPermission, Icons.Filled.GpsOff)
            }
            if (isLiveTracking || showControls) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = signalBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = signalIcon,
                            contentDescription = null,
                            tint = signalColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (accuracyMeters != null && gpsSignalState == GpsSignalState.GOOD) {
                                "$signalText • ±${accuracyMeters.roundToInt()}${strings.metersUnit}"
                            } else {
                                signalText
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = signalColor
                        )
                    }
                }
            }

            // Zoom & Recenter Controls (bottom-end)
            if (showControls && hasCoordinates) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapControlButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "Zoom in",
                        testTag = "map_zoom_in",
                        onClick = { if (zoomLevel < 18) zoomLevel++ }
                    )
                    MapControlButton(
                        icon = Icons.Filled.Remove,
                        contentDescription = "Zoom out",
                        testTag = "map_zoom_out",
                        onClick = { if (zoomLevel > 10) zoomLevel-- }
                    )
                    MapControlButton(
                        icon = Icons.Filled.MyLocation,
                        contentDescription = "Recenter",
                        testTag = "map_recenter",
                        tint = BrandBlue,
                        onClick = {
                            panOffsetX = 0.0
                            panOffsetY = 0.0
                        }
                    )
                }
            }

            // OSM Attribution Pill (bottom-start)
            if (hasCoordinates) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "© OpenStreetMap",
                        fontFamily = InterFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = BrandNavy.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

private data class SignalStyle(
    val color: Color,
    val bg: Color,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    tint: Color = BrandNavy,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.94f),
            shadowElevation = 3.dp,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

private fun lonToWorldX(lon: Double, zoom: Int): Double {
    val scale = TILE_PX * 2.0.pow(zoom.toDouble())
    return ((lon + 180.0) / 360.0) * scale
}

private fun latToWorldY(lat: Double, zoom: Int): Double {
    val safeLat = lat.coerceIn(-85.0511, 85.0511)
    val rad = safeLat * PI / 180.0
    val scale = TILE_PX * 2.0.pow(zoom.toDouble())
    return ((1.0 - ln(tan(rad) + 1.0 / kotlin.math.cos(rad)) / PI) / 2.0) * scale
}

private fun worldXToLon(x: Double, zoom: Int): Double {
    val scale = TILE_PX * 2.0.pow(zoom.toDouble())
    return (x / scale) * 360.0 - 180.0
}

private fun worldYToLat(y: Double, zoom: Int): Double {
    val scale = TILE_PX * 2.0.pow(zoom.toDouble())
    val n = PI - 2.0 * PI * y / scale
    return (180.0 / PI) * atan(sinh(n))
}

private fun estimateZoomForPoints(points: List<LatLngPoint>): Int {
    val latSpan = (points.maxOf { it.latitude } - points.minOf { it.latitude }).coerceAtLeast(0.001)
    val lonSpan = (points.maxOf { it.longitude } - points.minOf { it.longitude }).coerceAtLeast(0.001)
    val maxSpan = maxOf(latSpan, lonSpan)
    return when {
        maxSpan < 0.004 -> 17
        maxSpan < 0.01 -> 16
        maxSpan < 0.025 -> 15
        maxSpan < 0.06 -> 14
        maxSpan < 0.14 -> 13
        maxSpan < 0.35 -> 12
        else -> 11
    }
}
