package ca.directdemocracycanada.android.feature.polls

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** A rectangle in projected map coordinates. */
data class MapBox(val minX: Float, val minY: Float, val maxX: Float, val maxY: Float)

internal const val ONTARIO = "35"

/** Bounds of every riding in a province (SGC code, e.g. "35" = Ontario), or null if none match. */
internal fun provinceBox(geometry: CanadaMapGeometry, provinceCode: String): MapBox? {
    val r = geometry.ridings.filter { it.provinceCode == provinceCode }.ifEmpty { return null }
    return MapBox(r.minOf { it.minX }, r.minOf { it.minY }, r.maxOf { it.maxX }, r.maxOf { it.maxY })
}

/** The province around a riding; the riding itself if its province is unknown. */
internal fun homeBoxFor(geometry: CanadaMapGeometry, riding: RidingPolygonFeature): MapBox =
    provinceBox(geometry, riding.provinceCode) ?: MapBox(riding.minX, riding.minY, riding.maxX, riding.maxY)

/**
 * Zoom and pan that fit [box] on a [w]x[h] canvas, using the same transform the map draws with:
 * screen = ((m - min) * base + off - size / 2) * scale + size / 2 + pan.
 */
internal fun viewFor(geometry: CanadaMapGeometry, w: Float, h: Float, box: MapBox): Pair<Float, Offset> {
    val mapW = (geometry.maxX - geometry.minX).coerceAtLeast(1f)
    val mapH = (geometry.maxY - geometry.minY).coerceAtLeast(1f)
    val base = minOf((w - 24f) / mapW, (h - 24f) / mapH)
    val offX = (w - mapW * base) / 2f
    val offY = (h - mapH * base) / 2f
    val boxW = ((box.maxX - box.minX) * base * 1.1f).coerceAtLeast(1f)
    val boxH = ((box.maxY - box.minY) * base * 1.1f).coerceAtLeast(1f)
    val scale = minOf(w / boxW, h / boxH).coerceIn(1f, 14f)
    val cx = ((box.minX + box.maxX) / 2f - geometry.minX) * base + offX
    val cy = ((box.minY + box.maxY) / 2f - geometry.minY) * base + offY
    return scale to Offset(-(cx - w / 2f) * scale, -(cy - h / 2f) * scale)
}

/** Approximate (network) location, or null. Caller must hold ACCESS_COARSE_LOCATION. Never leaves the device. */
@SuppressLint("MissingPermission")
internal suspend fun approximateLocation(context: Context): Location? {
    val lm = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = buildList {
        if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.PASSIVE_PROVIDER)
    }.filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
    providers.firstNotNullOfOrNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }?.let { return it }
    if (Build.VERSION.SDK_INT < 30) return null
    val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER } ?: return null
    return withTimeoutOrNull(8_000) {
        suspendCancellableCoroutine { cont ->
            lm.getCurrentLocation(provider, null, context.mainExecutor) { cont.resume(it) }
        }
    }
}
