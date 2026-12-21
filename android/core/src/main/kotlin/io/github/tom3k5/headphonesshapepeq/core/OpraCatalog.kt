package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.sqrt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/**
 * Streaming reader for the OPRA JSONL catalog (`database_v1.jsonl`).
 * Each line is one `vendor`, `product`, or `eq` record joined later by `product_id`.
 * The 12 MB file is parsed line by line; the JSON tree of the whole file is never kept.
 *
 * Dataset: OPRA, CC BY-SA 4.0. Snapshot pin: commit `0b88ecd4e2bef7cf69fd5d50f1d06fb586c10865`.
 */
object OpraCatalog {
    const val PINNED_COMMIT = "0b88ecd4e2bef7cf69fd5d50f1d06fb586c10865"
    const val DATABASE_FILE = "database_v1.jsonl"
    val BUTTERWORTH_Q: Double = sqrt(0.5)
    val SCHEMA_SLOPES = setOf(6, 12, 18, 24, 30, 36)

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    enum class TargetFamily {
        HARMAN,
        USOUND,
        ORATORY,
        RTINGS,
        AUTOEQ_DEFAULT,
        OTHER,
    }

    data class Warning(
        val code: String,
        val message: String,
    )

    data class Vendor(val id: String, val name: String)

    data class Product(
        val id: String,
        val name: String,
        val vendorId: String,
        val subtype: String?,
        val formFactor: String?,
    )

    data class Preset(
        val id: String,
        val productId: String,
        val vendorName: String,
        val productName: String,
        val author: String,
        val details: String,
        val subtype: String?,
        val formFactor: String?,
        val eq: ImportedEq,
        val targetFamily: TargetFamily,
        val warnings: List<Warning>,
    ) {
        val name: String get() = "$vendorName $productName"
        val source: String get() = author
        val haystackLower: String =
            "$vendorName $productName $author $details $productId $id".lowercase()

        fun toEntry(): AutoEqCatalog.Entry = AutoEqCatalog.Entry(
            name = name,
            source = author,
            rig = details.ifBlank { null },
            formFactor = formFactor,
            relativeDir = id,
        )
    }

    data class Catalog(
        val vendors: Map<String, Vendor>,
        val products: Map<String, Product>,
        val presets: List<Preset>,
    ) {
        private val byId = presets.associateBy { it.id }

        fun preset(id: String): Preset? = byId[id]

        fun search(query: String): List<Preset> {
            val q = query.trim().lowercase()
            if (q.isEmpty()) return presets
            return presets.filter { q in it.haystackLower }
        }

        fun presetsForProduct(productId: String): List<Preset> =
            presets.filter { it.productId == productId }
    }

    fun parse(text: String): Catalog = parse(text.lineSequence())

