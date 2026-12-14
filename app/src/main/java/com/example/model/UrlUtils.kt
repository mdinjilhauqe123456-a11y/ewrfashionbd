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
}
