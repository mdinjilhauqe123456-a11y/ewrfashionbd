package com.example.model

import java.net.URI
import java.util.Locale

object UrlUtils {

  private val ipv4Regex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")
  private val hostRegex = Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")

  fun normalizeUrl(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return ""
    val lower = trimmed.lowercase(Locale.US)
    return when {
      lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
      lower.startsWith("localhost") || ipv4Regex.matches(lower) -> "http://$trimmed"
      else -> "https://$trimmed"
    }
  }

  fun isValidWebUrl(rawInput: String): Boolean {
    val normalized = normalizeUrl(rawInput)
    if (normalized.isEmpty()) return false
    val uri = runCatching { URI(normalized) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
    if (scheme != "http" && scheme != "https") return false
    val host = uri.host ?: return false
    if (host.equals("localhost", ignoreCase = true)) return true
    if (ipv4Regex.matches(host)) return true
    return hostRegex.matches(host)
  }

  fun extractHost(url: String): String {
    val normalized = normalizeUrl(url)
    return runCatching {
      URI(normalized).host?.removePrefix("www.")?.ifBlank { normalized } ?: normalized
    }.getOrDefault(normalized)
  }

  fun deriveDisplayName(url: String): String {
    val host = extractHost(url)
    val base = host.substringBefore('.').ifBlank { host }
    return base.replaceFirstChar {
      if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
    }
  }

  fun isSecureHttps(url: String): Boolean =
    url.trim().lowercase(Locale.US).startsWith("https://")

  fun isExternalMessagingUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return false
    val uri = parseLenientUri(trimmed) ?: return false
    val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
    if (scheme == "about" || scheme == "data" || scheme == "blob" || scheme == "javascript" || scheme == "file") {
      return false
    }
    if (scheme != "http" && scheme != "https") {
      return true
    }
    val host = uri.host?.lowercase(Locale.US) ?: return false
    val path = uri.path?.lowercase(Locale.US).orEmpty()
    if (
      host == "wa.me" ||
      host == "api.whatsapp.com" ||
      host == "web.whatsapp.com" ||
      host == "chat.whatsapp.com" ||
      host == "whatsapp.com" ||
      host == "www.whatsapp.com"
    ) {
      return true
    }
    if (
      host == "m.me" ||
      host == "www.m.me" ||
      host == "messenger.com" ||
      host == "www.messenger.com" ||
      host == "l.messenger.com"
    ) {
      return true
    }
    if (
      (host == "facebook.com" || host == "www.facebook.com" || host == "m.facebook.com" || host == "fb.com") &&
      (path.startsWith("/msg") || path.startsWith("/messages"))
    ) {
      return true
    }
    if (host == "t.me" || host == "telegram.me") {
      return true
    }
    return false
  }

  fun buildWhatsAppDeepLinkUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return null
    val uri = parseLenientUri(trimmed) ?: return null
    val scheme = uri.scheme?.lowercase(Locale.US) ?: return null
    if (scheme == "whatsapp") return trimmed
    if (scheme != "http" && scheme != "https") return null

    val host = uri.host?.lowercase(Locale.US) ?: return null
    val path = uri.path.orEmpty()
    val rawQuery = uri.rawQuery?.takeIf { it.isNotBlank() }

    if (host == "wa.me") {
      val segment = path.trim('/').trim()
      if (segment.isEmpty()) {
        return if (rawQuery != null) "whatsapp://send?$rawQuery" else "whatsapp://send"
      }
      val digitsOnly = segment.removePrefix("+")
      if (digitsOnly.length in 7..15 && digitsOnly.all { it.isDigit() }) {
        val query =
          if (rawQuery != null) "phone=$digitsOnly&$rawQuery"
          else "phone=$digitsOnly"
        return "whatsapp://send?$query"
      }
      return null
    }

    if ((host == "api.whatsapp.com" || host == "web.whatsapp.com") && path.lowercase(Locale.US).trimEnd('/') == "/send") {
      return if (rawQuery != null) "whatsapp://send?$rawQuery" else "whatsapp://send"
    }

    return null
  }

  private fun parseLenientUri(rawUrl: String): URI? =
    runCatching { URI(rawUrl) }.getOrElse {
      runCatching { URI(rawUrl.replace(" ", "%20")) }.getOrNull()
    }
}
