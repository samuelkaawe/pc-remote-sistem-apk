package com.smartpcboost.mobile.connection

import android.os.Handler
import android.os.Looper
import com.smartpcboost.mobile.monitoring.Sample
import com.smartpcboost.mobile.security.Pairing
import com.smartpcboost.mobile.security.PinnedTls
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

enum class ConnState { IDLE, CONNECTING, CONNECTED, LOST, REVOKED }

/** WebSocket com reconexão automática (1 s → 15 s). Códigos 4401/4403 = acesso revogado/expirado: não reconecta. */
class MetricsSocket(
    private val pairing: Pairing,
    private val onState: (ConnState) -> Unit,
    private val onSample: (Sample) -> Unit,
    private val onHello: (computer: String, control: Boolean) -> Unit,
) {
    private val client: OkHttpClient = PinnedTls.client(pairing.fingerprint, readTimeoutSec = 0)
    private val main = Handler(Looper.getMainLooper())
    private var socket: WebSocket? = null
    private var stopped = true
    private var attempt = 0
    var intervalSeconds = 2

    fun start() { stopped = false; attempt = 0; open() }

    fun stop() { stopped = true; main.removeCallbacksAndMessages(null); socket?.close(1000, null); socket = null; onState(ConnState.IDLE) }

    fun setInterval(seconds: Int) {
        intervalSeconds = seconds.coerceIn(1, 3)
        socket?.send(JSONObject().put("type", "set_interval").put("seconds", intervalSeconds).toString())
    }

    private fun open() {
        if (stopped) return
        onState(ConnState.CONNECTING)
        val req = Request.Builder().url("wss://${pairing.host}:${pairing.port}/ws?interval=$intervalSeconds")
            .header("Authorization", "Bearer ${pairing.token}").build()
        socket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) { attempt = 0; main.post { onState(ConnState.CONNECTED) } }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val o = runCatching { JSONObject(text) }.getOrNull() ?: return
                when (o.optString("type")) {
                    "hello" -> main.post { onHello(o.optString("computer", pairing.computer), o.optJSONObject("permissions")?.optBoolean("control") ?: false) }
                    "metrics" -> { val s = Sample.fromJson(o.getJSONObject("data")); main.post { onSample(s) } }
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(code, reason) }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = lost(code)
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = lost(response?.code ?: 0)
        })
    }

    private fun lost(code: Int) {
        if (stopped) return
        val revoked = code == 4401 || code == 4403 || code == 401 || code == 403
        main.post {
            if (revoked) { stopped = true; onState(ConnState.REVOKED); return@post }
            onState(ConnState.LOST)
            attempt++
            main.postDelayed({ open() }, minOf(15_000L, 1000L shl minOf(attempt, 4)))
        }
    }
}
