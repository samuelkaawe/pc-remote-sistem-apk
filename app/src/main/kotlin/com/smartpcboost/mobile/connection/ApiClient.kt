package com.smartpcboost.mobile.connection

import com.smartpcboost.mobile.security.Pairing
import com.smartpcboost.mobile.security.PinnedTls
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class ApiException(message: String, val status: Int) : Exception(message)

/** Dados do QR Code gerado pelo Windows. */
data class QrPayload(val host: String, val port: Int, val code: String, val fp: String, val name: String) {
    companion object {
        fun parse(text: String): QrPayload {
            val o = JSONObject(text)
            require(o.optInt("v") == 1) { "Versão de QR Code não suportada" }
            return QrPayload(o.getString("host"), o.getInt("port"), o.getString("code"), o.getString("fp"), o.optString("name", "PC"))
        }
    }
}

/** Chamadas bloqueantes — use em Dispatchers.IO. Toda conexão é HTTPS com certificado fixado. */
class ApiClient(private val pairing: Pairing) {
    private val http = PinnedTls.client(pairing.fingerprint)
    private val json = "application/json".toMediaType()
    private val base get() = "https://${pairing.host}:${pairing.port}"

    private fun call(req: Request): JSONObject {
        http.newCall(req).execute().use { r ->
            val text = r.body?.string().orEmpty()
            val o = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
            if (!r.isSuccessful) throw ApiException(o.optString("error", "Erro ${r.code}"), r.code)
            return o
        }
    }

    private fun get(path: String) = call(Request.Builder().url(base + path).header("Authorization", "Bearer ${pairing.token}").build())

    fun hardware() = get("/api/hardware")
    fun processes() = get("/api/processes")
    fun games() = get("/api/games")
    fun alerts() = get("/api/alerts")
    fun history(seconds: Int) = get("/api/history?seconds=$seconds")

    /** O PC pede confirmação ao usuário: pode demorar até ~60 s. */
    fun action(action: String): JSONObject {
        val slow = PinnedTls.client(pairing.fingerprint, readTimeoutSec = 90)
        val req = Request.Builder().url("$base/api/actions").header("Authorization", "Bearer ${pairing.token}")
            .post(JSONObject().put("action", action).toString().toRequestBody(json)).build()
        slow.newCall(req).execute().use { r ->
            val o = runCatching { JSONObject(r.body?.string().orEmpty()) }.getOrDefault(JSONObject())
            if (!r.isSuccessful) throw ApiException(o.optString("error", "Erro ${r.code}"), r.code)
            return o
        }
    }

    companion object {
        /** Pareamento: o usuário confirma também no PC; por isso o timeout longo. */
        fun pair(qr: QrPayload, deviceName: String): Pairing {
            val http = PinnedTls.client(qr.fp, readTimeoutSec = 90)
            val body = JSONObject().put("code", qr.code).put("device_name", deviceName).toString()
                .toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url("https://${qr.host}:${qr.port}/api/pair").post(body).build()
            http.newCall(req).execute().use { r ->
                val o = runCatching { JSONObject(r.body?.string().orEmpty()) }.getOrDefault(JSONObject())
                if (!r.isSuccessful) throw ApiException(o.optString("error", "Erro ${r.code}"), r.code)
                return Pairing(qr.host, qr.port, qr.fp, o.getString("token"), o.optString("computer", qr.name))
            }
        }
    }
}