    fun parse(lines: Sequence<String>): Catalog {
        val vendors = LinkedHashMap<String, Vendor>()
        val products = LinkedHashMap<String, Product>()
        val rawEq = ArrayList<RawEq>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val root = runCatching { json.parseToJsonElement(trimmed).jsonObject }.getOrNull() ?: continue
            val type = root.string("type") ?: continue
            val id = root.string("id") ?: continue
            val data = root["data"] as? JsonObject ?: continue
            when (type) {
                "vendor" -> vendors[id] = Vendor(id, data.string("name") ?: id)
                "product" -> {
                    val vendorId = data.string("vendor_id") ?: id.substringBefore("::")
                    val subtype = data.string("subtype")
                    products[id] = Product(
                        id = id,
                        name = data.string("name") ?: id,
                        vendorId = vendorId,
                        subtype = subtype,
                        formFactor = formFactorOf(subtype),
                    )
                }
                "eq" -> rawEq += RawEq(id, data)
            }
        }
        val presets = ArrayList<Preset>(rawEq.size)
        for (eq in rawEq) {
            val productId = eq.data.string("product_id") ?: continue
            val product = products[productId] ?: continue
            val vendor = vendors[product.vendorId]
            presets += toPreset(eq, product, vendor?.name ?: product.vendorId)
        }
        return Catalog(vendors, products, presets)
    }

    fun formFactorOf(subtype: String?): String? = when (subtype) {
        "in_ear" -> "in-ear"
        "over_the_ear" -> "over-ear"
        "on_ear" -> "on-ear"
        "earbuds" -> "earbud"
        else -> null
    }

    fun targetFamily(author: String, details: String, subtype: String?): TargetFamily {
        val a = author.trim()
        val d = details.lowercase()
        return when {
            a.equals("oratory1990", ignoreCase = true) && "harman" in d -> TargetFamily.HARMAN
            a.equals("oratory1990", ignoreCase = true) && "usound" in d -> TargetFamily.USOUND
            a.equals("oratory1990", ignoreCase = true) && "oratory1990" in d -> TargetFamily.ORATORY
            a.startsWith("Rtings", ignoreCase = true) -> TargetFamily.RTINGS
            a.equals("AutoEQ", ignoreCase = true) -> TargetFamily.AUTOEQ_DEFAULT
            else -> TargetFamily.OTHER
        }
    }

    fun mismatchWarnings(source: Preset, target: Preset): List<Warning> {
        val out = ArrayList<Warning>()
        if (source.targetFamily != target.targetFamily) {
            out += Warning("TARGET_FAMILY", "A and B use different target families; ΔT is not applied")
        }
        if (source.formFactor != target.formFactor) {
            out += Warning("SUBTYPE", "A and B have different form factors")
        }
        if (source.eq.bands.size < 7) out += Warning("FEWER_THAN_7", "Source preset has fewer than 7 bands")
        if (target.eq.bands.size < 7) out += Warning("FEWER_THAN_7", "Target preset has fewer than 7 bands")
        return out
    }

    data class CatalogApply(
        val eq: ImportedEq,
        val catalogGainDb: Double,
        val maxResponseDb: Double,
        val catalogHeadroomDb: Double,
        val appliedPreampDb: Double,
    )

    /**
     * Stores catalog `gain_db` as preamp, then checks `gain_db + max(response)` in [form].
     * A positive sum is clipping; [CatalogApply.appliedPreampDb] then drops to cover the peak.
     * Simulation fits do not copy this value; they recompute preamp from the fitted bands.
     */
    const val TARGET_PREFIX = "opra:"
    const val LICENSE_URI = "https://creativecommons.org/licenses/by-sa/4.0/"
    const val CATALOG_PAGE = "https://innovibe.pl/opra/"

    fun targetId(eqId: String): String = TARGET_PREFIX + eqId

    fun eqIdFromTarget(targetId: String?): String? =
        targetId?.takeIf { it.startsWith(TARGET_PREFIX) }?.removePrefix(TARGET_PREFIX)?.takeIf { it.isNotBlank() }

    fun attributionLines(preset: Preset? = null): List<String> = buildList {
        add("# OPRA (Open Profiles for Revealing Audio), CC BY-SA 4.0")
        add("# License: $LICENSE_URI")
        add("# Database file was gzip-compressed for distribution.")
        add("# Catalog: $CATALOG_PAGE")
        if (preset != null) {
            add("# Preset: ${preset.id}")
            add("# Author: ${preset.author}")
            if (preset.details.isNotBlank()) add("# Details: ${preset.details}")
        }
    }

    fun apoText(preset: Preset): String {
        return buildString {
            attributionLines(preset).forEach { append(it).append('\n') }
            append(ApoText.format(preset.eq.bands, preset.eq.preampDb ?: 0.0))
        }
    }

    data class DeviceApply(
        val eq: ImportedEq,
        val issues: List<String>,
        val simplifiedFrom: Int? = null,
        val simplifiedTo: Int? = null,
    ) {
        val refused: Boolean get() = issues.isNotEmpty()
    }

    /**
     * Catalog apply: keep `gain_db`, drop preamp until headroom is non-negative in [target] shelf form,
     * then [DeviceFit]. Simulation fits pass [catalogHeadroom] = false so preamp stays the fitted value.
     */
    fun fitForDevice(eq: ImportedEq, target: DeviceTarget, catalogHeadroom: Boolean): DeviceApply {
        val ready = if (catalogHeadroom) applyCatalogPreset(eq, target.shelfForm).eq else eq
        val profile = Profile(
            id = "opra",
            name = "opra",
            bands = ready.bands,
            preampDb = ready.preampDb,
            createdAt = 0L,
            updatedAt = 0L,
        )
        return when (val out = DeviceFit.forSend(target, profile)) {
            is DeviceFit.Out.AsIs, is DeviceFit.Out.EnabledOnly ->
                DeviceApply(ImportedEq(out.profile.bands, out.profile.preampDb ?: ready.preampDb), emptyList())
            is DeviceFit.Out.Simplified -> {
                val simplified = ImportedEq(out.profile.bands, out.profile.preampDb ?: ready.preampDb)
                val safe = if (catalogHeadroom) applyCatalogPreset(simplified, target.shelfForm, target.preampStep).eq else simplified
                DeviceApply(
                    safe,
                    emptyList(),
                    out.from,
                    out.to,
                )
            }
            is DeviceFit.Out.Refused -> DeviceApply(ready, out.issues)
        }
    }

    fun applyCatalogPreset(eq: ImportedEq, form: ShelfForm, stepDb: Double = 0.1): CatalogApply {
        val catalogGain = eq.preampDb ?: 0.0
        val maxResponse = Preamp.maxResponseDb(eq.bands, form)
        val catalogHeadroom = -(catalogGain + maxResponse)
        var applied = catalogGain
        if (applied + maxResponse > 1e-9) {
            applied = Preamp.floorTo(-maxResponse, stepDb)
            if (applied + maxResponse > 1e-9) {
                applied = Preamp.floorTo(applied - stepDb + 1e-9, stepDb)
            }
        }
        return CatalogApply(
            eq = eq.copy(preampDb = applied),
            catalogGainDb = catalogGain,
            maxResponseDb = maxResponse,
            catalogHeadroomDb = catalogHeadroom,
            appliedPreampDb = applied,
        )
    }

    fun lookup(
        catalog: Catalog,
        opraEqId: String?,
        name: String,
        source: String,
        details: String? = null,
    ): Preset? {
        if (!opraEqId.isNullOrBlank()) catalog.preset(opraEqId)?.let { return it }
        val key = normalizeName(name)
        val src = source.trim()
            collisionProductId(key)?.let { productId ->
            val silver = (details?.contains("silver", ignoreCase = true) == true) ||
                src.contains("silver", ignoreCase = true) ||
                key.contains("silver")
            val hits = catalog.presetsForProduct(productId)
                .filter { sourceMatches(it, src, details) }
                .filter { !silver || it.details.contains("silver", ignoreCase = true) }
            if (hits.size == 1) return hits[0]
            hits.firstOrNull { details != null && details.equals(it.details, ignoreCase = true) }?.let { return it }
            hits.firstOrNull()?.let { return it }
        }
        val matches = catalog.presets.filter { preset ->
            normalizeName(preset.productName) == key || normalizeName(preset.name) == key
        }.filter { sourceMatches(it, src, details) }
        return matches.singleOrNull() ?: matches.firstOrNull()
    }

    internal fun normalizeName(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), "")

    private fun collisionProductId(normalizedName: String): String? {
        val stem = normalizedName.removeSuffix("silver")
        return when (stem) {
            "sennheiserhd600", "hd600" -> "sennheiser::hd_600"
            "sennheiserhd6002020", "hd6002020" -> "sennheiser::hd_600_2020"
            "simgotaudioew300", "ew300", "simgotew300" -> "simgot_audio::ew300"
            else -> null
        }
    }

    private fun sourceMatches(preset: Preset, source: String, details: String?): Boolean {
        if (source.isBlank()) return true
        if (preset.author.equals(source, ignoreCase = true)) return true
        if (preset.details.contains(source, ignoreCase = true)) return true
        if (details != null && preset.details.contains(details, ignoreCase = true)) return true
        val measured = Regex("""measured by\s+(.+)""", RegexOption.IGNORE_CASE).find(preset.details)?.groupValues?.get(1)
        return measured != null && measured.contains(source, ignoreCase = true)
    }

    private class RawEq(val id: String, val data: JsonObject)

    private fun toPreset(eq: RawEq, product: Product, vendorName: String): Preset {
        val author = eq.data.string("author") ?: ""
        val details = eq.data.string("details") ?: ""
        val params = eq.data["parameters"] as? JsonObject
        val gain = params?.number("gain_db")
        val warnings = ArrayList<Warning>()
        val bands = ArrayList<Band>()
        val rawBands = params?.get("bands") as? JsonArray ?: JsonArray(emptyList())
        rawBands.forEachIndexed { index, element ->
            val band = element as? JsonObject ?: return@forEachIndexed
            mapBand(band, index, warnings)?.let { bands += it }
        }
        if (bands.size < 7) warnings += Warning("FEWER_THAN_7", "Preset has fewer than 7 bands")
        if (bands.any { it.type == FilterType.PEAK && it.freqHz > 9_000.0 }) {
            warnings += Warning("PEAK_ABOVE_9KHZ", "Raw catalog preset has a peak above 9 kHz and is not marked as meeting AEQ-8")
        }
        val family = targetFamily(author, details, product.subtype)
        if (family == TargetFamily.AUTOEQ_DEFAULT) {
            warnings += Warning("AUTOEQ_DEFAULT", "AutoEQ preset has no declared measurement rig; family is AUTOEQ_DEFAULT")
        }
        return Preset(
            id = eq.id,
            productId = product.id,
            vendorName = vendorName,
            productName = product.name,
            author = author,
            details = details,
            subtype = product.subtype,
            formFactor = product.formFactor,
            eq = ImportedEq(bands, gain),
            targetFamily = family,
            warnings = warnings,
        )
    }

    private fun mapBand(band: JsonObject, index: Int, warnings: MutableList<Warning>): Band? {
        val typeName = band.string("type") ?: return null
        val freq = band.number("frequency") ?: return null
        val type = when (typeName) {
            "peak_dip" -> FilterType.PEAK
            "low_shelf" -> FilterType.LOW_SHELF
            "high_shelf" -> FilterType.HIGH_SHELF
            "low_pass" -> FilterType.LOW_PASS
            "high_pass" -> FilterType.HIGH_PASS
            "band_pass" -> FilterType.BAND_PASS
            "band_stop" -> FilterType.BAND_STOP
            else -> {
                warnings += Warning("UNKNOWN_TYPE", "Band $index type $typeName is not mapped")
                return null
            }
        }
        val slope = band.int("slope")
        val qIn = band.number("q")
        val q = when {
            type == FilterType.LOW_PASS || type == FilterType.HIGH_PASS -> {
                when {
                    slope != null && slope != 12 -> {
                        warnings += Warning("UNSUPPORTED_SLOPE", "Band $index slope $slope is not mapped to a single Q")
                        return null
                    }
                    slope == 12 || (slope == null && qIn == null) -> BUTTERWORTH_Q
                    qIn != null -> qIn
                    else -> BUTTERWORTH_Q
                }
            }
            qIn != null -> qIn
            else -> {
                warnings += Warning("MISSING_Q", "Band $index has no Q")
                return null
            }
        }
        if (slope != null && slope !in SCHEMA_SLOPES) {
            warnings += Warning("UNSUPPORTED_SLOPE", "Band $index slope $slope is outside the OPRA schema")
        }
        val gain = if (type.isPass) 0.0 else (band.number("gain_db") ?: 0.0)
        if (freq < 20.0) {
            warnings += Warning("SUB_20HZ", "Band $index frequency $freq Hz is below 20 Hz and is left for DeviceFit")
        }
        return Band("opra-$index", type, freq, gain, q, enabled = true)
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.number(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull
            ?: (this[key] as? JsonPrimitive)?.doubleOrNull?.toInt()
}
