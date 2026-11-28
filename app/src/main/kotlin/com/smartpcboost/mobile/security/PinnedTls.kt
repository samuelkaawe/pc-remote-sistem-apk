package com.smartpcboost.mobile.security

import okhttp3.OkHttpClient
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

/**
 * O PC usa certificado autoassinado. Em vez de confiar em qualquer certificado,
 * aceitamos SOMENTE aquele cujo SHA-256 (DER) veio no QR Code do pareamento.
 * Como o certificado exato é fixado, a verificação de hostname (um IP local) é dispensável.
 */
object PinnedTls {
    fun sha256Hex(der: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(der).joinToString("") { "%02x".format(it) }

    fun client(pinnedFingerprintHex: String, readTimeoutSec: Long = 30): OkHttpClient {
        val pin = pinnedFingerprintHex.lowercase()
        val tm = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) =
                throw CertificateException("Não usado")

            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                val got = sha256Hex(chain[0].encoded)
                if (!MessageDigest.isEqual(got.toByteArray(), pin.toByteArray()))
                    throw CertificateException("Certificado diferente do computador pareado")
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val ctx = SSLContext.getInstance("TLS").apply { init(null, arrayOf(tm), SecureRandom()) }
        return OkHttpClient.Builder()
            .sslSocketFactory(ctx.socketFactory, tm)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()
    }
}
