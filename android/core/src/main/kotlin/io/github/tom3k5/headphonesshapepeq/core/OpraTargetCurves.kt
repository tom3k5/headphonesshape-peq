package io.github.tom3k5.headphonesshapepeq.core

/** User-supplied target curves. No third-party target data is bundled by this feature. */
object OpraTargetCurves {
    /**
     * Read two-column frequency-Hz, dB CSV. Require coverage of the full simulation band
     * to avoid extrapolating an unknown target.
     */
    fun parse(csv: String): List<Pair<Double, Double>> {
        require(csv.length <= 1_048_576) { "Target CSV is too large" }
        val points = ArrayList<Pair<Double, Double>>()
        for (raw in csv.removePrefix("\uFEFF").lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val fields = line.split(',').map(String::trim)
            if (points.isEmpty() && fields.size == 2 && fields[0].equals("frequency", ignoreCase = true)) continue
            require(fields.size == 2) { "Expected frequency, dB" }
            val frequency = fields[0].toDoubleOrNull()
            val db = fields[1].toDoubleOrNull()
            require(frequency != null && frequency.isFinite() && frequency > 0 && db != null && db.isFinite() && kotlin.math.abs(db) <= 1000.0) {
                "Invalid target point"
            }
            require(points.isEmpty() || frequency > points.last().first) { "Frequencies must increase" }
            points += frequency to db
            require(points.size <= 10_000) { "Too many target points" }
        }
        require(points.size >= 2 && points.first().first <= Dsp.FMIN && points.last().first >= Dsp.FMAX) {
            "Target must cover 20 Hz to 20 kHz"
        }
        return points
    }

    /** C = EQ_A - EQ_B + T_B - T_A, with a common midrange reference. */
    fun delta(
        sourceTarget: List<Pair<Double, Double>>,
        destinationTarget: List<Pair<Double, Double>>,
        grid: Dsp.FreqGrid = AutoEqTargets.TARGET_GRID,
    ): DoubleArray {
        val a = AutoEqTargets.evaluateTargetOnGrid(sourceTarget, grid = grid)
        val b = AutoEqTargets.evaluateTargetOnGrid(destinationTarget, grid = grid)
        return AutoEqTargets.alignToMidrangeZero(grid, DoubleArray(grid.size) { b[it] - a[it] })
    }
}
