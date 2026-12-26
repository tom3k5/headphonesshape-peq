package io.github.tom3k5.headphonesshapepeq.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

/** Detected format of a user-supplied offline frequency response or GraphicEQ file. */
enum class FrFileFormat {
    SQUIG_REW_CSV,
    GRAPHIC_EQ,
    ASR_CSV_LR,
    ASR_XLSX,
}

/** How the imported curve is interpreted when fitting PEQ filters for the connected DAC. */
enum class FrImportMode {
    /** Raw headphone frequency response (`Original`): equalized toward a target (`target - original`). */
    MEASUREMENT,
    /** Pre-computed EQ correction curve (e.g. `AutoEq GraphicEQ.txt`): fitted directly onto DAC PEQ bands. */
    CORRECTION,
}

/** User-declared measurement rig for an imported FR curve (required so coupler targets are never silently mixed). */
enum class FrMeasurementRig {
    UNSPECIFIED,
    GRAS_45CA,
    IEC_711,
    BK_5128,
    OTHER,
}

/** Left/Right channel mismatch summary across the audible 100 Hz – 6 kHz band. */
data class ChannelImbalance(
    val maxDiffDb: Double,
    val rmsDiffDb: Double,
    val peakFreqHz: Double,
) {
    /** True when channel mismatch is large enough to warn the listener before averaging L/R. */
    val significant: Boolean get() = maxDiffDb >= IMBALANCE_WARN_DB

    companion object {
        const val IMBALANCE_WARN_DB: Double = 3.0
    }
}

/** Parsed offline FR / GraphicEQ curve ready for preview and DAC-bounded PEQ fitting. */
data class ParsedFrCurve(
    val format: FrFileFormat,
    val defaultMode: FrImportMode,
    val points: List<Pair<Double, Double>>,
    val leftPoints: List<Pair<Double, Double>>? = null,
    val rightPoints: List<Pair<Double, Double>>? = null,
    val imbalance: ChannelImbalance? = null,
    val suggestedName: String? = null,
) {
    val hasStereoChannels: Boolean get() = leftPoints != null && rightPoints != null
    val minFreqHz: Double get() = points.first().first
    val maxFreqHz: Double get() = points.last().first
}

/**
 * 100% offline parser for user-supplied headphone frequency response measurements and GraphicEQ files:
 * - `squig.link` / REW CSV / TSV / whitespace-delimited (`Hz, dB`, optional phase column ignored)
 * - `AutoEq GraphicEQ.txt` (imported as EQ correction or raw curve)
 * - ASR CSV L/R (`Hz, dBSPL` 2-col, 3-col `Freq, L, R`, or 4-col APx555 `Freq_L, L, Freq_R, R`)
 * - Legacy ASR `.xlsx` spreadsheets (pure-Kotlin ZIP + XML reader, zero third-party deps, zero bundled data)
 */
object FrMeasurementImport {
    const val MAX_FILE_BYTES: Int = 4 * 1024 * 1024
    private const val MAX_XML_ENTRY_BYTES: Int = 4 * 1024 * 1024
    private const val MAX_TOTAL_UNZIP_BYTES: Int = 8 * 1024 * 1024
    private const val MAX_ROWS: Int = 60_000

    private val IMBALANCE_FREQS: DoubleArray by lazy { Dsp.logFreqs(128, 100.0, 6_000.0) }
    private val CELL_REF_COL = Regex("""^([A-Za-z]+)""")

    fun parse(bytes: ByteArray, fileName: String? = null): ParsedFrCurve {
        require(bytes.isNotEmpty()) { "Empty file" }
        require(bytes.size <= MAX_FILE_BYTES) { "File exceeds 4 MB limit" }
        val suggested = nameFromFile(fileName)
        val isZip = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()
        if (isZip || fileName?.endsWith(".xlsx", ignoreCase = true) == true) {
            return parseXlsx(bytes, suggested)
        }
        return parseText(decodeText(bytes), suggested)
    }

