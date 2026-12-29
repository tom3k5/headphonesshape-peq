package io.github.tom3k5.headphonesshapepeq.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OpraTargetCurvesTest {
    @Test fun `CSV requires finite increasing points covering the simulation band`() {
        val points = OpraTargetCurves.parse("\uFEFFfrequency,raw\n20,3\n1000,0\n20000,-2")
        assertEquals(3, points.size)
        assertFailsWith<IllegalArgumentException> { OpraTargetCurves.parse("20,0\n1000,0") }
        assertFailsWith<IllegalArgumentException> { OpraTargetCurves.parse("20,0\n20,1\n20000,0") }
        assertFailsWith<IllegalArgumentException> { OpraTargetCurves.parse("20,NaN\n20000,0") }
    }

    @Test fun `known target delta is added with correct sign and reverses with the pair`() {
        val a = OpraTargetCurves.parse("20,0\n20000,0")
        val b = OpraTargetCurves.parse("20,6\n1000,0\n20000,-3")
        val delta = OpraTargetCurves.delta(a, b)
        val reverse = OpraTargetCurves.delta(b, a)
        val empty = ImportedEq(emptyList(), 0.0)
        val desired = assertNotNull(AutoEqTargets.peqSimulationDesiredDb(empty, empty, targetDeltaDb = delta))
        assertTrue(desired.first() > desired.last())
        for (i in delta.indices) {
            assertEquals(-delta[i], reverse[i], 1e-9)
            assertEquals(delta[i], desired[i], 1e-9)
        }
        assertEquals(0.0, AutoEqTargets.midrangeMeanDb(AutoEqTargets.TARGET_GRID, desired), 1e-9)
    }

    @Test fun `realized error is evaluated after the final bands on the dense grid`() {
        val result = AutoEqTargets.RetargetResult(
            eq = ImportedEq(emptyList(), 0.0),
            maxErrorDb = 0.0,
            rmsErrorDb = 0.0,
            evaluationDesiredDb = DoubleArray(AutoEqTargets.EVALUATION_GRID.size) { 2.0 },
        )
        val realized = AutoEqTargets.withRealizedFit(result, result.eq, DeviceTarget.MOONDROP_POSITION)
        assertEquals(2.0, realized.maxErrorDb, 1e-9)
        assertEquals(2.0, realized.rmsErrorDb, 1e-9)
        assertEquals(2.0, realized.rmsAbove10kDb, 1e-9)
    }

    @Test fun `identical filters cancel and invalid deltas are rejected`() {
        val eq = ImportedEq(listOf(Band("b", FilterType.PEAK, 1200.0, 4.0, 1.0, true)), -4.0)
        val same = assertNotNull(AutoEqTargets.peqSimulationDesiredDb(eq, eq))
        assertTrue(same.all { kotlin.math.abs(it) < 1e-9 })
        assertEquals(null, AutoEqTargets.peqSimulationDesiredDb(eq, eq, targetDeltaDb = DoubleArray(2)))
        assertEquals(null, AutoEqTargets.peqSimulationDesiredDb(eq, eq, targetDeltaDb = DoubleArray(128) { Double.NaN }))
    }
}
