package ca.directdemocracycanada.android.feature.polls

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.double
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

data class ProjectedPoint(val x: Float, val y: Float)

data class RidingPolygonFeature(
    val name: String,
    val normalizedName: String,
    val provinceCode: String,
    val medianIncome: Int?,
    val rings: List<List<ProjectedPoint>>,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
)

data class CanadaMapGeometry(
    val ridings: List<RidingPolygonFeature>,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
)

/**
 * Parses bundled 343-riding Canadian electoral map GeoJSON + median income + province metadata
 * on Dispatchers.Default into normalized Mercator-projected polygons for zero-latency Canvas rendering.
 */
object CanadaMapParser {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cached: CanadaMapGeometry? = null

    suspend fun load(context: Context): CanadaMapGeometry = withContext(Dispatchers.Default) {
        cached?.let { return@withContext it }

        val incomeMap = runCatching {
            val raw = context.assets.open("map/median-income.json").bufferedReader().use { it.readText() }
            json.parseToJsonElement(raw).jsonObject.mapNotNull { (k, v) ->
                v.jsonPrimitive.intOrNull?.let { normalizeRidingKey(k) to it }
            }.toMap()
        }.getOrDefault(emptyMap())

        val provinceMap = runCatching {
            val raw = context.assets.open("map/RidingProvinces.json").bufferedReader().use { it.readText() }
            json.parseToJsonElement(raw).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content }
                .mapKeys { (k, _) -> normalizeRidingKey(k) }
        }.getOrDefault(emptyMap())

        val geoRaw = context.assets.open("map/districts_optimized.json").bufferedReader().use { it.readText() }
        val root = json.parseToJsonElement(geoRaw).jsonObject
        val features = root["features"]?.jsonArray ?: JsonArray(emptyList())

        var globalMinX = Float.MAX_VALUE
        var globalMaxX = -Float.MAX_VALUE
        var globalMinY = Float.MAX_VALUE
        var globalMaxY = -Float.MAX_VALUE

        val parsed = mutableListOf<RidingPolygonFeature>()
        for (el in features) {
            val obj = el.jsonObject
            val props = obj["properties"]?.jsonObject ?: continue
            val name = props["name"]?.jsonPrimitive?.content ?: continue
            val geom = obj["geometry"]?.jsonObject ?: continue
            val type = geom["type"]?.jsonPrimitive?.content ?: continue
            val coords = geom["coordinates"]?.jsonArray ?: continue

            val rings = mutableListOf<List<ProjectedPoint>>()
            if (type == "Polygon") {
                coords.firstOrNull()?.jsonArray?.let { outer ->
                    parseRing(outer)?.let { rings.add(it) }
                }
            } else if (type == "MultiPolygon") {
                for (poly in coords) {
                    poly.jsonArray.firstOrNull()?.jsonArray?.let { outer ->
                        parseRing(outer)?.let { rings.add(it) }
                    }
                }
            }
            if (rings.isEmpty()) continue

            var rMinX = Float.MAX_VALUE
            var rMaxX = -Float.MAX_VALUE
            var rMinY = Float.MAX_VALUE
            var rMaxY = -Float.MAX_VALUE
            for (ring in rings) {
                for (pt in ring) {
                    if (pt.x < rMinX) rMinX = pt.x
                    if (pt.x > rMaxX) rMaxX = pt.x
                    if (pt.y < rMinY) rMinY = pt.y
                    if (pt.y > rMaxY) rMaxY = pt.y
                }
            }
            if (rMinX < globalMinX) globalMinX = rMinX
            if (rMaxX > globalMaxX) globalMaxX = rMaxX
            if (rMinY < globalMinY) globalMinY = rMinY
            if (rMaxY > globalMaxY) globalMaxY = rMaxY

            val norm = normalizeRidingKey(name)
            parsed.add(
                RidingPolygonFeature(
                    name = name,
                    normalizedName = norm,
                    provinceCode = provinceMap[norm] ?: "",
                    medianIncome = incomeMap[norm],
                    rings = rings,
                    minX = rMinX,
                    maxX = rMaxX,
                    minY = rMinY,
                    maxY = rMaxY,
                ),
            )
        }

        CanadaMapGeometry(
            ridings = parsed,
            minX = globalMinX,
            maxX = globalMaxX,
            minY = globalMinY,
            maxY = globalMaxY,
        ).also { cached = it }
    }

    private fun parseRing(ringArray: JsonArray): List<ProjectedPoint>? {
        val pts = ArrayList<ProjectedPoint>(ringArray.size)
        for (pair in ringArray) {
            val arr = pair.jsonArray
            if (arr.size < 2) continue
            pts.add(project(arr[0].jsonPrimitive.double, arr[1].jsonPrimitive.double))
        }
        return pts.takeIf { it.size >= 3 }
    }

    // Lambert conformal conic, the projection Statistics Canada uses (EPSG:3347 parameters, unit
    // sphere). Mercator stretched the North several times over. y grows southward (screen space).
    private const val LAT0 = 63.390675 * PI / 180
    private const val LON0 = -91.866667 * PI / 180
    private const val SP1 = 49.0 * PI / 180
    private const val SP2 = 77.0 * PI / 180
    private fun t(lat: Double) = tan(PI / 4 + lat / 2)
    private val N = ln(cos(SP1) / cos(SP2)) / ln(t(SP2) / t(SP1))
    private val F = cos(SP1) * t(SP1).pow(N) / N
    private val RHO0 = F / t(LAT0).pow(N)

    fun project(lon: Double, lat: Double): ProjectedPoint {
        val rho = F / t(lat.coerceIn(30.0, 85.0) * PI / 180).pow(N)
        val theta = N * (lon * PI / 180 - LON0)
        // x1000: the drawing code assumes map extents well above 1 (it clamps them with coerceAtLeast(1f)).
        return ProjectedPoint((1000 * rho * sin(theta)).toFloat(), (-1000 * (RHO0 - rho * cos(theta))).toFloat())
    }

    fun normalizeRidingKey(raw: String): String =
        raw.lowercase()
            .replace("—", "-")
            .replace("–", "-")
            .replace("--", "-")
            .replace(Regex("[^a-z0-9]"), "")

    fun hitTest(geometry: CanadaMapGeometry, mapX: Float, mapY: Float): RidingPolygonFeature? {
        for (riding in geometry.ridings) {
            if (mapX < riding.minX || mapX > riding.maxX || mapY < riding.minY || mapY > riding.maxY) continue
            for (ring in riding.rings) {
                if (pointInPolygon(mapX, mapY, ring)) return riding
            }
        }
        return null
    }

    private fun pointInPolygon(x: Float, y: Float, poly: List<ProjectedPoint>): Boolean {
        var inside = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val xi = poly[i].x
            val yi = poly[i].y
            val xj = poly[j].x
            val yj = poly[j].y
            val intersect = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 0.00001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}
