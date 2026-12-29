package io.github.tom3k5.headphonesshapepeq.core

/**
 * Index parser and search helper for the jaakkopasanen/AutoEq headphone measurement catalogue (`results/INDEX.md`).
 * Pure JVM so both `:app` and `:core` unit tests share the exact URL and search behaviour.
 *
 * Revision policy: runtime fetches deliberately track upstream [RUNTIME_REF] (`master`) so newly measured
 * headphone models become available without an app update (with on-disk caching for offline resilience),
 * while reproducible solver benchmarks remain pinned to [BENCHMARK_REVISION] (`7ae0f56`) via fixed test fixtures
 * in `android/core/src/test/resources/autoeq/`.
 */
object AutoEqCatalog {
    const val RUNTIME_REF = "master"
    const val BENCHMARK_REVISION = "7ae0f56"
    const val INDEX_URL = "https://raw.githubusercontent.com/jaakkopasanen/AutoEq/$RUNTIME_REF/results/INDEX.md"
    const val BASE_RESULTS_URL = "https://raw.githubusercontent.com/jaakkopasanen/AutoEq/$RUNTIME_REF/results/"
    const val REPO_URL = "https://github.com/jaakkopasanen/AutoEq"

    data class Entry(
        val name: String,
        val source: String,
        val rig: String?,
        val formFactor: String?,
        val relativeDir: String,
    ) {
        internal val nameLower: String = name.lowercase()
        internal val nameCompactLower: String = nameLower.replace(" ", "")
        internal val haystackLower: String = "$nameLower ${source.lowercase()} ${rig?.lowercase().orEmpty()} ${formFactor.orEmpty()}"
        internal val sourceRankValue: Int = sourceRank(source)

        val subtitle: String
            get() = listOfNotNull(source, rig, formFactor).joinToString(" · ")

        private fun entryFileUrl(suffix: String): String {
            val clean = relativeDir.trim('/').removePrefix("./")
            val folder = clean.substringAfterLast('/')
            return "$BASE_RESULTS_URL$clean/$folder$suffix"
        }

        val parametricEqUrl: String get() = entryFileUrl("%20ParametricEQ.txt")
        val graphicEqUrl: String get() = entryFileUrl("%20GraphicEQ.txt")
    }

    private val SOURCE_PRIORITY = listOf(
        "oratory1990",
        "crinacle",
        "HypetheSonics",
        "Super Review",
        "Rtings",
        "Innerfidelity",
    )