    fun parseText(text: String, suggestedName: String? = null): ParsedFrCurve {
        require(text.length <= MAX_FILE_BYTES) { "File exceeds 4 MB limit" }
        val clean = text.removePrefix("\uFEFF")
        val graphicLine = clean.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("GraphicEQ:", ignoreCase = true) }
        if (graphicLine != null) {
            val pts = deduplicateSorted(AutoEqTargets.parseGraphicEq(graphicLine))
            require(pts.size >= 2) { "GraphicEQ file has fewer than 2 valid points" }
            return ParsedFrCurve(
                format = FrFileFormat.GRAPHIC_EQ,
                defaultMode = FrImportMode.CORRECTION,
                points = pts,
                suggestedName = suggestedName,
            )
        }
        val rows = ArrayList<List<String>>(512)
        for (rawLine in clean.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("*") || line.startsWith("#")) {
                // Keep REW column header hint lines like "* Freq(Hz) SPL(dB) Phase(deg)" for phase detection
                val body = line.trimStart('*', '#', ' ', '\t')
                if (body.contains("freq", ignoreCase = true) || body.contains("phase", ignoreCase = true) ||
                    body.contains("left", ignoreCase = true) || body.contains("right", ignoreCase = true)
                ) {
                    rows += splitDelimitedLine(body)
                }
                continue
            }
            if (rows.size >= MAX_ROWS) break
            rows += splitDelimitedLine(line)
        }
        return parseTableRows(rows, isXlsx = false, suggestedName = suggestedName)
    }

    fun parseXlsx(bytes: ByteArray, suggestedName: String? = null): ParsedFrCurve {
        var sharedStringsXml: String? = null
        var workbookXml: String? = null
        var relsXml: String? = null
        val sheets = LinkedHashMap<String, String>()
        var totalBytes = 0L

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val name = entry.name.replace('\\', '/').trimStart('/')
                val lower = name.lowercase()
                val wanted = lower == "xl/sharedstrings.xml" ||
                    lower == "xl/workbook.xml" ||
                    lower == "xl/_rels/workbook.xml.rels" ||
                    (lower.startsWith("xl/worksheets/sheet") && lower.endsWith(".xml"))
                if (wanted && !entry.isDirectory) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = zis.read(buf)
                        if (n < 0) break
                        totalBytes += n
                        require(out.size() + n <= MAX_XML_ENTRY_BYTES && totalBytes <= MAX_TOTAL_UNZIP_BYTES) {
                            "XLSX spreadsheet is too large"
                        }
                        out.write(buf, 0, n)
                    }
                    val xml = out.toString(Charsets.UTF_8.name())
                    when {
                        lower == "xl/sharedstrings.xml" -> sharedStringsXml = xml
                        lower == "xl/workbook.xml" -> workbookXml = xml
                        lower == "xl/_rels/workbook.xml.rels" -> relsXml = xml
                        else -> sheets[lower] = xml
                    }
                }
                zis.closeEntry()
            }
        }
        require(sheets.isNotEmpty()) { "No worksheet found in XLSX file" }
        val targetSheetKey = resolveFirstSheetPath(workbookXml, relsXml)
            ?.takeIf { it in sheets }
            ?: sheets.keys.sorted().first()
        val sharedStrings = sharedStringsXml?.let(::parseSharedStrings).orEmpty()
        val rows = parseWorksheetRows(sheets.getValue(targetSheetKey), sharedStrings)
        return parseTableRows(rows, isXlsx = true, suggestedName = suggestedName)
    }

    /**
     * Fits [curve] onto [deviceTarget]'s hardware PEQ capabilities using the existing AutoEQ / catalog solver.
     * In [FrImportMode.MEASUREMENT] mode, aligns both [curve] and [targetCurve] (or Flat 0 dB when null)
     * across 300 Hz – 2 kHz and runs dip-protected, treble-smoothed fitting (`AEQ-8`–`AEQ-20`).
     * In [FrImportMode.CORRECTION] mode, fits [curve] directly as a desired EQ response.
     */
    fun fitToTarget(
        curve: ParsedFrCurve,
        mode: FrImportMode,
        deviceTarget: DeviceTarget,
        targetCurve: ParsedFrCurve? = null,
    ): AutoEqTargets.RetargetResult? {
        val grid = AutoEqTargets.TARGET_GRID
        val evaluated = AutoEqTargets.evaluateTargetOnGrid(curve.points, bassGainDb = 0.0, grid = grid)
        return when (mode) {
            FrImportMode.CORRECTION -> AutoEqTargets.fitCorrectionCurve(evaluated, deviceTarget)
            FrImportMode.MEASUREMENT -> {
                val origAligned = AutoEqTargets.alignToMidrangeZero(grid, evaluated)
                val targetAligned = if (targetCurve != null) {
                    AutoEqTargets.evaluateCurveMidrangeAligned(targetCurve.points, bassGainDb = 0.0, grid = grid)
                } else {
                    DoubleArray(AutoEqTargets.GRID_POINTS) { 0.0 }
                }
                val rawDesired = DoubleArray(AutoEqTargets.GRID_POINTS) { i -> targetAligned[i] - origAligned[i] }
                AutoEqTargets.fitMeasurementCurve(rawDesired, deviceTarget)
            }
        }
    }

    private fun parseTableRows(
        rows: List<List<String>>,
        isXlsx: Boolean,
        suggestedName: String?,
    ): ParsedFrCurve {
        val headerRows = ArrayList<List<String>>(4)
        val numericRows = ArrayList<DoubleArray>(512)
        for (row in rows) {
            if (row.isEmpty()) continue
            val nums = row.map(::parseNumberOrNaN)
            val validCount = nums.count { it.isFinite() }
            if (validCount >= 2 && nums[0].isFinite() && nums[0] > 0.0) {
                numericRows += DoubleArray(nums.size) { nums[it] }
            } else if (numericRows.isEmpty() && headerRows.size < 6) {
                headerRows += row
            }
        }
        require(numericRows.size >= 2) { "No frequency response data found" }

        // Check 4-column APx555 / ASR dual-trace layout: (Freq_L, Level_L, Freq_R, Level_R)
        val fourColPairs = numericRows.count { r ->
            r.size >= 4 && r[0].isFinite() && r[1].isFinite() && r[2].isFinite() && r[3].isFinite() &&
                r[0] in 5.0..50_000.0 && r[2] in 5.0..50_000.0 &&
                abs(r[1]) <= 200.0 && abs(r[3]) <= 200.0
        }
        if (fourColPairs >= numericRows.size / 2 && fourColPairs >= 2) {
            val leftRaw = ArrayList<Pair<Double, Double>>(numericRows.size)
            val rightRaw = ArrayList<Pair<Double, Double>>(numericRows.size)
            for (r in numericRows) {
                if (r.size >= 2 && r[0].isFinite() && r[1].isFinite() && r[0] > 0.0) leftRaw += r[0] to r[1]
                if (r.size >= 4 && r[2].isFinite() && r[3].isFinite() && r[2] > 0.0) rightRaw += r[2] to r[3]
            }
            val left = deduplicateSorted(leftRaw)
            val right = deduplicateSorted(rightRaw)
            if (left.size >= 2 && right.size >= 2 && isLikelyDualFreqColumns(left, right)) {
                return buildStereoCurve(
                    format = if (isXlsx) FrFileFormat.ASR_XLSX else FrFileFormat.ASR_CSV_LR,
                    left = left,
                    right = right,
                    suggestedName = suggestedName,
                )
            }
        }

        // Check 3-column layout: (Freq, Left, Right) vs REW (Freq, SPL, Phase)
        val threeColCount = numericRows.count { r ->
            r.size >= 3 && r[0].isFinite() && r[1].isFinite() && r[2].isFinite() && r[0] > 0.0
        }
        val headerSuggestsPhase = headerMentionsColumn(headerRows, 2, "phase", "deg", "°")
        val headerSuggestsStereo = headerMentionsStereo(headerRows)
        if (threeColCount >= numericRows.size / 2 && threeColCount >= 2 && !headerSuggestsPhase) {
            val leftRaw = ArrayList<Pair<Double, Double>>(numericRows.size)
            val rightRaw = ArrayList<Pair<Double, Double>>(numericRows.size)
            for (r in numericRows) {
                if (r.size >= 3 && r[0].isFinite() && r[1].isFinite() && r[2].isFinite() && r[0] > 0.0) {
                    leftRaw += r[0] to r[1]
                    rightRaw += r[0] to r[2]
                }
            }
            val left = deduplicateSorted(leftRaw)
            val right = deduplicateSorted(rightRaw)
            if (left.size >= 2 && right.size >= 2 && (headerSuggestsStereo || looksLikeStereoChannels(left, right))) {
                return buildStereoCurve(
                    format = if (isXlsx) FrFileFormat.ASR_XLSX else FrFileFormat.ASR_CSV_LR,
                    left = left,
                    right = right,
                    suggestedName = suggestedName,
                )
            }
        }

        // Single-channel 2-column (or 3-col REW with phase ignored): (Freq, dB)
        val monoRaw = ArrayList<Pair<Double, Double>>(numericRows.size)
        for (r in numericRows) {
            if (r.size >= 2 && r[0].isFinite() && r[1].isFinite() && r[0] > 0.0 && abs(r[1]) <= 300.0) {
                monoRaw += r[0] to r[1]
            }
        }
        val mono = deduplicateSorted(monoRaw)
        require(mono.size >= 2) { "File contains fewer than 2 valid frequency points" }
        return ParsedFrCurve(
            format = if (isXlsx) FrFileFormat.ASR_XLSX else FrFileFormat.SQUIG_REW_CSV,
            defaultMode = FrImportMode.MEASUREMENT,
            points = mono,
            suggestedName = suggestedName,
        )
    }

    private fun buildStereoCurve(
        format: FrFileFormat,
        left: List<Pair<Double, Double>>,
        right: List<Pair<Double, Double>>,
        suggestedName: String?,
    ): ParsedFrCurve {
        val freqs = (left.asSequence().map { it.first } + right.asSequence().map { it.first })
            .sorted()
            .distinct()
            .toList()
        val averaged = freqs.map { f ->
            val l = interpolateLog(left, f)
            val r = interpolateLog(right, f)
            f to ((l + r) * 0.5)
        }
        val imbalance = computeImbalance(left, right)
        return ParsedFrCurve(
            format = format,
            defaultMode = FrImportMode.MEASUREMENT,
            points = averaged,
            leftPoints = left,
            rightPoints = right,
            imbalance = imbalance,
            suggestedName = suggestedName,
        )
    }

    private fun computeImbalance(
        left: List<Pair<Double, Double>>,
        right: List<Pair<Double, Double>>,
    ): ChannelImbalance {
        var maxDiff = 0.0
        var peakFreq = 1000.0
        var sqSum = 0.0
        for (f in IMBALANCE_FREQS) {
            val diff = abs(interpolateLog(left, f) - interpolateLog(right, f))
            sqSum += diff * diff
            if (diff > maxDiff) {
                maxDiff = diff
                peakFreq = f
            }
        }
        return ChannelImbalance(
            maxDiffDb = maxDiff,
            rmsDiffDb = sqrt(sqSum / IMBALANCE_FREQS.size),
            peakFreqHz = peakFreq,
        )
    }

    private fun isLikelyDualFreqColumns(
        left: List<Pair<Double, Double>>,
        right: List<Pair<Double, Double>>,
    ): Boolean {
        val leftSpan = left.last().first / left.first().first.coerceAtLeast(1e-6)
        val rightSpan = right.last().first / right.first().first.coerceAtLeast(1e-6)
        return leftSpan >= 5.0 && rightSpan >= 5.0
    }

    private fun looksLikeStereoChannels(
        left: List<Pair<Double, Double>>,
        right: List<Pair<Double, Double>>,
    ): Boolean {
        // Distinguish L/R SPL (tracks closely, typically within ~15 dB median diff) from REW Phase (-180..180 deg)
        val diffs = DoubleArray(left.size) { i -> abs(left[i].second - right[i].second) }.apply { sort() }
        val medianDiff = diffs[diffs.size / 2]
        // Also reject phase wrap jumps (> 180 deg step between adjacent points)
        var wrapJumps = 0
        for (i in 1 until right.size) {
            if (abs(right[i].second - right[i - 1].second) > 150.0) wrapJumps++
        }
        return medianDiff <= 15.0 && wrapJumps == 0
    }

    private fun headerMentionsColumn(headers: List<List<String>>, colIndex: Int, vararg tokens: String): Boolean =
        headers.any { row ->
            val cell = row.getOrNull(colIndex)?.lowercase().orEmpty()
            tokens.any { it in cell }
        }

    private fun headerMentionsStereo(headers: List<List<String>>): Boolean =
        headers.any { row ->
            val c1 = row.getOrNull(1)?.lowercase().orEmpty()
            val c2 = row.getOrNull(2)?.lowercase().orEmpty()
            val hasLeft = "left" in c1 || c1 == "l" || "ch1" in c1 || "ch 1" in c1 || "(l)" in c1 || "dbspl" in c1
            val hasRight = "right" in c2 || c2 == "r" || "ch2" in c2 || "ch 2" in c2 || "(r)" in c2 || "dbspl" in c2
            hasLeft && hasRight
        }

    private fun splitDelimitedLine(line: String): List<String> = when {
        '\t' in line -> line.split('\t').map(String::trim)
        ';' in line -> line.split(';').map(String::trim)
        ',' in line -> splitCsvRow(line)
        else -> line.trim().split(Regex("\\s+"))
    }

    private fun splitCsvRow(line: String): List<String> {
        val out = ArrayList<String>(4)
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out += cur.toString().trim()
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
        }
        out += cur.toString().trim()
        return out
    }

    private fun parseNumberOrNaN(raw: String): Double {
        val s = raw.trim().trim('"')
        if (s.isEmpty()) return Double.NaN
        s.toDoubleOrNull()?.let { return it }
        // Support European decimal comma when no dot is present (e.g. from semicolon/tab CSV)
        if (',' in s && '.' !in s) {
            s.replace(',', '.').toDoubleOrNull()?.let { return it }
        }
        return Double.NaN
    }

    private fun deduplicateSorted(points: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
        if (points.isEmpty()) return emptyList()
        val sorted = points.sortedBy { it.first }
        val out = ArrayList<Pair<Double, Double>>(sorted.size)
        var i = 0
        while (i < sorted.size) {
            val f = sorted[i].first
            var sum = sorted[i].second
            var count = 1
            var j = i + 1
            while (j < sorted.size && abs(sorted[j].first - f) <= f * 1e-7) {
                sum += sorted[j].second
                count++
                j++
            }
            out += f to (sum / count)
            i = j
        }
        return out
    }

    private fun interpolateLog(points: List<Pair<Double, Double>>, f: Double): Double {
        if (f <= points.first().first) return points.first().second
        if (f >= points.last().first) return points.last().second
        val lnF = ln(f)
        var lo = 0
        var hi = points.lastIndex
        while (hi - lo > 1) {
            val mid = (lo + hi) ushr 1
            if (points[mid].first <= f) lo = mid else hi = mid
        }
        val (f0, y0) = points[lo]
        val (f1, y1) = points[hi]
        if (f1 <= f0) return y0
        val t = (lnF - ln(f0)) / (ln(f1) - ln(f0))
        return y0 + t * (y1 - y0)
    }

    private fun decodeText(bytes: ByteArray): String {
        fun starts(vararg b: Int) = bytes.size >= b.size && b.indices.all { bytes[it] == b[it].toByte() }
        return when {
            starts(0xFF, 0xFE) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            starts(0xFE, 0xFF) -> String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
            else -> String(bytes, Charsets.UTF_8)
        }
    }

    private fun nameFromFile(fileName: String?): String? {
        if (fileName.isNullOrBlank()) return null
        val cleaned = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("""\.(csv|txt|xlsx|tsv)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(GraphicEQ|Filters|FR|Measurement)$""", RegexOption.IGNORE_CASE), "")
            .replace('_', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned.takeIf { it.isNotEmpty() }?.take(36)
    }

    // ---- Minimal XXE-free OOXML (.xlsx) reader -----------------------------------------------------

    private fun resolveFirstSheetPath(workbookXml: String?, relsXml: String?): String? {
        if (workbookXml == null || relsXml == null) return null
        val sheetTag = Regex("""<(?:\w+:)?sheet\b[^>]*>""").find(workbookXml)?.value ?: return null
        val relId = xmlAttr(sheetTag, "r:id") ?: xmlAttr(sheetTag, "id") ?: return null
        val relRegex = Regex("""<(?:\w+:)?Relationship\b[^>]*>""")
        for (m in relRegex.findAll(relsXml)) {
            if (xmlAttr(m.value, "Id") == relId) {
                val target = xmlAttr(m.value, "Target")?.replace('\\', '/')?.trimStart('/') ?: continue
                return (if (target.startsWith("xl/", ignoreCase = true)) target else "xl/$target").lowercase()
            }
        }
        return null
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val out = ArrayList<String>(64)
        val siRegex = Regex("""<(?:\w+:)?si\b[^>]*>(.*?)</(?:\w+:)?si>""", RegexOption.DOT_MATCHES_ALL)
        val tRegex = Regex("""<(?:\w+:)?t\b[^>]*>(.*?)</(?:\w+:)?t>""", RegexOption.DOT_MATCHES_ALL)
        for (si in siRegex.findAll(xml)) {
            val sb = StringBuilder()
            for (t in tRegex.findAll(si.groupValues[1])) {
                sb.append(unescapeXml(t.groupValues[1]))
            }
            out += sb.toString()
        }
        return out
    }

    private fun parseWorksheetRows(xml: String, sharedStrings: List<String>): List<List<String>> {
        val rows = ArrayList<List<String>>(512)
        val rowRegex = Regex("""<(?:\w+:)?row\b[^>]*>(.*?)</(?:\w+:)?row>""", RegexOption.DOT_MATCHES_ALL)
        val cellRegex = Regex("""<(?:\w+:)?c\b([^>]*)(?:/>|>(.*?)</(?:\w+:)?c>)""", RegexOption.DOT_MATCHES_ALL)
        val vRegex = Regex("""<(?:\w+:)?v\b[^>]*>(.*?)</(?:\w+:)?v>""", RegexOption.DOT_MATCHES_ALL)
        val tRegex = Regex("""<(?:\w+:)?t\b[^>]*>(.*?)</(?:\w+:)?t>""", RegexOption.DOT_MATCHES_ALL)

        for (rowMatch in rowRegex.findAll(xml)) {
            if (rows.size >= MAX_ROWS) break
            val cells = ArrayList<String>(6)
            var nextCol = 0
            for (cellMatch in cellRegex.findAll(rowMatch.groupValues[1])) {
                val attrs = cellMatch.groupValues[1]
                val body = cellMatch.groupValues[2]
                val ref = xmlAttr(attrs, "r")
                val colIdx = ref?.let(::columnIndexFromRef) ?: nextCol
                if (colIdx < 0 || colIdx > 64) continue
                while (cells.size < colIdx) cells += ""
                val cellType = xmlAttr(attrs, "t")
                val value = when (cellType) {
                    "s" -> {
                        val idx = vRegex.find(body)?.groupValues?.get(1)?.trim()?.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    "inlineStr" -> buildString {
                        for (t in tRegex.findAll(body)) append(unescapeXml(t.groupValues[1]))
                    }
                    "str", "e", "b" -> vRegex.find(body)?.groupValues?.get(1)?.let(::unescapeXml).orEmpty()
                    else -> vRegex.find(body)?.groupValues?.get(1)?.trim().orEmpty()
                }
                if (colIdx < cells.size) cells[colIdx] = value else cells += value
                nextCol = colIdx + 1
            }
            if (cells.any { it.isNotBlank() }) rows += cells
        }
        return rows
    }

    private fun columnIndexFromRef(ref: String): Int {
        val letters = CELL_REF_COL.find(ref)?.groupValues?.get(1)?.uppercase() ?: return -1
        var col = 0
        for (ch in letters) {
            col = col * 26 + (ch - 'A' + 1)
        }
        return col - 1
    }

    private fun xmlAttr(attrs: String, name: String): String? {
        val m = Regex("""\b${Regex.escape(name)}\s*=\s*"([^"]*)"""").find(attrs)
            ?: Regex("""\b${Regex.escape(name)}\s*=\s*'([^']*)'""").find(attrs)
        return m?.groupValues?.get(1)
    }

    private fun unescapeXml(s: String): String {
        if ('&' !in s) return s
        return s.replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
    }
}
