package io.github.tom3k5.headphonesshapepeq.core

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Three-band macro Tone Tilt layer (Bass warmth / Vocals mid / Air treble) applied smoothly over existing EQ bands
 * via damped least-squares gain offsets so clustered bands share boost cleanly without altering band frequencies or count.
 */
object ToneTilt {
    const val MIN_DB = -6.0
    const val MAX_DB = 6.0
    const val STEP_DB = 0.5

    private val BASIS_GRID: Dsp.FreqGrid by lazy { Dsp.FreqGrid(Dsp.logFreqs(48, Dsp.FMIN, Dsp.FMAX)) }

    /** Evaluates the combined Bass (105 Hz LS), Vocals (1.2 kHz PK), and Air (8.5 kHz HS) macro curve on [grid]. */
    fun desiredTiltDb(
        bassDb: Double,
        vocalsDb: Double,
        airDb: Double,
        grid: Dsp.FreqGrid = BASIS_GRID,
    ): DoubleArray {
        val out = DoubleArray(grid.size)
        if (abs(bassDb) >= 0.01) {
            Dsp.addBandDb(Band("tilt-bass", FilterType.LOW_SHELF, 105.0, bassDb, 0.7, enabled = true), ShelfForm.Q, grid, out)
        }
        if (abs(vocalsDb) >= 0.01) {
            Dsp.addBandDb(Band("tilt-vocals", FilterType.PEAK, 1200.0, vocalsDb, 0.65, enabled = true), ShelfForm.Q, grid, out)
        }
        if (abs(airDb) >= 0.01) {
            Dsp.addBandDb(Band("tilt-air", FilterType.HIGH_SHELF, 8500.0, airDb, 0.7, enabled = true), ShelfForm.Q, grid, out)
        }
        return out
    }

    /**
     * Adjusts gains of active non-pass [baseBands] to match the requested [bassDb] / [vocalsDb] / [airDb] macro tilt
     * within [caps], returning [baseBands] unchanged when all three tilt offsets are zero.
     */
    fun applyToBands(
        baseBands: List<Band>,
        bassDb: Double,
        vocalsDb: Double,
        airDb: Double,
        caps: DeviceCapabilities,
    ): List<Band> {
        val bDb = bassDb.coerceIn(MIN_DB, MAX_DB)
        val vDb = vocalsDb.coerceIn(MIN_DB, MAX_DB)
        val aDb = airDb.coerceIn(MIN_DB, MAX_DB)
        if (abs(bDb) < 0.01 && abs(vDb) < 0.01 && abs(aDb) < 0.01) return baseBands

        val activeIndices = baseBands.indices.filter { idx ->
            val b = baseBands[idx]
            b.enabled && !b.type.isPass && b.freqHz > 0.0 && b.q > 0.0
        }
        if (activeIndices.isEmpty()) return baseBands

        val grid = BASIS_GRID
        val m = grid.size
        val k = activeIndices.size
        val target = desiredTiltDb(bDb, vDb, aDb, grid)

        // Normalized 1 dB response basis per editable band (preserves sign & shelf shape locally).
        val basis = Array(k) { j ->
            val band = baseBands[activeIndices[j]].copy(gainDb = 1.0)
            runCatching { Dsp.bandDb(band, caps.shelfForm, grid) }.getOrElse { DoubleArray(m) }
        }

        // Solve regularized least squares: (B^T B + lambda I) dg = B^T target
        val lambda = 0.25
        val a = Array(k) { DoubleArray(k) }
        val rhs = DoubleArray(k)
        for (i in 0 until k) {
            val bi = basis[i]
            var dotRhs = 0.0
            for (g in 0 until m) dotRhs += bi[g] * target[g]
            rhs[i] = dotRhs
            for (j in i until k) {
                val bj = basis[j]
                var dot = 0.0
                for (g in 0 until m) dot += bi[g] * bj[g]
                if (i == j) dot += lambda
                a[i][j] = dot
                a[j][i] = dot
            }
        }
        val delta = solveLinearSystem(a, rhs) ?: DoubleArray(k)
        val out = baseBands.toMutableList()
        for (j in 0 until k) {
            val idx = activeIndices[j]
            val band = baseBands[idx]
            val range = caps.gainRange(band.type)
            val rawGain = (band.gainDb + delta[j]).coerceIn(range.start, range.endInclusive)
            val rounded = (rawGain * 10.0).roundToLong() / 10.0
            out[idx] = band.copy(gainDb = rounded.coerceIn(range.start, range.endInclusive))
        }
        return out
    }

    private fun solveLinearSystem(a: Array<DoubleArray>, b: DoubleArray): DoubleArray? {
        val n = b.size
        val mat = Array(n) { r -> a[r].copyOf() }
        val rhs = b.copyOf()
        for (col in 0 until n) {
            var pivot = col
            var maxVal = abs(mat[col][col])
            for (r in col + 1 until n) {
                val v = abs(mat[r][col])
                if (v > maxVal) {
                    maxVal = v
                    pivot = r
                }
            }
            if (maxVal < 1e-10) continue
            if (pivot != col) {
                val tmpRow = mat[col]; mat[col] = mat[pivot]; mat[pivot] = tmpRow
                val tmpB = rhs[col]; rhs[col] = rhs[pivot]; rhs[pivot] = tmpB
            }
            val diag = mat[col][col]
            for (r in col + 1 until n) {
                val factor = mat[r][col] / diag
                if (factor == 0.0) continue
                for (c in col until n) mat[r][c] -= factor * mat[col][c]
                rhs[r] -= factor * rhs[col]
            }
        }
        val x = DoubleArray(n)
        for (r in n - 1 downTo 0) {
            var sum = rhs[r]
            for (c in r + 1 until n) sum -= mat[r][c] * x[c]
            val diag = mat[r][r]
            if (abs(diag) < 1e-10 || !diag.isFinite()) return null
            x[r] = sum / diag
            if (!x[r].isFinite()) return null
        }
        return x
    }
}