    private val LINE_REGEX = Regex("""^-\s+\[(.+?)]\((?:\./)?(.+?)\)\s+by\s+(.+)$""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val PARENS_REGEX = Regex("""\s*\([^)]*\)""")
    private val BRAND_PREFIX_REGEX = Regex(
        """^(?:""" +
            """Audio-Technica|Bowers\s*&\s*Wilkins|Bang\s*&\s*Olufsen|Dan\s+Clark\s+Audio|Dan\s+Clark|""" +
            """Campfire\s+Audio|Ultimate\s+Ears|Unique\s+Melody|Empire\s+Ears|Anker\s+Soundcore|""" +
            """Final\s+Audio|Meze\s+Audio|Kiwi\s+Ears|64\s+Audio|Tin\s+HiFi|SteelSeries|Beyerdynamic|""" +
            """Sennheiser|HarmonicDyne|SeeAudio|SoundMAGIC|Soundcore|Thieaudio|Letshuoer|Tanchjim|""" +
            """Truthear|Moondrop|Philips|Superlux|Etymotic|Westone|Audeze|HiFiMAN|Softears|NiceHCK|""" +
            """Tripowin|Simgot\s+Audio|Simgot|Kefine|Tangzu|Edifier|Logitech|Technics|Marshall|Samsung|OnePlus|""" +
            """Xiaomi|Huawei|Nothing|Raptgo|Mangird|Yanyin|Shuoer|Kinera|Celest|Binary|Razer|HyperX|""" +
            """Grado|Focal|Fostex|Sivga|Hidizs|BQEYZ|TinHifi|Final|Apple|Beats|Sony|Shure|Dunu|Meze|""" +
            """FiiO|SnowSky|Xenns|IKKO|BGVP|Dita|Koss|Bose|1MORE|AFUL|JBL|AKG|7Hz|TRN|KZ|CCA|QKZ|qdc|EPZ|JVC|ZMF|Denon""" +
        """)(?:\s+[x×]\s+[\w.-]+)?\s+(?=.+)""",
        RegexOption.IGNORE_CASE,
    )
    private val GENERIC_LEADING_BRAND_REGEX = Regex("""^[A-Za-z][A-Za-z0-9&.-]{1,18}\s+(.+)$""")
    private val GENERIC_MODIFIER_ONLY = setOf("pro", "max", "mini", "plus", "se", "ii", "iii", "iv", "v2")

    /** Parses `results/INDEX.md` lines of the form `- [Model](./source/form/Model) by author[ on rig]`. */
    fun parseIndex(markdown: String): List<Entry> {
        if (markdown.isBlank()) return emptyList()
        val out = ArrayList<Entry>(9000)
        for (raw in markdown.lineSequence()) {
            val line = raw.trim()
            if (!line.startsWith("- [")) continue
            val m = LINE_REGEX.matchEntire(line) ?: continue
            val name = m.groupValues[1].trim()
            val relDir = m.groupValues[2].trim().trimEnd('/')
            val byPart = m.groupValues[3].trim()
            if (name.isEmpty() || relDir.isEmpty() || byPart.isEmpty()) continue
            val onIdx = byPart.indexOf(" on ")
            val source = if (onIdx >= 0) byPart.substring(0, onIdx).trim() else byPart
            val rig = if (onIdx >= 0) byPart.substring(onIdx + 4).trim().ifEmpty { null } else null
            val formFactor = extractFormFactor(relDir)
            out += Entry(name = name, source = source, rig = rig, formFactor = formFactor, relativeDir = relDir)
        }
        return out
    }

    private fun extractFormFactor(relDir: String): String? {
        val parts = relDir.split('/')
        if (parts.size < 2) return null
        val parent = decodePercent(parts[parts.size - 2]).lowercase()
        return when {
            "in-ear" in parent -> "in-ear"
            "over-ear" in parent -> "over-ear"
            "on-ear" in parent -> "on-ear"
            "earbud" in parent -> "earbud"
            else -> null
        }
    }

    private fun decodePercent(s: String): String {
        if ('%' !in s) return s
        val out = java.io.ByteArrayOutputStream(s.length)
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '%' && i + 2 < s.length) {
                val hex = s.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    out.write(hex)
                    i += 3
                    continue
                }
            }
            out.writeBytes(ch.toString().toByteArray(Charsets.UTF_8))
            i++
        }
        return out.toString(Charsets.UTF_8)
    }

    /** Multi-token case-insensitive search ranked by name match quality and measurement source priority. */
    fun search(entries: List<Entry>, query: String, sourceFilter: String? = null, limit: Int = 80): List<Entry> {
        val filteredBySource = if (sourceFilter.isNullOrBlank()) entries else entries.filter { it.source.equals(sourceFilter, ignoreCase = true) }
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            return filteredBySource
                .sortedWith(compareBy<Entry>({ it.sourceRankValue }, { it.nameLower }))
                .take(limit)
        }
        val tokens = q.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        val compactQ = q.replace(" ", "")
        return filteredBySource
            .asSequence()
            .mapNotNull { entry ->
                val haystack = entry.haystackLower
                if (!tokens.all { it in haystack }) return@mapNotNull null
                val nameLow = entry.nameLower
                val nameHits = tokens.count { it in nameLow }
                val score = when {
                    nameLow == q -> 0
                    nameLow.startsWith(q) -> 1
                    entry.nameCompactLower == compactQ -> 2
                    nameHits == tokens.size -> 3
                    else -> 4
                }
                IndexedValue(score * 100 + entry.sourceRankValue, entry)
            }
            .sortedWith(compareBy<IndexedValue<Entry>>({ it.index }, { it.value.name.length }, { it.value.nameLower }))
            .take(limit)
            .map { it.value }
            .toList()
    }

    /**
     * Best-effort lookup of a catalog [Entry] from a legacy profile `subtitle` (e.g. `"Sennheiser HD 600 · oratory1990"`
     * or `"Simgot Audio EW300 · Harman IE 19"`), used when `Profile.headphone` is not yet stored on disk.
     */
    fun matchProfileSubtitle(entries: List<Entry>, subtitle: String): Entry? {
        val trimmed = subtitle.trim()
        if (trimmed.isEmpty() || entries.isEmpty()) return null
        val sepIdx = trimmed.indexOf(" · ")
        val head = (if (sepIdx >= 0) trimmed.substring(0, sepIdx) else trimmed).trim()
        val tail = if (sepIdx >= 0) trimmed.substring(sepIdx + 3).trim().ifEmpty { null } else null
        if (head.isEmpty()) return null

        val exactName = entries.filter { it.name.equals(head, ignoreCase = true) }
        if (exactName.isNotEmpty()) {
            if (tail != null) {
                exactName.firstOrNull { it.source.equals(tail, ignoreCase = true) }?.let { return it }
            }
            return exactName.minWithOrNull(compareBy<Entry>({ it.sourceRankValue }, { it.relativeDir.length }))
        }
        if (head.length >= 6) {
            val prefixMatches = entries.filter { it.name.startsWith(head, ignoreCase = true) }
            if (prefixMatches.isNotEmpty()) {
                return prefixMatches.minWithOrNull(compareBy<Entry>({ it.sourceRankValue }, { it.name.length }, { it.relativeDir.length }))
            }
        }
        return null
    }

    /** True when a profile name encodes a headphone-to-headphone simulation (`"Source -> Target"` or `"Source → Target"`). */
    fun hasSimulationArrow(profileName: String): Boolean =
        profileName.contains(" -> ") || profileName.contains('→')

    /**
     * Best-effort lookup of the simulated target headphone [Entry] from a legacy paired profile name
     * (e.g. `"Deva Pro -> EW300"` or `"ZSN Pro X → EW300 (silver)"`), used when `Profile.simulatedModel` is not stored on disk.
     */
    fun matchSimulatedModelName(entries: List<Entry>, profileName: String): Entry? {
        if (entries.isEmpty()) return null
        val arrowIdx = profileName.lastIndexOf(" -> ").takeIf { it >= 0 }
        val uniIdx = profileName.lastIndexOf('→').takeIf { it >= 0 }
        val rhs = when {
            arrowIdx != null && (uniIdx == null || arrowIdx > uniIdx) -> profileName.substring(arrowIdx + 4)
            uniIdx != null -> profileName.substring(uniIdx + 1)
            else -> return null
        }.trim()
        if (rhs.isEmpty()) return null

        val exact = entries.filter { entry ->
            entry.name.equals(rhs, ignoreCase = true) ||
                stripBrandPrefix(entry.name).equals(rhs, ignoreCase = true) ||
                extractModelName(entry.name).equals(rhs, ignoreCase = true)
        }
        if (exact.isNotEmpty()) {
            return exact.minWithOrNull(compareBy<Entry>({ it.sourceRankValue }, { it.name.length }, { it.relativeDir.length }))
        }
        val tokens = rhs.lowercase().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        return search(entries, rhs, limit = 5).firstOrNull { candidate ->
            tokens.all { tok -> tok in candidate.nameLower }
        }
    }

    private fun sourceRank(source: String): Int {
        val idx = SOURCE_PRIORITY.indexOfFirst { it.equals(source, ignoreCase = true) }
        return if (idx >= 0) idx else SOURCE_PRIORITY.size
    }

    private fun stripBrandPrefix(fullName: String): String {
        val base = fullName.replace(WHITESPACE_REGEX, " ").trim()
        val withoutBrand = BRAND_PREFIX_REGEX.replaceFirst(base, "").trim()
        return if (withoutBrand.length >= 2) withoutBrand else base
    }

    /** Extracts the concise headphone/IEM model name by stripping parenthetical notes and leading manufacturer prefixes. */
    fun extractModelName(fullName: String): String {
        val cleaned = fullName.replace(PARENS_REGEX, "").replace(WHITESPACE_REGEX, " ").trim()
        val base = cleaned.ifEmpty { fullName.trim() }
        val withoutBrand = BRAND_PREFIX_REGEX.replaceFirst(base, "").trim()
        return if (withoutBrand.length >= 2) withoutBrand else base
    }

    /** Shortens a model name to fit [maxLen], stripping brand prefixes first and keeping key trailing model tokens. */
    fun compactModelName(modelName: String, maxLen: Int): String {
        if (maxLen <= 0) return ""
        var s = extractModelName(modelName)
        if (s.length <= maxLen) return s
        val stripped = GENERIC_LEADING_BRAND_REGEX.find(s)?.groupValues?.get(1)?.trim()
        if (!stripped.isNullOrEmpty() && stripped.lowercase() !in GENERIC_MODIFIER_ONLY && stripped.length >= 3) {
            s = stripped
            if (s.length <= maxLen) return s
        }
        val words = s.split(' ').filter { it.isNotEmpty() }
        if (words.size > 1) {
            val tail = ArrayDeque<String>()
            var total = 0
            for (w in words.asReversed()) {
                val add = w.length + if (tail.isEmpty()) 0 else 1
                if (total + add > maxLen) break
                tail.addFirst(w)
                total += add
            }
            if (tail.isNotEmpty()) return tail.joinToString(" ")
        }
        return s.take(maxLen).trimEnd()
    }

    /** Builds a compact, readable `"Source → Target"` simulation profile name within [maxLen], preserving edition tags like `(silver)` when they fit. */
    fun pairedProfileName(sourceName: String, targetName: String, maxLen: Int = 36): String {
        val sep = " → "
        val budget = (maxLen - sep.length).coerceAtLeast(2)
        val srcWithVariant = stripBrandPrefix(sourceName)
        val tgtWithVariant = stripBrandPrefix(targetName)
        if (srcWithVariant.length + tgtWithVariant.length <= budget) return "$srcWithVariant$sep$tgtWithVariant"
        val srcRaw = extractModelName(sourceName)
        val tgtRaw = extractModelName(targetName)
        if (srcRaw.length + tgtRaw.length <= budget) return "$srcRaw$sep$tgtRaw"
        val half = budget / 2
        val (src, tgt) = when {
            srcRaw.length <= half -> srcRaw to compactModelName(tgtRaw, budget - srcRaw.length)
            tgtRaw.length <= half -> compactModelName(srcRaw, budget - tgtRaw.length) to tgtRaw
            else -> {
                val s = compactModelName(srcRaw, half)
                s to compactModelName(tgtRaw, budget - s.length)
            }
        }
        return "$src$sep$tgt".take(maxLen).trimEnd()
    }

    /** Builds a compact, readable `"Model (Target)"` retarget profile name within [maxLen]. */
    fun targetProfileName(sourceName: String, targetShortLabel: String, maxLen: Int = 36): String {
        val suffix = " (${targetShortLabel.trim()})"
        val avail = (maxLen - suffix.length).coerceAtLeast(1)
        val src = compactModelName(sourceName, avail)
        return ("$src$suffix").take(maxLen).trimEnd()
    }

    /** Produces a clean default profile title fitting within [maxLen] (HeadphonesShape PEQ's profile name limit is 18 chars). */
    fun defaultProfileName(modelName: String, maxLen: Int = 18): String {
        val trimmed = modelName.trim()
        if (trimmed.length <= maxLen) return trimmed
        val withoutParens = trimmed.replace(Regex("""\s*\([^)]*\)\s*"""), " ").trim()
        if (withoutParens.isNotEmpty() && withoutParens.length <= maxLen) return withoutParens
        val base = if (withoutParens.isNotEmpty()) withoutParens else trimmed
        if (base.length <= maxLen) return base
        val cut = base.take(maxLen)
        val lastSpace = cut.lastIndexOf(' ')
        return if (lastSpace >= maxLen / 2) cut.substring(0, lastSpace).trimEnd() else cut.trimEnd()
    }

    /** Formats the Profile `HEADPHONES` subtitle (up to 40 chars) preserving the full model and source. */
    fun defaultSubtitle(entry: Entry, maxLen: Int = 40): String {
        val full = "${entry.name} · ${entry.source}"
        if (full.length <= maxLen) return full
        val nameOnly = entry.name.trim()
        return if (nameOnly.length <= maxLen) nameOnly else nameOnly.take(maxLen).trimEnd()
    }

    /** Canonical profile title shared across Tune (simulation/target/mood) and Library AutoEQ flows. */
    fun profileName(
        sourceHeadphoneName: String?,
        targetModelName: String?,
        targetShortLabel: String?,
        fallbackLabel: String = "",
        maxLen: Int = 36,
        moodLabel: String? = null,
    ): String {
        val src = sourceHeadphoneName?.trim()?.takeIf { it.isNotEmpty() }
        val tgtModel = targetModelName?.trim()?.takeIf { it.isNotEmpty() }
        val tgtLabel = targetShortLabel?.trim()?.takeIf { it.isNotEmpty() }
        val mood = moodLabel?.trim()?.takeIf { it.isNotEmpty() }
        val base = when {
            src != null && tgtModel != null && !src.equals(tgtModel, ignoreCase = true) ->
                pairedProfileName(src, tgtModel, if (mood != null) (maxLen - mood.length - 3).coerceAtLeast(8) else maxLen)
            src != null && tgtLabel != null ->
                targetProfileName(src, tgtLabel, if (mood != null) (maxLen - mood.length - 3).coerceAtLeast(8) else maxLen)
            tgtModel != null && tgtLabel != null ->
                targetProfileName(tgtModel, tgtLabel, if (mood != null) (maxLen - mood.length - 3).coerceAtLeast(8) else maxLen)
            src != null ->
                compactModelName(src, if (mood != null) (maxLen - mood.length - 3).coerceAtLeast(6) else maxLen)
            tgtModel != null ->
                compactModelName(tgtModel, if (mood != null) (maxLen - mood.length - 3).coerceAtLeast(6) else maxLen)
            else -> ""
        }
        if (mood != null) {
            if (base.isNotEmpty()) return appendMoodSuffix(base, mood, maxLen)
            val fb = fallbackLabel.trim().takeIf { it.isNotEmpty() }
            return if (fb != null) "$mood · $fb".take(maxLen).trimEnd() else mood.take(maxLen).trimEnd()
        }
        return base.ifEmpty {
            listOfNotNull(tgtLabel, fallbackLabel.trim().takeIf { it.isNotEmpty() })
                .joinToString(" · ")
                .take(maxLen)
                .trimEnd()
        }
    }

    /** Appends `" + <moodLabel>"` to [baseName], trimming [baseName] first so the mood suffix is never cut off. */
    fun appendMoodSuffix(baseName: String, moodLabel: String, maxLen: Int = 36): String {
        val mood = moodLabel.trim()
        val base = baseName.trim()
        if (mood.isEmpty()) return base.take(maxLen).trimEnd()
        val suffix = " + $mood"
        if (base.isEmpty()) return mood.take(maxLen).trimEnd()
        if (base.endsWith(suffix, ignoreCase = true)) return base.take(maxLen).trimEnd()
        val room = (maxLen - suffix.length).coerceAtLeast(1)
        val trimmedBase = base.take(room).trimEnd()
        return (trimmedBase + suffix).take(maxLen).trimEnd()
    }

    /** Removes a trailing `" + <mood>"` suffix or leading `"<mood> · "` prefix matching any label in [moodLabels] (case-insensitive). */
    fun stripMoodSuffix(name: String, moodLabels: Iterable<String>): String {
        val trimmed = name.trim()
        for (label in moodLabels) {
            val m = label.trim()
            if (m.isEmpty()) continue
            val suffix = " + $m"
            if (trimmed.length > suffix.length && trimmed.endsWith(suffix, ignoreCase = true)) {
                return trimmed.dropLast(suffix.length).trimEnd()
            }
            val prefix = "$m · "
            if (trimmed.length > prefix.length && trimmed.startsWith(prefix, ignoreCase = true)) {
                return trimmed.drop(prefix.length).trimStart()
            }
        }
        return trimmed
    }

    /** Canonical Profile `HEADPHONES` subtitle shared across Tune saves and Library AutoEQ imports. */
    fun profileSubtitle(
        sourceEntry: Entry?,
        targetModel: Entry? = null,
        targetShortLabel: String? = null,
        isDefaultTarget: Boolean = true,
        maxLen: Int = 40,
    ): String {
        val primary = sourceEntry ?: targetModel ?: return ""
        if (!isDefaultTarget && !targetShortLabel.isNullOrBlank() && (sourceEntry == null || targetModel == null || sourceEntry.relativeDir == targetModel.relativeDir)) {
            return "${primary.name} · ${targetShortLabel.trim()}".take(maxLen).trimEnd()
        }
        return defaultSubtitle(primary, maxLen)
    }
}
