package io.github.tom3k5.headphonesshapepeq.core

import io.github.tom3k5.headphonesshapepeq.core.native.KtDesignRates
import io.github.tom3k5.headphonesshapepeq.core.native.KtMicroCodec
import io.github.tom3k5.headphonesshapepeq.core.native.KtMicroSession
import io.github.tom3k5.headphonesshapepeq.core.native.NativeHidReports
import io.github.tom3k5.headphonesshapepeq.core.native.NativePort
import io.github.tom3k5.headphonesshapepeq.core.native.ProbePort
import io.github.tom3k5.headphonesshapepeq.core.native.UnknownProbe
import io.github.tom3k5.headphonesshapepeq.core.native.UnknownRead
import io.github.tom3k5.headphonesshapepeq.core.native.UnknownTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The MUSE HiFi U3 of issue 25 (3302:2043) simulated from the frames of its app report (https://github.com/Chronosauros/contour/issues/25; a reply there ends at its last non-zero byte, the rest are zeros): the factory bands, the
 * switch 0x24 = 2 (off), the channel flags 0x01 = 00 02 (one DAC) and 0x66 = 01, which the supported KT DACs do not hold (00 02). The whole way: read, TEST EQ, ADD TO HEADPHONESSHAPE PEQ at 24 000 Hz, the tester's send, the read after SAVE.
 */
class AddedMuseU3Test {
    @AfterTest fun clear() { AddedDacs.set(emptyList()) }

    private val vid = 0x3302
    private val pid = 0x2043
    private val name = "MUSE HiFi U3"
    private fun unhex(s: String): ByteArray = s.split(" ").map { it.toInt(16).toByte() }.toByteArray()
    private fun hex(b: ByteArray) = b.joinToString(" ") { "%02X".format(it) }
    private val descriptor = unhex("05 0C 09 01 A1 01 85 01 15 00 25 01 75 01 95 02 09 E9 09 EA 81 02 95 02 09 CD 09 CF 81 02 95 04 81 01 06 01 FF 85 4B 75 08 95 0A 09 01 81 03 95 0A 09 02 91 02 85 54 75 08 95 0A 09 03 81 03 95 0A 09 04 91 02 C0")

    /** The unit: what it plays from (RAM), what SAVE kept, and every frame that changes something. */
    private inner class U3 : ProbePort, NativePort {
        override val deviceKey = "u3"
        val ram = HashMap<Int, ByteArray>()
        var flash: Map<Int, ByteArray> = emptyMap()
        val writes = ArrayList<String>()
        init {
            listOf("24 00 00 00 52 00 02", "26 00 00 00 52 00 00 00 E8 03", "27 00 00 00 52 00 C3 02", "28 00 00 00 52 00 00 00 D0 07", "29 00 00 00 52 00 C3 02", "2A 00 00 00 52 00 00 00 88 13",
                "2B 00 00 00 52 00 C3 02", "2C 00 00 00 52 00 00 00 40 1F", "2D 00 00 00 52 00 C3 02", "2E 00 00 00 52 00 00 00 10 27", "2F 00 00 00 52 00 C3 02", "04 00 00 00 52 00 31 2E 30 2E",
                "66 00 00 00 52 00 01", "01 00 00 00 52 00 00 02").forEach { rx -> unhex(rx).let { ram[it[0].toInt()] = it.copyOf(10).copyOfRange(6, 10) } }
        }
        fun replug() { ram.clear(); flash.forEach { (r, v) -> ram[r] = v.copyOf() } }
        private fun answer(d: ByteArray, matches: (ByteArray) -> Boolean): ByteArray? {
            val reg = d[0].toInt() and 255
            val out = d.copyOf()
            if (d[4].toInt() == KtMicroCodec.WRITE) { writes += hex(d); ram[reg] = d.copyOfRange(6, 10); byteArrayOf(3, 0, 0, 0).copyInto(out, 6) }
            else (ram[reg] ?: return null).copyInto(out, 6)
            return out.takeIf(matches)
        }
        override fun exchange(wire: ByteArray, timeoutMs: Int, match: (ByteArray) -> Boolean): ByteArray? = answer(wire.copyOfRange(1, wire.size), match)
        override fun pause(ms: Long) {}
        override fun guard() {}
        override fun request(id: Int, payload: ByteArray, matches: (ByteArray) -> Boolean): ByteArray = answer(payload, matches) ?: throw java.io.IOException("no answer")
        override fun send(id: Int, kind: NativeHidReports.Kind, payload: ByteArray) {
            writes += hex(payload)
            if (payload[4].toInt() == KtMicroCodec.SAVE) flash = ram.mapValues { it.value.copyOf() }
        }
    }

    private val store = object : UnknownTest.BackupStore {
        val files = HashMap<String, String>()
        override fun save(key: String, json: String) { files[key] = json }
        override fun load(key: String): String? = files[key]
        override fun delete(key: String) { files.remove(key) }
    }

    @Test fun `the U3 of issue 25 is now a supported record, reads, writes at 24000 Hz and reads back equal after SAVE and a replug`() {
        val target = assertNotNull(DeviceTarget.findDevice(vid, pid, name))
        assertEquals(DeviceTarget.MUSE_HIFI_U3, target)
        val model = requireNotNull(target.ktMicro)
        assertTrue(target.settings.any { it.id == "eq-switch" && it.writeEnabled })
        assertTrue(target.settings.any { it.id == "global-gain" && it.writeEnabled })
        val unit = U3().also { it.ram[0x66] = ByteArray(4) }
        val profile = Profile("id", "t", bands = listOf(Band("a", FilterType.PEAK, 1000.0, -12.0, 3.0)), preampDb = 0.0, createdAt = 0, updatedAt = 0)
        assertTrue(target.issues(profile).isEmpty())
        unit.writes.clear()
        val session = KtMicroSession(model, unit)
        assertTrue(session.write(profile, explicitHold = true, eqEnabled = model.sendEqEnabled).pending)
        val off = listOf("00 00 64 00", "E8 03 00 00") // a band that is not used: 0 dB
        assertEquals(listOf("24 00 00 00 57 00 03 00 00 00", "26 00 00 00 57 00 88 FF F4 01", "27 00 00 00 57 00 B8 0B 00 00") +
            (0x28..0x2F).map { "%02X 00 00 00 57 00 ".format(it) + off[it % 2] } + "00 00 00 00 53 00 00 00 00 00", unit.writes)

        // SAVE, the DAC leaves the bus, comes back from its flash: the read proves the write
        unit.replug()
        val back = KtMicroSession(model, unit).read()
        assertTrue(KtMicroCodec.mismatches(requireNotNull(session.lastPlan), back).isEmpty()); assertTrue(back.eqEnabled)
        assertEquals(1000.0, model.intendedFrequency(back.bands[0].storedFrequencyHz))
        // a supported record still refuses a digital gain that is not zero
        val nonzero = U3()
        assertFailsWith<IllegalArgumentException> { KtMicroCodec.compile(profile, KtMicroSession(model, nonzero).read(), model.sendEqEnabled) }
        // and AddedDacs.templateFor returns null because a record already supports it
        val plan = assertNotNull(UnknownProbe.plan(vid, listOf(UnknownProbe.Hid(2, descriptor)), false))
        assertNull(AddedDacs.templateFor(UnknownRead.read(plan, unit), plan, name, pid, u3Tester = true))
    }

    @Test fun `the U3 row in KtDesignRates still resolves 24000 Hz when u3Tester is true`() {
        val plan = assertNotNull(UnknownProbe.plan(vid, listOf(UnknownProbe.Hid(2, descriptor)), false))
        val read = UnknownRead.read(plan, U3())
        val regs = read.bands.map { it.f.toInt() }
        for (probe in listOf(false, true)) {
            val row = assertNotNull(KtDesignRates.rateFor(vid, pid, name, regs, ktRateTester = probe, u3Tester = true))
            assertEquals(24000, row.hz); assertEquals(KtDesignRates.Basis.CHIP_NAME, row.basis)
        }
        assertNull(KtDesignRates.rateFor(vid, pid, name, regs, ktRateTester = false, u3Tester = false))
        assertEquals("design rate unknown for this product id: report only", KtDesignRates.note(vid, pid, name, regs, ktRateTester = false, u3Tester = false))
        val assumed = assertNotNull(KtDesignRates.rateFor(vid, pid, name, regs, ktRateTester = true, u3Tester = false))
        assertEquals(24000, assumed.hz); assertEquals(KtDesignRates.Basis.ASSUMED, assumed.basis)
    }
}
