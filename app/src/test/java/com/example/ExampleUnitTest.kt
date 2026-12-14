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
    assertFalse(UrlUtils.isExternalMessagingUrl(siteUrl))
  }

  @Test
  fun externalMessagingDetection_handlesWhatsAppMessengerAndInternalSchemes() {
    assertTrue(UrlUtils.isExternalMessagingUrl("https://wa.me/8801700000000?text=Order"))
    assertTrue(UrlUtils.isExternalMessagingUrl("https://api.whatsapp.com/send?phone=8801700000000&text=Hi"))
    assertTrue(UrlUtils.isExternalMessagingUrl("whatsapp://send?phone=8801700000000"))
    assertTrue(UrlUtils.isExternalMessagingUrl("https://m.me/ewrfashionbd"))
    assertTrue(UrlUtils.isExternalMessagingUrl("https://www.messenger.com/t/123456"))
    assertTrue(UrlUtils.isExternalMessagingUrl("fb-messenger://user/123456"))
    assertTrue(UrlUtils.isExternalMessagingUrl("tel:+8801700000000"))

    assertFalse(UrlUtils.isExternalMessagingUrl("https://ewrfashionbd.blogspot.com/2026/01/hoodie.html"))
    assertFalse(UrlUtils.isExternalMessagingUrl("about:blank"))
    assertFalse(UrlUtils.isExternalMessagingUrl("javascript:void(0)"))
  }

  @Test
  fun whatsAppDeepLinkBuilder_preservesPhoneAndPrefilledOrderText() {
    assertEquals(
      "whatsapp://send?phone=8801712345678&text=Order%3A%20Hoodie%0APrice%3A%20850",
      UrlUtils.buildWhatsAppDeepLinkUrl(
        "https://wa.me/+8801712345678?text=Order%3A%20Hoodie%0APrice%3A%20850"
      ),
    )
    assertEquals(
      "whatsapp://send?phone=8801712345678&text=Confirm",
      UrlUtils.buildWhatsAppDeepLinkUrl(
        "https://api.whatsapp.com/send?phone=8801712345678&text=Confirm"
      ),
    )
    assertEquals(
      "whatsapp://send?phone=8801712345678",
      UrlUtils.buildWhatsAppDeepLinkUrl("https://wa.me/8801712345678"),
    )
    assertEquals(null, UrlUtils.buildWhatsAppDeepLinkUrl("https://m.me/ewrfashionbd"))
  }
}
