package com.example.core.system

/**
 * Extractor heurístico local de códigos OTP / 2FA sin envío de datos externos.
 * Solo extrae códigos cuando hay contexto explícito de verificación para evitar falsos positivos
 * con precios, horas, fechas o números de teléfono.
 */
object OtpCodeExtractor {

    private val CONTEXT_KEYWORDS = listOf(
        "código",
        "codigo",
        "verificación",
        "verificacion",
        "verifica",
        "verify",
        "verification",
        "otp",
        "2fa",
        "clave",
        "pin",
        "token",
        "autenticación",
        "autenticacion",
        "acceso",
        "one-time",
        "passcode",
        "security code",
        "seguridad",
        "confirmación",
        "confirmacion",
        "inicio de sesión",
        "iniciar sesión",
        "login",
    )

    private val PREFIXED_CODE_REGEX = Regex(
        """(?i)(?:c[oó]digo|code|otp|pin|clave|token|passcode)\s*(?:de\s+\w+\s*)?(?:es|:|#|-|→)?\s*([0-9]{4,8}|[A-Z0-9]{3,4}-[A-Z0-9]{3,4})\b""",
    )

    private val GOOGLE_PREFIX_REGEX = Regex("""\bG-(\d{4,8})\b""")

    private val STANDALONE_NUMERIC_REGEX = Regex("""(?<![+\d.,:/-])\b(\d{4,8})\b(?![.,]\d|\s*(?:€|\$|eur|usd|gbp|km|m|kg|g|mb|gb|%|hrs?|min|s))""")

    private val REJECT_CURRENCY_OR_PHONE = Regex("""(\+\d{2,3}[\s-]?\d{6,}|\d{1,2}:\d{2}|[€$£]\s*\d|\d+[.,]\d{2}\s*[€$£])""")

    fun extractOtpCode(sender: String, message: String): String? {
        if (message.isBlank()) return null
        val combined = "$sender $message".lowercase()
        val hasContext = CONTEXT_KEYWORDS.any { keyword -> combined.contains(keyword) }
        if (!hasContext) return null

        // Google-style G-123456
        GOOGLE_PREFIX_REGEX.find(message)?.let { match ->
            return match.groupValues[1]
        }

        // Direct "código: 482910", "Login code: 915-382", or "OTP is 123456"
        PREFIXED_CODE_REGEX.find(message)?.let { match ->
            val raw = match.groupValues[1].trim()
            val normalized = if (raw.contains('-') && raw.all { it.isDigit() || it == '-' }) {
                raw.replace("-", "")
            } else {
                raw
            }
            if (!isLikelyYearOrFalsePositive(normalized, message)) {
                return normalized
            }
        }

        // Hyphenated numeric OTP like 482-910
        val hyphenOtp = Regex("""\b(\d{3})-(\d{3})\b""").find(message)
        if (hyphenOtp != null) {
            return hyphenOtp.groupValues[1] + hyphenOtp.groupValues[2]
        }

        // Clean message from obvious times/phones/currencies before scanning standalone digits
        val sanitized = REJECT_CURRENCY_OR_PHONE.replace(message, " ")
        val candidates = STANDALONE_NUMERIC_REGEX.findAll(sanitized)
            .map { it.groupValues[1] }
            .filterNot { isLikelyYearOrFalsePositive(it, message) }
            .toList()

        // Prefer 6-digit OTPs, then 5/4/7/8
        return candidates.firstOrNull { it.length == 6 } ?: candidates.firstOrNull()
    }

    private fun isLikelyYearOrFalsePositive(token: String, fullMessage: String): Boolean {
        val digitsOnly = token.filter { it.isDigit() }
        if (digitsOnly.length == 4) {
            val year = digitsOnly.toIntOrNull()
            if (year != null && year in 1990..2035 && !fullMessage.contains("pin", ignoreCase = true) && !fullMessage.contains("otp", ignoreCase = true)) {
                // Reject bare years like "Copyright 2026" unless preceded cleanly
                val idx = fullMessage.indexOf(token)
                if (idx > 0) {
                    val prefixWindow = fullMessage.substring((idx - 16).coerceAtLeast(0), idx).lowercase()
                    if (prefixWindow.contains("año") || prefixWindow.contains("year") || prefixWindow.contains("/")) {
                        return true
                    }
                }
            }
        }
        return false
    }
}
