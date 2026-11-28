package com.smartpcboost.mobile

import com.smartpcboost.mobile.connection.QrPayload
import com.smartpcboost.mobile.monitoring.History
import com.smartpcboost.mobile.monitoring.Sample
import com.smartpcboost.mobile.monitoring.Window
import com.smartpcboost.mobile.security.PinnedTls
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    private fun sample(ts: Double, cpu: Double?) = Sample(ts, cpu, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, emptyList())

    @Test fun missingValuesStayNull() {
        val o = JSONObject("""{"ts":1.0,"cpu":{"percent":12.5,"freq_mhz":null,"temp_c":null},"gpu":{"name":null,"percent":null},"fps":null}""")
        val s = Sample.fromJson(o)
        assertEquals(12.5, s.cpuPct!!, 0.001)
        assertNull(s.cpuTemp); assertNull(s.gpuName); assertNull(s.fps)
    }

    @Test fun historyWindowKeepsOnlyRecent() {
        val h = History()
        (0..600).forEach { h.add(sample(it.toDouble(), 1.0)) }
        assertEquals(31, h.window(Window.S30).size)
        assertEquals(601, h.window(Window.SESSION).size)
    }

    @Test fun qrPayloadParses() {
        val q = QrPayload.parse("""{"v":1,"host":"192.168.0.5","port":8765,"code":"abc","fp":"ff","name":"PC"}""")
        assertEquals(8765, q.port)
    }

    @Test fun qrWrongVersionRejected() {
        val r = runCatching { QrPayload.parse("""{"v":2,"host":"x","port":1,"code":"a","fp":"b"}""") }
        assertTrue(r.isFailure)
    }

    @Test fun sha256Hex() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", PinnedTls.sha256Hex(ByteArray(0)))
    }
}
