package com.example.util

import com.example.data.model.ParsedQrResult
import com.example.data.model.QrDetailField
import com.example.data.model.QrKind
import java.net.URI

object QrParser {

    private val blockedSchemes = setOf("javascript", "data", "file", "vbscript", "intent", "content", "blob")
    private val knownShorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly",
        "cutt.ly", "rb.gy", "shorturl.at", "rebrand.ly", "lnkd.in", "qr.ae"
    )
    private val bareDomainRegex = Regex("""^([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(/.*)?$""")
    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    fun parse(rawInput: String): ParsedQrResult {
        val raw = rawInput.trim()
        val lower = raw.lowercase()

        // 1. Block dangerous schemes immediately
        val schemePrefix = lower.substringBefore(":", missingDelimiterValue = "")
        if (raw.contains(":") && schemePrefix in blockedSchemes) {
            return ParsedQrResult(
                raw = raw,
                kind = QrKind.UNSAFE,
                typeLabel = "Esquema bloqueado",
                primaryDisplay = schemePrefix.uppercase(),
                secondaryDisplay = "No se permite abrir este tipo de enlace.",
                openUri = null,
                scheme = schemePrefix,
                isBlockedScheme = true,
                localWarnings = listOf(
                    "El esquema «$schemePrefix:» puede ejecutar acciones peligrosas o acceder a archivos locales."
                )
            )
        }

        // 2. Wi-Fi configuration
        if (lower.startsWith("wifi:")) {
            return parseWifi(raw)
        }

        // 3. vCard Contact
        if (lower.startsWith("begin:vcard")) {
            return parseVCard(raw)
        }

        // 4. Email
        if (lower.startsWith("mailto:") || lower.startsWith("matmsg:")) {
            return parseEmail(raw)
        }

        // 5. Phone
        if (lower.startsWith("tel:")) {
            val number = raw.substring(4).trim()
            return ParsedQrResult(
                raw = raw,
                kind = QrKind.PHONE,
                typeLabel = "Número telefónico",
                primaryDisplay = number,
                openUri = "tel:$number",
                scheme = "tel",
                details = listOf(QrDetailField("Teléfono", number, copyable = true))
            )
        }

        // 6. SMS
        if (lower.startsWith("smsto:") || lower.startsWith("sms:")) {
            val bodyAfterScheme = raw.substringAfter(":")
            val parts = bodyAfterScheme.split(":", limit = 2)
            val number = parts.getOrElse(0) { "" }.trim()
            val message = parts.getOrElse(1) { "" }.trim()
            val details = buildList {
                if (number.isNotEmpty()) add(QrDetailField("Número", number, copyable = true))
                if (message.isNotEmpty()) add(QrDetailField("Mensaje", message, copyable = true))
            }
            return ParsedQrResult(
                raw = raw,
                kind = QrKind.SMS,
                typeLabel = "Mensaje SMS",
                primaryDisplay = number.ifEmpty { "SMS" },
                secondaryDisplay = message.ifEmpty { null },
                openUri = "smsto:$number" + if (message.isNotEmpty()) "?body=${java.net.URLEncoder.encode(message, "UTF-8")}" else "",
                scheme = "smsto",
                details = details
            )
        }

        // 7. Geo location
        if (lower.startsWith("geo:")) {
            val coords = raw.substring(4).substringBefore("?").trim()
            return ParsedQrResult(
                raw = raw,
                kind = QrKind.GEO,
                typeLabel = "Ubicación geográfica",
                primaryDisplay = coords,
                secondaryDisplay = "Coordenadas de mapa",
                openUri = raw,
                scheme = "geo",
                details = listOf(QrDetailField("Coordenadas", coords, copyable = true))
            )
        }

        // 8. Web URL (explicit http/https or bare domain)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return parseWebUrl(raw, raw)
        }
        if (!raw.contains(" ") && bareDomainRegex.matches(raw)) {
            return parseWebUrl(raw, "https://$raw")
        }

        // 9. Plain text fallback
        return ParsedQrResult(
            raw = raw,
            kind = QrKind.TEXT,
            typeLabel = "Texto plano",
            primaryDisplay = raw.take(120),
            secondaryDisplay = if (raw.length > 120) "${raw.length} caracteres en total" else null,
            openUri = null
        )
    }

    private fun parseWebUrl(raw: String, candidateUrl: String): ParsedQrResult {
        return try {
            val uri = URI(candidateUrl)
            val scheme = uri.scheme?.lowercase() ?: "https"
            val host = uri.host?.lowercase()
            val isHttps = scheme == "https"
            val pathAndQuery = buildString {
                if (!uri.rawPath.isNullOrEmpty() && uri.rawPath != "/") append(uri.rawPath)
                if (!uri.rawQuery.isNullOrEmpty()) append("?${uri.rawQuery}")
                if (!uri.rawFragment.isNullOrEmpty()) append("#${uri.rawFragment}")
            }.ifEmpty { null }

            val warnings = mutableListOf<String>()
            if (!isHttps) {
                warnings.add("El enlace usa HTTP sin cifrado. Evita ingresar contraseñas o datos personales.")
            }
            if (!uri.userInfo.isNullOrEmpty()) {
                warnings.add("La URL contiene credenciales o «@» antes del dominio, técnica común para ocultar el sitio real.")
            }
            if (host != null) {
                if (host.contains("xn--")) {
                    warnings.add("El dominio utiliza caracteres internacionales (Punycode) que pueden imitar sitios legítimos.")
                }
                if (ipv4Regex.matches(host)) {
                    warnings.add("El enlace apunta directamente a una dirección IP en lugar de un dominio conocido.")
                }
                if (host in knownShorteners) {
                    warnings.add("Es un enlace acortado; el destino final puede ser diferente al mostrado.")
                }
                val subdomains = host.split(".")
                if (subdomains.size >= 5) {
                    warnings.add("El dominio tiene demasiados subdominios, lo que podría intentar ocultar la dirección real.")
                }
            }

            ParsedQrResult(
                raw = raw,
                kind = QrKind.URL,
                typeLabel = if (isHttps) "Enlace web · HTTPS" else "Enlace web · HTTP",
                primaryDisplay = host ?: candidateUrl,
                secondaryDisplay = pathAndQuery,
                openUri = candidateUrl,
                host = host,
                scheme = scheme,
                isHttps = isHttps,
                localWarnings = warnings
            )
        } catch (_: Exception) {
            ParsedQrResult(
                raw = raw,
                kind = QrKind.TEXT,
                typeLabel = "Texto plano",
                primaryDisplay = raw.take(120),
                openUri = null
            )
        }
    }

    private fun parseWifi(raw: String): ParsedQrResult {
        val body = raw.substring(5)
        var ssid = ""
        var auth = "NOPASS"
        var password = ""
        var hidden = false

        val regex = Regex("""([TSPH]):((?:\\.|[^;])*);""")
        regex.findAll(body).forEach { match ->
            val key = match.groupValues[1].uppercase()
            val value = unescapeQr(match.groupValues[2])
            when (key) {
                "S" -> ssid = value
                "T" -> auth = value.ifEmpty { "NOPASS" }
                "P" -> password = value
                "H" -> hidden = value.equals("true", ignoreCase = true)
            }
        }

        val details = buildList {
            add(QrDetailField("Red (SSID)", ssid.ifEmpty { "Sin nombre" }, copyable = ssid.isNotEmpty()))
            add(QrDetailField("Seguridad", if (auth.equals("nopass", true)) "Abierta" else auth))
            if (password.isNotEmpty()) add(QrDetailField("Contraseña", password, copyable = true))
            if (hidden) add(QrDetailField("Visibilidad", "Red oculta"))
        }

        return ParsedQrResult(
            raw = raw,
            kind = QrKind.WIFI,
            typeLabel = "Red Wi-Fi",
            primaryDisplay = ssid.ifEmpty { "Red Wi-Fi" },
            secondaryDisplay = if (password.isNotEmpty()) "Seguridad $auth · Clave disponible" else "Red sin contraseña",
            openUri = null,
            wifiPassword = password.ifEmpty { null },
            details = details
        )
    }

    private fun parseVCard(raw: String): ParsedQrResult {
        var name = ""
        var phone = ""
        var email = ""
        var org = ""
        var url = ""

        raw.lines().forEach { line ->
            val upper = line.uppercase()
            when {
                upper.startsWith("FN:") -> name = line.substringAfter(":").trim()
                upper.startsWith("ORG:") -> org = line.substringAfter(":").trim()
                upper.startsWith("TEL") && line.contains(":") -> if (phone.isEmpty()) phone = line.substringAfter(":").trim()
                upper.startsWith("EMAIL") && line.contains(":") -> if (email.isEmpty()) email = line.substringAfter(":").trim()
                upper.startsWith("URL") && line.contains(":") -> if (url.isEmpty()) url = line.substringAfter(":").trim()
            }
        }

        val safeUrl = url.takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
        val host = safeUrl?.let { runCatching { URI(it).host?.lowercase() }.getOrNull() }

        val details = buildList {
            if (name.isNotEmpty()) add(QrDetailField("Nombre", name, copyable = true))
            if (org.isNotEmpty()) add(QrDetailField("Organización", org))
            if (phone.isNotEmpty()) add(QrDetailField("Teléfono", phone, copyable = true))
            if (email.isNotEmpty()) add(QrDetailField("Correo", email, copyable = true))
            if (safeUrl != null) add(QrDetailField("Sitio web", safeUrl, copyable = true))
        }

        return ParsedQrResult(
            raw = raw,
            kind = QrKind.VCARD,
            typeLabel = "Contacto (vCard)",
            primaryDisplay = name.ifEmpty { org.ifEmpty { "Contacto" } },
            secondaryDisplay = listOfNotNull(phone.ifEmpty { null }, email.ifEmpty { null }).joinToString(" · ").ifEmpty { null },
            openUri = safeUrl,
            host = host,
            isHttps = safeUrl?.startsWith("https://", true) == true,
            details = details
        )
    }

    private fun parseEmail(raw: String): ParsedQrResult {
        val lower = raw.lowercase()
        var address = ""
        var subject = ""
        var body = ""

        if (lower.startsWith("mailto:")) {
            val rest = raw.substring(7)
            address = rest.substringBefore("?").trim()
            val query = rest.substringAfter("?", missingDelimiterValue = "")
            query.split("&").forEach { pair ->
                val k = pair.substringBefore("=").lowercase()
                val v = runCatching { java.net.URLDecoder.decode(pair.substringAfter("=", ""), "UTF-8") }.getOrDefault("")
                if (k == "subject") subject = v
                if (k == "body") body = v
            }
        } else {
            val bodyAfter = raw.substring(7)
            Regex("""(TO|SUB|BODY):((?:\\.|[^;])*);""", RegexOption.IGNORE_CASE).findAll(bodyAfter).forEach { m ->
                when (m.groupValues[1].uppercase()) {
                    "TO" -> address = unescapeQr(m.groupValues[2])
                    "SUB" -> subject = unescapeQr(m.groupValues[2])
                    "BODY" -> body = unescapeQr(m.groupValues[2])
                }
            }
        }

        val details = buildList {
            if (address.isNotEmpty()) add(QrDetailField("Para", address, copyable = true))
            if (subject.isNotEmpty()) add(QrDetailField("Asunto", subject))
            if (body.isNotEmpty()) add(QrDetailField("Mensaje", body))
        }

        return ParsedQrResult(
            raw = raw,
            kind = QrKind.EMAIL,
            typeLabel = "Correo electrónico",
            primaryDisplay = address.ifEmpty { "Correo" },
            secondaryDisplay = subject.ifEmpty { null },
            openUri = if (address.isNotEmpty()) "mailto:$address" else null,
            scheme = "mailto",
            details = details
        )
    }

    private fun unescapeQr(value: String): String {
        return value
            .replace("\\;", ";")
            .replace("\\:", ":")
            .replace("\\,", ",")
            .replace("\\\\", "\\")
    }
}
