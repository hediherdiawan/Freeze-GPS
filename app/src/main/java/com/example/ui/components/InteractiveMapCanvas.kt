package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FavoriteLocationEntity
import com.example.data.model.LocationTelemetry
import com.example.domain.OsmTileCache
import com.example.ui.theme.GpsTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val TILE_SIZE = 256.0

private fun latLonToWorldPx(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
    val scale = TILE_SIZE * 2.0.pow(zoom.toDouble())
    val safeLat = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(safeLat)
    val x = (lon + 180.0) / 360.0 * scale
    val y = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * scale
    return x to y
}

private fun worldPxToLatLon(wx: Double, wy: Double, zoom: Int): Pair<Double, Double> {
    val scale = TILE_SIZE * 2.0.pow(zoom.toDouble())
    val lon = wx / scale * 360.0 - 180.0
    val n = PI - 2.0 * PI * wy / scale
    val lat = Math.toDegrees(atan(sinh(n)))
    return lat.coerceIn(-85.0511, 85.0511) to lon.coerceIn(-180.0, 180.0)
}

@Composable
fun InteractiveMapCanvas(
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Int,
    tileCache: OsmTileCache,
    allowOnlineTiles: Boolean,
    actualLocation: LocationTelemetry?,
    favorites: List<FavoriteLocationEntity>,
    onCenterChanged: (Double, Double, Boolean) -> Unit,
    onZoomChange: (Int) -> Unit,
    onCenterOnActual: () -> Unit,
    modifier: Modifier = Modifier
) {
    val loadedTiles = remember { mutableStateMapOf<String, Bitmap>() }
    val currentLat by rememberUpdatedState(centerLat)
    val currentLon by rememberUpdatedState(centerLon)
    val currentZoom by rememberUpdatedState(zoomLevel)
    val currentOnChanged by rememberUpdatedState(onCenterChanged)

    val centerWorld = latLonToWorldPx(centerLat, centerLon, zoomLevel)
    val centerTileX = floor(centerWorld.first / TILE_SIZE).toInt()
    val centerTileY = floor(centerWorld.second / TILE_SIZE).toInt()

    // Request nearby tiles when center, zoom, or online toggle changes
    LaunchedEffect(centerTileX, centerTileY, zoomLevel, allowOnlineTiles) {
        val maxTile = 1 shl zoomLevel
        for (dx in -2..2) {
            for (dy in -2..2) {
                val tx = ((centerTileX + dx) % maxTile + maxTile) % maxTile
                val ty = centerTileY + dy
                if (ty in 0 until maxTile) {
                    val key = "$zoomLevel/$tx/$ty"
                    if (!loadedTiles.containsKey(key)) {
                        val mem = tileCache.getMemoryCached(zoomLevel, tx, ty)
                        if (mem != null) {
                            loadedTiles[key] = mem
                        } else {
                            launch {
                                val bmp = tileCache.loadTile(zoomLevel, tx, ty, allowOnlineTiles)
                                if (bmp != null) {
                                    loadedTiles[key] = bmp
                                }
                            }
                        }
                    }
                }
            }
        }
        // Keep map bounded
        if (loadedTiles.size > 80) {
            val staleKeys = loadedTiles.keys.take(loadedTiles.size - 50)
            staleKeys.forEach { loadedTiles.remove(it) }
        }
    }

    val cyan = GpsTheme.extended.cyan
    val electricBlue = GpsTheme.extended.electricBlue
    val emerald = GpsTheme.extended.active
    val amber = GpsTheme.extended.warning
    val isDark = GpsTheme.extended.isDark

    val infiniteTransition = rememberInfiniteTransition(label = "pinPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val darkTileFilter = remember(isDark) {
        if (isDark) {
            // Subtle tactical dark navy inversion filter for OSM tiles
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.65f, 0f, 0f, 0f, 180f,
                        0f, -0.60f, 0f, 0f, 188f,
                        0f, 0f, -0.45f, 0f, 196f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else {
            null
        }
    }

    val mapDesc = stringResource(R.string.cd_map_canvas)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (isDark) Color(0xFF071122) else Color(0xFFDCE7F2))
            .border(1.dp, GpsTheme.extended.glassBorder, RoundedCornerShape(22.dp))
            .semantics { contentDescription = mapDesc }
            .testTag("interactive_map_canvas")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val (cx, cy) = latLonToWorldPx(currentLat, currentLon, currentZoom)
                        val tappedWx = cx + (offset.x - size.width / 2f)
                        val tappedWy = cy + (offset.y - size.height / 2f)
                        val (nLat, nLon) = worldPxToLatLon(tappedWx, tappedWy, currentZoom)
                        currentOnChanged(nLat, nLon, true)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            currentOnChanged(currentLat, currentLon, true)
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        val (cx, cy) = latLonToWorldPx(currentLat, currentLon, currentZoom)
                        val nextWx = cx - dragAmount.x
                        val nextWy = cy - dragAmount.y
                        val (nLat, nLon) = worldPxToLatLon(nextWx, nextWy, currentZoom)
                        currentOnChanged(nLat, nLon, false)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val halfW = w / 2f
            val halfH = h / 2f
            val (cwX, cwY) = latLonToWorldPx(centerLat, centerLon, zoomLevel)
            val maxTile = 1 shl zoomLevel
            val tileSizeInt = TILE_SIZE.roundToInt()

            // 1. Tactical coordinate grid (always drawn as crisp offline base)
            val gridStep = 64f
            val offsetX = (-(cwX % gridStep)).toFloat()
            val offsetY = (-(cwY % gridStep)).toFloat()
            val gridLineColor = if (isDark) cyan.copy(alpha = 0.08f) else electricBlue.copy(alpha = 0.14f)
            var gx = offsetX
            while (gx < w) {
                drawLine(gridLineColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += gridStep
            }
            var gy = offsetY
            while (gy < h) {
                drawLine(gridLineColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += gridStep
            }

            // 2. Render cached/loaded OSM tiles over grid
            val minTx = floor((cwX - halfW) / TILE_SIZE).toInt()
            val maxTx = floor((cwX + halfW) / TILE_SIZE).toInt()
            val minTy = floor((cwY - halfH) / TILE_SIZE).toInt()
            val maxTy = floor((cwY + halfH) / TILE_SIZE).toInt()

            for (txRaw in minTx..maxTx) {
                val tx = ((txRaw % maxTile) + maxTile) % maxTile
                for (ty in minTy..maxTy) {
                    if (ty !in 0 until maxTile) continue
                    val bmp = loadedTiles["$zoomLevel/$tx/$ty"] ?: continue
                    val drawX = (txRaw * TILE_SIZE - cwX + halfW).roundToInt()
                    val drawY = (ty * TILE_SIZE - cwY + halfH).roundToInt()
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(drawX, drawY),
                        dstSize = IntSize(tileSizeInt + 1, tileSizeInt + 1),
                        colorFilter = darkTileFilter
                    )
                }
            }

            // 3. Draw favorite pins
            favorites.forEach { fav ->
                val (fx, fy) = latLonToWorldPx(fav.latitude, fav.longitude, zoomLevel)
                val sx = (fx - cwX + halfW).toFloat()
                val sy = (fy - cwY + halfH).toFloat()
                if (sx in -20f..(w + 20f) && sy in -20f..(h + 20f)) {
                    drawCircle(amber.copy(alpha = 0.25f), radius = 14f, center = Offset(sx, sy))
                    drawCircle(amber, radius = 6.5f, center = Offset(sx, sy))
                    drawCircle(Color.White, radius = 2.5f, center = Offset(sx, sy))
                }
            }

            // 4. Draw actual device location dot + accuracy halo
            if (actualLocation != null) {
                val (ax, ay) = latLonToWorldPx(actualLocation.latitude, actualLocation.longitude, zoomLevel)
                val sx = (ax - cwX + halfW).toFloat()
                val sy = (ay - cwY + halfH).toFloat()
                if (sx in -120f..(w + 120f) && sy in -120f..(h + 120f)) {
                    val metersPerPx = (156543.03392 * cos(Math.toRadians(actualLocation.latitude)) / 2.0.pow(zoomLevel.toDouble())).coerceAtLeast(0.05)
                    val accPx = ((actualLocation.accuracyMeters ?: 20f) / metersPerPx).toFloat().coerceIn(14f, 110f)
                    drawCircle(emerald.copy(alpha = 0.14f), radius = accPx, center = Offset(sx, sy))
                    drawCircle(emerald.copy(alpha = 0.55f), radius = accPx, center = Offset(sx, sy), style = Stroke(1.5f))
                    drawCircle(emerald.copy(alpha = 0.35f), radius = 14f, center = Offset(sx, sy))
                    drawCircle(emerald, radius = 7f, center = Offset(sx, sy))
                    drawCircle(Color.White, radius = 2.5f, center = Offset(sx, sy))
                }
            }

            // 5. Center selected pin + crosshair + pulse ring
            val center = Offset(halfW, halfH)
            drawLine(
                color = cyan.copy(alpha = 0.35f),
                start = Offset(center.x - 42f, center.y),
                end = Offset(center.x + 42f, center.y),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
            drawLine(
                color = cyan.copy(alpha = 0.35f),
                start = Offset(center.x, center.y - 42f),
                end = Offset(center.x, center.y + 42f),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )

            val pulseRadius = 12f + pulseProgress * 34f
            drawCircle(
                color = cyan.copy(alpha = (1f - pulseProgress) * 0.55f),
                radius = pulseRadius,
                center = center,
                style = Stroke(width = 2.5f)
            )

            // Stylized marker pin hovering slightly above center tip
            val pinPath = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(center.x - 16f, center.y - 18f, center.x - 20f, center.y - 34f, center.x, center.y - 40f)
                cubicTo(center.x + 20f, center.y - 34f, center.x + 16f, center.y - 18f, center.x, center.y)
                close()
            }
            drawPath(pinPath, color = electricBlue)
            drawPath(pinPath, color = cyan, style = Stroke(width = 2.5f))
            drawCircle(Color.White, radius = 6.5f, center = Offset(center.x, center.y - 24f))
            drawCircle(cyan, radius = 4f, center = Offset(center.x, center.y - 24f))

            // 6. Scale bar hint in bottom-left canvas
            val metersPerPx = 156543.03392 * cos(Math.toRadians(centerLat)) / 2.0.pow(zoomLevel.toDouble())
            val barPx = 88f
            val barMeters = barPx * metersPerPx
            val scaleText = if (barMeters >= 1000.0) {
                String.format("%.1f km", barMeters / 1000.0)
            } else {
                String.format("%.0f m", barMeters)
            }
            drawLine(cyan.copy(alpha = 0.85f), Offset(28f, h - 26f), Offset(28f + barPx, h - 26f), strokeWidth = 3f)
            drawLine(cyan.copy(alpha = 0.85f), Offset(28f, h - 34f), Offset(28f, h - 20f), strokeWidth = 3f)
            drawLine(cyan.copy(alpha = 0.85f), Offset(28f + barPx, h - 34f), Offset(28f + barPx, h - 20f), strokeWidth = 3f)
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.argb(220, 226, 244, 255)
                    textSize = 24f
                    isAntiAlias = true
                }
                canvas.nativeCanvas.drawText(scaleText, 28f, h - 40f, paint)
            }
        }

        // Top-left mode chip
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = RoundedCornerShape(50),
            color = GpsTheme.extended.glassFillStrong,
            border = androidx.compose.foundation.BorderStroke(1.dp, GpsTheme.extended.glassBorder)
        ) {
            Text(
                text = if (allowOnlineTiles && loadedTiles.isNotEmpty()) {
                    "OSM • Z$zoomLevel"
                } else {
                    "GRID OFFLINE • Z$zoomLevel"
                },
                style = MaterialTheme.typography.labelSmall,
                color = cyan,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Right-side map controls (Zoom +, -, Center Actual)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = GpsTheme.extended.glassFillStrong,
                border = androidx.compose.foundation.BorderStroke(1.dp, GpsTheme.extended.glassBorder)
            ) {
                IconButton(
                    onClick = { onZoomChange(zoomLevel + 1) },
                    modifier = Modifier.testTag("map_zoom_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_zoom_in),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = GpsTheme.extended.glassFillStrong,
                border = androidx.compose.foundation.BorderStroke(1.dp, GpsTheme.extended.glassBorder)
            ) {
                IconButton(
                    onClick = { onZoomChange(zoomLevel - 1) },
                    modifier = Modifier.testTag("map_zoom_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_zoom_out),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = GpsTheme.extended.cyanContainer,
                border = androidx.compose.foundation.BorderStroke(1.dp, cyan.copy(alpha = 0.55f))
            ) {
                IconButton(
                    onClick = onCenterOnActual,
                    modifier = Modifier.testTag("map_center_actual_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.cd_center_location),
                        tint = cyan
                    )
                }
            }
        }
    }
}
