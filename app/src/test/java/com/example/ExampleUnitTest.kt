package com.example

import com.example.model.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun urlNormalization_addsHttpsForDomains() {
    assertEquals("https://example.com", UrlUtils.normalizeUrl("example.com"))
    assertEquals("https://example.com/shop", UrlUtils.normalizeUrl("  https://example.com/shop  "))
    assertEquals("http://localhost:3000", UrlUtils.normalizeUrl("localhost:3000"))
    assertEquals("http://192.168.1.10:8080", UrlUtils.normalizeUrl("192.168.1.10:8080"))
  }

  @Test
  fun httpsCheck_detectsSecureUrls() {
    assertTrue(UrlUtils.isSecureHttps("https://mywebsite.com"))
    assertFalse(UrlUtils.isSecureHttps("http://mywebsite.com"))
  }

  @Test
  fun deriveDisplayName_extractsReadableName() {
    assertEquals("Example", UrlUtils.deriveDisplayName("https://www.example.com/blog"))
  }

  @Test
  fun blogspotUrlWithQuery_isValidAndSecure() {
    val siteUrl = "https://ewrfashionbd.blogspot.com/?m=1"
    assertTrue(UrlUtils.isValidWebUrl(siteUrl))
    assertTrue(UrlUtils.isSecureHttps(siteUrl))
    assertEquals("ewrfashionbd.blogspot.com", UrlUtils.extractHost(siteUrl))
  }
}
