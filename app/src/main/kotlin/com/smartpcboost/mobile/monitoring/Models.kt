package com.smartpcboost.mobile.monitoring

import org.json.JSONObject

private fun JSONObject.dbl(k: String): Double? = if (isNull(k) || !has(k)) null else optDouble(k).takeIf { !it.isNaN() }
private fun JSONObject.str(k: String): String? = if (isNull(k) || !has(k)) null else optString(k)

/** Uma leitura enviada pelo PC. null = "Não disponível" (nunca inventamos valores). */
data class Sample(
    val ts: Double,
    val cpuPct: Double?, val cpuMhz: Double?, val cpuTemp: Double?,
    val ramPct: Double?, val ramUsedGb: Double?, val ramTotalGb: Double?,
    val gpuName: String?, val gpuPct: Double?, val gpuTemp: Double?, val vramUsedMb: Double?, val vramTotalMb: Double?,
    val diskReadBps: Double?, val diskWriteBps: Double?, val freeGb: Double?, val totalGb: Double?,
    val netDownBps: Double?, val netUpBps: Double?,
    val fps: Double?, val game: String?, val alerts: List<String>
) {
    companion object {
        fun fromJson(o: JSONObject): Sample {
            val cpu = o.optJSONObject("cpu") ?: JSONObject()
            val ram = o.optJSONObject("ram") ?: JSONObject()
            val gpu = o.optJSONObject("gpu") ?: JSONObject()
            val disk = o.optJSONObject("disk") ?: JSONObject()
            val net = o.optJSONObject("net") ?: JSONObject()
            val al = o.optJSONArray("alerts")
            return Sample(
                o.optDouble("ts", 0.0),
                cpu.dbl("percent"), cpu.dbl("freq_mhz"), cpu.dbl("temp_c"),
                ram.dbl("percent"), ram.dbl("used_gb"), ram.dbl("total_gb"),
                gpu.str("name"), gpu.dbl("percent"), gpu.dbl("temp_c"), gpu.dbl("vram_used_mb"), gpu.dbl("vram_total_mb"),
                disk.dbl("read_bps"), disk.dbl("write_bps"), disk.dbl("free_gb"), disk.dbl("total_gb"),
                net.dbl("down_bps"), net.dbl("up_bps"),
                o.dbl("fps"), o.str("game"),
                (0 until (al?.length() ?: 0)).map { al!!.getString(it) }
            )
        }
    }
}

enum class Window(val label: String, val seconds: Int?) {
    S30("30 s", 30), M5("5 min", 300), M15("15 min", 900), SESSION("Sessão", null)
}

/** Histórico em memória (limite de ~3 h a 2 s por amostra). */
class History(private val max: Int = 5400) {
    private val items = ArrayDeque<Sample>()

    fun add(s: Sample) { items.addLast(s); while (items.size > max) items.removeFirst() }
    fun clear() = items.clear()

    fun window(w: Window): List<Sample> {
        val sec = w.seconds ?: return items.toList()
        val last = items.lastOrNull()?.ts ?: return emptyList()
        return items.filter { it.ts >= last - sec }
    }
}

fun fmtBytesPerSec(v: Double?): String = when {
    v == null -> "Não disponível"
    v >= 1_048_576 -> "%.1f MB/s".format(v / 1_048_576)
    v >= 1024 -> "%.0f KB/s".format(v / 1024)
    else -> "%.0f B/s".format(v)
}
fun fmtPct(v: Double?) = if (v == null) "Não disponível" else "%.0f%%".format(v)
fun fmtTemp(v: Double?) = if (v == null) "Não disponível" else "%.0f °C".format(v)
