package com.smartpcboost.mobile

import android.app.Application
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.smartpcboost.mobile.connection.ApiClient
import com.smartpcboost.mobile.connection.ApiException
import com.smartpcboost.mobile.connection.ConnState
import com.smartpcboost.mobile.connection.MetricsSocket
import com.smartpcboost.mobile.connection.QrPayload
import com.smartpcboost.mobile.monitoring.History
import com.smartpcboost.mobile.monitoring.Sample
import com.smartpcboost.mobile.monitoring.Window
import com.smartpcboost.mobile.security.Pairing
import com.smartpcboost.mobile.security.SecureStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

data class ProcRow(val pid: Int, val name: String, val cpu: Double?, val ramMb: Double?, val klass: String)
data class GameInfo(val name: String, val exe: String)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SecureStore(app)
    private var api: ApiClient? = null
    private var socket: MetricsSocket? = null
    val history = History()

    var pairing by mutableStateOf(store.load())
    var conn by mutableStateOf(ConnState.IDLE)
    var latest by mutableStateOf<Sample?>(null)
    var historyTick by mutableIntStateOf(0)
    var computer by mutableStateOf(store.load()?.computer ?: "")
    var canControl by mutableStateOf(false)
    var controlMode by mutableStateOf(false)      // padrão: SOMENTE monitoramento
    var window by mutableStateOf(Window.M5)
    var interval by mutableIntStateOf(store.intervalSeconds)
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
    var hardware by mutableStateOf<JSONObject?>(null)
    var processes by mutableStateOf<List<ProcRow>>(emptyList())
    var running by mutableStateOf<List<GameInfo>>(emptyList())
    var boostActive by mutableStateOf(false)
    var lastResult by mutableStateOf<String?>(null)

    init { if (pairing != null) connect() }

    private fun clientOrNull(): ApiClient? = api ?: pairing?.let { ApiClient(it).also { c -> api = c } }

    fun connect() {
        val p = pairing ?: return
        socket?.stop()
        api = ApiClient(p)
        socket = MetricsSocket(p,
            onState = { conn = it; if (it == ConnState.REVOKED) message = "Acesso revogado ou expirado no computador. Pareie novamente." },
            onSample = { history.add(it); latest = it; historyTick++ },
            onHello = { name, ctl -> computer = name; canControl = ctl; if (!ctl) controlMode = false }
        ).also { it.intervalSeconds = interval; it.start() }
    }

    fun disconnect() { socket?.stop(); socket = null }

    fun unpair() { disconnect(); store.clear(); pairing = null; api = null; latest = null; history.clear(); hardware = null }

    fun setIntervalSeconds(s: Int) { interval = s.coerceIn(1, 3); store.intervalSeconds = interval; socket?.setInterval(interval) }

    fun pair(qrText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            busy = true; message = "Aguardando confirmação no computador…"
            try {
                val qr = QrPayload.parse(qrText)
                val p = ApiClient.pair(qr, Build.MODEL ?: "Android")
                store.save(p)
                pairing = p; computer = p.computer; message = null
                connect()
            } catch (e: ApiException) { message = e.message
            } catch (e: Exception) { message = "Não foi possível parear: ${e.message ?: "erro de rede"}" }
            busy = false
        }
    }

    private fun io(block: (ApiClient) -> Unit) {
        val c = clientOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try { block(c) } catch (e: ApiException) { message = e.message } catch (e: Exception) { message = "Falha de conexão: ${e.message}" }
        }
    }

    fun loadHardware() = io { hardware = it.hardware() }

    fun loadProcesses() = io { c ->
        val arr = c.processes().optJSONArray("processes")
        processes = (0 until (arr?.length() ?: 0)).map {
            val o = arr!!.getJSONObject(it)
            ProcRow(o.getInt("pid"), o.optString("name"), o.optDouble("cpu_percent").takeIf { v -> !v.isNaN() },
                o.optDouble("ram_mb").takeIf { v -> !v.isNaN() }, o.optString("class"))
        }
    }

    fun loadGames() = io { c ->
        val o = c.games()
        val arr = o.optJSONArray("running")
        running = (0 until (arr?.length() ?: 0)).map { GameInfo(arr!!.getJSONObject(it).optString("name"), arr.getJSONObject(it).optString("exe")) }
        boostActive = o.optBoolean("boost_active")
    }

    /** Ação remota: o PC ainda pede confirmação própria antes de executar. */
    fun runAction(action: String) {
        if (!controlMode || !canControl) { message = "Ative o Modo Controle Remoto (e autorize o controle no PC)."; return }
        val c = clientOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            busy = true; lastResult = null; message = "Aguardando confirmação no computador…"
            try {
                val r = c.action(action)
                lastResult = if (r.optBoolean("ok")) r.toString().take(700) else "Falhou: ${r.optString("error")}"
                message = null
            } catch (e: ApiException) { message = e.message; lastResult = null
            } catch (e: Exception) { message = "Falha de conexão: ${e.message}" }
            busy = false
        }
    }

    override fun onCleared() { socket?.stop() }
}

/** Converte o snapshot de hardware do PC em linhas legíveis; ausente => "Não disponível". */
fun hardwareRows(s: JSONObject): List<Pair<String, String>> {
    fun v(o: JSONObject?, k: String): String = if (o == null || o.isNull(k) || !o.has(k)) "Não disponível" else o.get(k).toString()
    val cpu = s.optJSONObject("cpu"); val ram = s.optJSONObject("ram"); val board = s.optJSONObject("board"); val os = s.optJSONObject("os")
    val rows = mutableListOf(
        "CPU" to v(cpu, "name"), "Núcleos / threads" to "${v(cpu, "cores")} / ${v(cpu, "threads")}",
        "RAM total (GB)" to v(ram, "total_gb"), "Tipo de RAM" to v(ram, "type"),
    )
    val gpus = s.optJSONArray("gpus")
    if (gpus == null || gpus.length() == 0) rows += "GPU" to "Não disponível"
    else for (i in 0 until gpus.length()) { val g = gpus.getJSONObject(i); rows += "GPU" to "${v(g, "name")} · VRAM ${v(g, "vram_mb")} MB · driver ${v(g, "driver_version")}" }
    rows += listOf("Placa-mãe" to "${v(board, "vendor")} ${v(board, "model")}", "BIOS" to v(board, "bios_version"),
        "Windows" to v(os, "name"), "Build" to v(os, "build"))
    return rows
}
