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
            a.startsWith("Rtings", ignoreCase = true) && "harman" in d -> TargetFamily.HARMAN
            a.startsWith("Rtings", ignoreCase = true) && "rtings" in d -> TargetFamily.RTINGS
            a.startsWith("Rtings", ignoreCase = true) -> TargetFamily.OTHER
            a.equals("AutoEQ", ignoreCase = true) -> TargetFamily.AUTOEQ_DEFAULT
            else -> TargetFamily.OTHER
        }
    }

    fun mismatchWarnings(source: Preset, target: Preset): List<Warning> {
        val out = ArrayList<Warning>()
        if (source.id == target.id) return out
        if (source.targetFamily != target.targetFamily) {
            out += Warning("TARGET_FAMILY", "A and B use different target families; ΔT is not applied")
        }
        val sourceTarget = targetLabel(source)
        val targetTarget = targetLabel(target)
        if (sourceTarget == null || targetTarget == null) {
            out += Warning("TARGET_UNKNOWN", "The target curves are not identified in both presets")
        } else if (sourceTarget != targetTarget) {
            out += Warning("TARGET_LABEL", "The target labels differ")
        }
        val sourceMeasurement = measurementSource(source)
        val targetMeasurement = measurementSource(target)
        if (sourceMeasurement == null || targetMeasurement == null) {
            out += Warning("MEASUREMENT_UNKNOWN", "The measurement source is unknown for one or both presets")
        } else if (sourceMeasurement != targetMeasurement) {
            out += Warning("MEASUREMENT_SOURCE", "The measurement sources differ")
        }
        out += Warning("RIG_UNKNOWN", "A common measurement rig and target revision must be confirmed")
        if (source.formFactor != target.formFactor) {
            out += Warning("SUBTYPE", "A and B have different form factors")
        }
        if (source.eq.bands.size < 7) out += Warning("FEWER_THAN_7", "Source preset has fewer than 7 bands")
        if (target.eq.bands.size < 7) out += Warning("FEWER_THAN_7", "Target preset has fewer than 7 bands")
        return out
    }

    /** Labels are useful for ranking, but do not establish an identical rig or target revision. */
    fun measurementSource(preset: Preset): String? =
        Regex("""^measured by\s+(.+)$""", RegexOption.IGNORE_CASE)
            .find(preset.details.trim())?.groupValues?.get(1)?.trim()?.lowercase()
            ?: Regex("""^based on\s+(.+?)\s+measurement\b""", RegexOption.IGNORE_CASE)
                .find(preset.details.trim())?.groupValues?.get(1)?.trim()?.lowercase()
            ?: "oratory1990".takeIf { preset.author.equals("oratory1990", ignoreCase = true) }
            ?: "rtings".takeIf { preset.author.equals("Rtings/AutoEQ", ignoreCase = true) }

    fun targetLabel(preset: Preset): String? {
        val label = preset.details.substringBefore(" • ").trim().lowercase()
        return label.takeIf {
            it.contains("target") || it.startsWith("hrtf_")
        }
    }

    /** Prefer matching metadata when browsing candidates. Unknown labels never count as a match. */
    fun pairRank(source: Preset, candidate: Preset): Int {
        val sameSource = measurementSource(source)?.let { it == measurementSource(candidate) } == true
        val sameTarget = targetLabel(source)?.let { it == targetLabel(candidate) } == true
        return (if (sameSource) 0 else 4) + (if (sameTarget) 0 else 2) +
            (if (source.formFactor != null && source.formFactor == candidate.formFactor) 0 else 1)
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
    const val REPOSITORY_URI = "https://github.com/opra-project/OPRA"

    fun targetId(eqId: String): String = TARGET_PREFIX + eqId

    fun eqIdFromTarget(targetId: String?): String? =
        targetId?.takeIf { it.startsWith(TARGET_PREFIX) }?.removePrefix(TARGET_PREFIX)?.takeIf { it.isNotBlank() }

    fun attributionLines(preset: Preset? = null, includeRepositoryUri: Boolean = true): List<String> = buildList {
        add("# OPRA (Open Profiles for Revealing Audio), CC BY-SA 4.0")
        add("# License: $LICENSE_URI")
        if (includeRepositoryUri) add("# Source: $REPOSITORY_URI")
        add("# Catalog mirror: $CATALOG_PAGE")
        add("# Catalog snapshot was gzip-compressed for distribution.")
        add("# Adapted in HeadphonesShape PEQ. OPRA data remains available under CC BY-SA 4.0.")
        if (preset != null) {
            add("# Preset: ${preset.id}")
            add("# Author: ${preset.author}")
            if (preset.details.isNotBlank()) add("# Details: ${preset.details}")
        }
    }

    /** Preserve the source of each input, including a simulation's second preset and a retarget. */
    fun attributionLines(
        profile: Profile,
        catalog: Catalog? = null,
        includeRepositoryUri: Boolean = true,
    ): List<String> {
        val inputs = listOfNotNull(profile.headphone, profile.simulatedModel)
            .filter { it.opraEqId != null || "::" in it.relativeDir }
        val targetId = eqIdFromTarget(profile.targetId)
        if (inputs.isEmpty() && targetId == null && profile.simulationTargetDelta == null) return emptyList()
        return buildList {
            addAll(attributionLines(includeRepositoryUri = includeRepositoryUri))
            for (input in inputs.distinctBy { it.opraEqId ?: it.relativeDir }) {
                val id = input.opraEqId ?: input.relativeDir
                val preset = catalog?.preset(id)
                add("# Preset: $id")
                add("# Author: ${preset?.author ?: input.source}")
                (preset?.details ?: input.details ?: input.rig)?.takeIf { it.isNotBlank() }?.let {
                    add("# Details: $it")
                }
            }
            if (targetId != null && inputs.none { (it.opraEqId ?: it.relativeDir) == targetId }) {
                val preset = catalog?.preset(targetId)
                add("# Target preset: $targetId")
                preset?.let {
                    add("# Target author: ${it.author}")
                    if (it.details.isNotBlank()) add("# Target details: ${it.details}")
                }
            }
            profile.simulationTargetDelta?.attribution?.takeIf { it.isNotBlank() }?.let {
                add("# User-supplied target curves: ${it.replace('\n', ' ').replace('\r', ' ')}")
            }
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
        val rmsErrorDb: Double? = null,
        val rmsAbove10kDb: Double? = null,
        val refitted: Boolean = false,
    ) {
        val refused: Boolean get() = issues.isNotEmpty()
    }

    /**
     * Converts OPRA shelves authored in [ShelfForm.Q] into [targetForm] using the exact RBJ Q <-> S identity.
     * When [targetForm] is [ShelfForm.SLOPE] (e.g. MOONDROP Position, CrinEar Protocol Micro, Echo-A, DUSK-SP),
     * Q = 0.7071 maps to S = 1.00 (preserving the exact biquad curve instead of playing a shallow S = 0.71 shelf).
     * Rounds safely so the converted slope never crosses the negative-radicand ceiling.
     */
    fun convertShelvesFromQ(eq: ImportedEq, targetForm: ShelfForm): ImportedEq {
        if (targetForm == ShelfForm.Q) return eq
        val converted = eq.bands.map { b ->
            if (!b.enabled || !b.type.isShelf) b
            else {
                val slope = Dsp.shelfQToSlope(b.q, b.gainDb)
                if (slope != null) {
                    var qOut = Math.round(slope * 100.0) / 100.0
                    if (Dsp.shelfSlopeToQ(qOut, b.gainDb) == null) {
                        qOut = kotlin.math.floor(slope * 100.0) / 100.0
                    }
                    if (qOut > 0.0 && Dsp.shelfSlopeToQ(qOut, b.gainDb) != null) b.copy(q = qOut) else b
                } else b
            }
        }
        return if (converted == eq.bands) eq else eq.copy(bands = converted)
    }

    /**
     * Catalog apply:
     * 1. Converts OPRA Q-form shelves into [target.shelfForm] (exact algebraic Q -> S for SLOPE DACs).
     * 2. Drops no-op 0 dB placeholder bands when over the DAC band count or outside device Q/freq bounds.
     * 3. Checks dual-rate (96 kHz + 48 kHz) headroom and runs [DeviceFit.forSend].
     * 4. If [DeviceFit.forSend] refuses (e.g. gain > ±10/12 dB, Q < 0.2, Q30 overflow, unsupported LOW_PASS),
     *    falls back to faithful curve refitting of the exact OPRA response within [target]'s hardware limits.
     * Simulation fits pass [catalogHeadroom] = false so bands stay in [target.shelfForm] with their fitted preamp.
     */
    fun fitForDevice(eq: ImportedEq, target: DeviceTarget, catalogHeadroom: Boolean): DeviceApply {
        val originalEnabledCount = eq.bands.count { it.enabled }
        val referenceDesired = if (catalogHeadroom && originalEnabledCount > 0) {
            runCatching { Dsp.responseDb(eq.bands, ShelfForm.Q, AutoEqTargets.EVALUATION_GRID) }.getOrNull()
        } else null
        val prepared = if (catalogHeadroom) {
            val cleanedBands = cleanNoOpCatalogBands(eq.bands, target)
            convertShelvesFromQ(eq.copy(bands = cleanedBands), target.shelfForm)
        } else eq
        val ready = if (catalogHeadroom) {
            if (target.walkplay == DeviceProtocol.EPZ_TP65) prepared.copy(preampDb = 0.0)
            else runCatching {
                applyCatalogPreset(prepared, target.shelfForm, target.preampStep, include48kHeadroom = true).eq
            }.getOrElse { prepared }
        } else prepared
        val profile = Profile(
            id = "opra",
            name = "opra",
            bands = ready.bands,
            preampDb = ready.preampDb,
            createdAt = 0L,
            updatedAt = 0L,
        )
        fun evalErrors(bands: List<Band>): Pair<Double?, Double?> {
            val ref = referenceDesired ?: return null to null
            val (_, rmsLo, rmsHi) = runCatching {
                AutoEqTargets.curveBandErrors(ref, bands, target.shelfForm, AutoEqTargets.EVALUATION_GRID)
            }.getOrNull() ?: return null to null
            return rmsLo to rmsHi
        }
        return when (val out = DeviceFit.forSend(target, profile)) {
            is DeviceFit.Out.AsIs, is DeviceFit.Out.EnabledOnly -> {
                val outEq = ImportedEq(out.profile.bands, out.profile.preampDb ?: ready.preampDb)
                DeviceApply(outEq, emptyList())
            }
            is DeviceFit.Out.Simplified -> {
                val simplified = ImportedEq(out.profile.bands, out.profile.preampDb ?: ready.preampDb)
                val safe = if (catalogHeadroom) {
                    if (target.walkplay == DeviceProtocol.EPZ_TP65) simplified.copy(preampDb = 0.0)
                    else applyCatalogPreset(simplified, target.shelfForm, target.preampStep, include48kHeadroom = true).eq
                } else simplified
                val (rmsLo, rmsHi) = evalErrors(safe.bands)
                DeviceApply(
                    safe,
                    emptyList(),
                    simplifiedFrom = originalEnabledCount,
                    simplifiedTo = safe.bands.size,
                    rmsErrorDb = rmsLo,
                    rmsAbove10kDb = rmsHi,
                )
            }
            is DeviceFit.Out.Refused -> {
                if (catalogHeadroom && originalEnabledCount > 0) {
                    val targetCurve = runCatching { Dsp.responseDb(eq.bands, ShelfForm.Q, AutoEqTargets.TARGET_GRID) }.getOrNull()
                    val refitted = targetCurve?.let { raw ->
                        AutoEqTargets.fitCatalogCurveForTarget(raw, prepared.bands, target)
                    }
                    if (refitted != null) {
                        val safeEq = when {
                            target.walkplay == DeviceProtocol.EPZ_TP65 -> refitted.eq.copy(preampDb = 0.0)
                            target.hasPreamp -> refitted.eq
                            else -> applyCatalogPreset(refitted.eq, target.shelfForm, target.preampStep, include48kHeadroom = true).eq
                        }
                        val (rmsLo, rmsHi) = evalErrors(safeEq.bands)
                        return DeviceApply(
                            safeEq,
                            emptyList(),
                            simplifiedFrom = if (safeEq.bands.size < originalEnabledCount) originalEnabledCount else null,
                            simplifiedTo = if (safeEq.bands.size < originalEnabledCount) safeEq.bands.size else null,
                            rmsErrorDb = rmsLo ?: refitted.rmsErrorDb,
                            rmsAbove10kDb = rmsHi ?: refitted.rmsAbove10kDb,
                            refitted = true,
                        )
                    }
                }
                DeviceApply(ready, out.issues)
            }
        }
    }

    private fun cleanNoOpCatalogBands(bands: List<Band>, target: DeviceTarget): List<Band> {
        val caps = target.caps
        val withoutBrokenNoOps = bands.filterNot { b ->
            ApoText.doesNothing(b) && (
                b.type !in caps.types ||
                    b.freqHz !in caps.freqMinHz..caps.freqMaxHz ||
                    !caps.acceptsQ(b.type, b.q)
                )
        }.ifEmpty { bands.take(1) }
        val (trimmed, _) = ApoText.dropEmptyToFit(withoutBrokenNoOps, caps.bands)
        return trimmed.ifEmpty { bands.take(1) }
    }

    fun applyCatalogPreset(
        eq: ImportedEq,
        form: ShelfForm,
        stepDb: Double = 0.1,
        include48kHeadroom: Boolean = false,
    ): CatalogApply {
        val catalogGain = eq.preampDb ?: 0.0
        val maxResponse = if (include48kHeadroom) Preamp.maxDualRateResponseDb(eq.bands, form)
        else Preamp.maxResponseDb(eq.bands, form)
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
        val variantTokens = Regex("""\(([^)]+)\)""")
            .findAll(name)
            .flatMap { it.groupValues[1].lowercase().split(Regex("""[^a-z0-9]+""")) }
            .filter { it.length >= 2 }
            .toList()
        val baseKey = normalizeName(name.replace(Regex("""\s*\([^)]*\)"""), " "))

        fun rankAndPick(candidates: List<Preset>): Preset? {
            if (candidates.isEmpty()) return null
            val byVariant = if (variantTokens.isEmpty()) candidates
            else candidates.filter { p ->
                val hay = "${p.productName} ${p.details}".lowercase()
                variantTokens.all { tok -> tok in hay }
            }.ifEmpty { candidates }
            val bySource = byVariant.filter { sourceMatches(it, src, details) }.ifEmpty { byVariant }
            if (bySource.size == 1) return bySource[0]
            bySource.firstOrNull { details != null && details.equals(it.details, ignoreCase = true) }?.let { return it }
            return bySource.firstOrNull()
        }

        collisionProductId(key)?.let { productId ->
            rankAndPick(catalog.presetsForProduct(productId))?.let { return it }
        }
        if (baseKey.isNotBlank() && baseKey != key) {
            collisionProductId(baseKey)?.let { productId ->
                rankAndPick(catalog.presetsForProduct(productId))?.let { return it }
            }
        }
        val exact = catalog.presets.filter { preset ->
            normalizeName(preset.productName) == key || normalizeName(preset.name) == key
        }
        if (exact.isNotEmpty()) {
            val exactSource = exact.filter { sourceMatches(it, src, details) }
            if (exactSource.isNotEmpty()) return exactSource.singleOrNull() ?: exactSource.firstOrNull()
        }
        if (baseKey.isNotBlank() && baseKey != key) {
            val baseMatches = catalog.presets.filter { preset ->
                normalizeName(preset.productName) == baseKey || normalizeName(preset.name) == baseKey
            }
            rankAndPick(baseMatches)?.let { return it }
        }
        if (exact.isNotEmpty()) return exact.firstOrNull()
        return null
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
