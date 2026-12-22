package com.example.util

import com.example.data.model.SafetyLevel
import com.example.data.model.SafetySourceResult
import com.example.data.model.SourceCheckStatus
import com.example.data.model.UrlSafetyReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object UrlSafetyChecker {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val safeHostRegex = Regex("""^[a-zA-Z0-9.-]+$""")

    suspend fun checkHostSafety(
        host: String?,
        isHttps: Boolean,
        isBlockedScheme: Boolean,
        localWarnings: List<String>,
        isOnline: Boolean
    ): UrlSafetyReport = withContext(Dispatchers.IO) {
        if (isBlockedScheme) {
            return@withContext UrlSafetyReport(
                level = SafetyLevel.DANGER,
                sourcesQueried = 0,
                sourcesClean = 0,
                sources = emptyList(),
                reasons = localWarnings.ifEmpty {
                    listOf("El enlace utiliza un esquema potencialmente peligroso.")
                }
            )
        }

        val normalizedHost = host?.trim()?.lowercase()?.trimEnd('.')
        val reasons = localWarnings.toMutableList()

        if (normalizedHost.isNullOrEmpty()) {
            return@withContext UrlSafetyReport(
                level = if (reasons.isEmpty()) SafetyLevel.UNKNOWN else SafetyLevel.WARNING,
                sourcesQueried = 0,
                sourcesClean = 0,
                sources = emptyList(),
                reasons = reasons
            )
        }

        val isLocalOrIp = isLocalOrPrivateHost(normalizedHost) || ipv4Regex.matches(normalizedHost) || normalizedHost.contains(":")
        if (isLocalOrIp || !safeHostRegex.matches(normalizedHost) || !normalizedHost.contains(".")) {
            return@withContext UrlSafetyReport(
                level = SafetyLevel.WARNING,
                sourcesQueried = 0,
                sourcesClean = 0,
                sources = emptyList(),
                reasons = reasons.ifEmpty {
                    listOf("La dirección apunta a una red local o IP numérica sin dominio verificable.")
                }
            )
        }

        if (!isOnline) {
            return@withContext UrlSafetyReport(
                level = if (reasons.isNotEmpty() || !isHttps) SafetyLevel.WARNING else SafetyLevel.UNKNOWN,
                sourcesQueried = 0,
                sourcesClean = 0,
                sources = listOf(
                    SafetySourceResult(
                        name = "Cloudflare Security DNS",
                        status = SourceCheckStatus.UNAVAILABLE,
                        detail = "Sin conexión"
                    ),
                    SafetySourceResult(
                        name = "Quad9 Threat Protection",
                        status = SourceCheckStatus.UNAVAILABLE,
                        detail = "Sin conexión"
                    )
                ),
                reasons = reasons
            )
        }

        val encodedHost = URLEncoder.encode(normalizedHost, "UTF-8")

        val cloudflareDeferred = async {
            queryCloudflareSecurityDns(encodedHost)
        }
        val quad9Deferred = async {
            queryQuad9SecurityDns(encodedHost)
        }

        val results = listOf(cloudflareDeferred.await(), quad9Deferred.await())
        val queried = results.count { it.status != SourceCheckStatus.UNAVAILABLE }
        val clean = results.count { it.status == SourceCheckStatus.CLEAN }
        val flagged = results.filter { it.status == SourceCheckStatus.FLAGGED }

        flagged.forEach { source ->
            reasons.add("${source.name} marcó este dominio como bloqueado o riesgoso.")
        }

        val level = when {
            flagged.isNotEmpty() -> SafetyLevel.DANGER
            reasons.isNotEmpty() -> SafetyLevel.WARNING
            queried > 0 && clean == queried -> SafetyLevel.SAFE
            else -> SafetyLevel.UNKNOWN
        }

        UrlSafetyReport(
            level = level,
            sourcesQueried = queried,
            sourcesClean = clean,
            sources = results,
            reasons = reasons.distinct()
        )
    }

    private fun queryCloudflareSecurityDns(encodedHost: String): SafetySourceResult {
        val url = "https://security.cloudflare-dns.com/dns-query?name=$encodedHost&type=A"
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return SafetySourceResult(
                        name = "Cloudflare Security DNS",
                        status = SourceCheckStatus.UNAVAILABLE,
                        detail = "No disponible"
                    )
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)

                // Check Cloudflare Extended DNS Errors (EDE) for security filtering (code 16/17)
                val comments = json.optJSONArray("Comment")
                var blockedByEde = false
                if (comments != null) {
                    for (i in 0 until comments.length()) {
                        val c = comments.optString(i).lowercase()
                        if (c.contains("malware") || c.contains("phish") || c.contains("blocked") || c.contains("censored")) {
                            blockedByEde = true
                            break
                        }
                    }
                }

                // Cloudflare Security (1.1.1.2) returns 0.0.0.0 when blocking malware/phishing domains
                val answers = json.optJSONArray("Answer")
                var blockedIp = false
                if (answers != null) {
                    for (i in 0 until answers.length()) {
                        val answer = answers.optJSONObject(i) ?: continue
                        val data = answer.optString("data").trim()
                        if (data == "0.0.0.0" || data == "::") {
                            blockedIp = true
                            break
                        }
                    }
                }

                if (blockedByEde || blockedIp) {
                    SafetySourceResult(
                        name = "Cloudflare Security DNS",
                        status = SourceCheckStatus.FLAGGED,
                        detail = "Bloqueado / Riesgo"
                    )
                } else {
                    SafetySourceResult(
                        name = "Cloudflare Security DNS",
                        status = SourceCheckStatus.CLEAN,
                        detail = "Sin amenazas"
                    )
                }
            }
        } catch (_: Exception) {
            SafetySourceResult(
                name = "Cloudflare Security DNS",
                status = SourceCheckStatus.UNAVAILABLE,
                detail = "No disponible"
            )
        }
    }

    private fun queryQuad9SecurityDns(encodedHost: String): SafetySourceResult {
        val url = "https://dns.quad9.net/dns-query?name=$encodedHost&type=A"
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return SafetySourceResult(
                        name = "Quad9 Threat Protection",
                        status = SourceCheckStatus.UNAVAILABLE,
                        detail = "No disponible"
                    )
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val status = json.optInt("Status", -1)
                val answers = json.optJSONArray("Answer")
                val authorities = json.optJSONArray("Authority")

                // Quad9 returns NXDOMAIN (Status 3) with empty Authority section for blocked threat domains
                // or 0.0.0.0 in Answer for certain threat feeds.
                var blockedIp = false
                if (answers != null) {
                    for (i in 0 until answers.length()) {
                        val data = answers.optJSONObject(i)?.optString("data")?.trim()
                        if (data == "0.0.0.0" || data == "::") {
                            blockedIp = true
                            break
                        }
                    }
                }

                val isBlockedNxdomain = status == 3 && (authorities == null || authorities.length() == 0)

                if (blockedIp || isBlockedNxdomain) {
                    SafetySourceResult(
                        name = "Quad9 Threat Protection",
                        status = SourceCheckStatus.FLAGGED,
                        detail = "Bloqueado / Riesgo"
                    )
                } else {
                    SafetySourceResult(
                        name = "Quad9 Threat Protection",
                        status = SourceCheckStatus.CLEAN,
                        detail = "Sin amenazas"
                    )
                }
            }
        } catch (_: Exception) {
            SafetySourceResult(
                name = "Quad9 Threat Protection",
                status = SourceCheckStatus.UNAVAILABLE,
                detail = "No disponible"
            )
        }
    }

    private fun isLocalOrPrivateHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return true
        }
        val parts = host.split(".")
        if (parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 }) {
            val a = parts[0].toInt()
            val b = parts[1].toInt()
            return a == 10 || a == 127 || (a == 192 && b == 168) ||
                (a == 172 && b in 16..31) || (a == 169 && b == 254) || a == 0
        }
        return false
    }
}
