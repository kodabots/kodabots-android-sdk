package ai.koda.mobile.core_shared.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebNavigationPolicyTest {
    private val baseUrl = "https://web.eu-pl.koda.ai"

    private fun resolve(
        url: String,
        isForMainFrame: Boolean = true,
        hasGesture: Boolean = false,
        baseUrl: String = this.baseUrl
    ) = WebNavigationPolicy.resolve(url, isForMainFrame, hasGesture, baseUrl)

    @Test
    fun blobUrlStaysInWebViewInEveryFrame() {
        val blobUrl = "blob:https://web.eu-pl.koda.ai/8f1c2a3b-0000-4000-8000-000000000000"

        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve(blobUrl))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve(blobUrl, isForMainFrame = false))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("blob:", isForMainFrame = false))
    }

    @Test
    fun dataAndAboutUrlsStayInWebView() {
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("data:text/html;base64,PGgxPkhpPC9oMT4="))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("about:blank", isForMainFrame = false))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("ABOUT:srcdoc", isForMainFrame = false))
    }

    @Test
    fun scriptAndLocalSchemesAreBlockedEvenAfterUserGesture() {
        assertEquals(WebNavigationAction.BLOCK, resolve("javascript:alert(1)", hasGesture = true))
        assertEquals(WebNavigationAction.BLOCK, resolve("JavaScript:alert(1)", isForMainFrame = false))
        assertEquals(WebNavigationAction.BLOCK, resolve("file:///data/data/app/shared_prefs/prefs.xml", hasGesture = true))
        assertEquals(WebNavigationAction.BLOCK, resolve("content://com.example.provider/secret", hasGesture = true))
    }

    @Test
    fun onlyScriptAndLocalSchemesAreReportedAsBlocked() {
        assertTrue(WebNavigationPolicy.isBlocked("javascript:alert(1)"))
        assertTrue(WebNavigationPolicy.isBlocked("FILE:///sdcard/photo.jpg"))
        assertTrue(WebNavigationPolicy.isBlocked("content://com.example.provider/secret"))
        assertFalse(WebNavigationPolicy.isBlocked("https://www.example.com/"))
        assertFalse(WebNavigationPolicy.isBlocked("mailto:kontakt@example.com"))
        assertFalse(WebNavigationPolicy.isBlocked("www.example.com"))
    }

    @Test
    fun baseUrlStaysInWebView() {
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("https://web.eu-pl.koda.ai"))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("https://web.eu-pl.koda.ai/mobile/v1/?token=abc"))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("HTTPS://WEB.EU-PL.KODA.AI/mobile/v1/"))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("https://web.eu-pl.koda.ai?token=abc"))
        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("https://web.eu-pl.koda.ai/form", isForMainFrame = false))
    }

    @Test
    fun lookalikeHostOfBaseUrlIsNotTreatedAsChatPage() {
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://web.eu-pl.koda.ai.evil.com/"))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://web.eu-pl.koda.ai@evil.com/"))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://web.eu-pl.koda.ai:8443/"))
        assertEquals(WebNavigationAction.BLOCK, resolve("https://web.eu-pl.koda.ai.evil.com/", isForMainFrame = false))
    }

    @Test
    fun customBaseUrlWithPathIsMatchedOnPathBoundary() {
        val customBaseUrl = "https://staging.example.com/mobile/v1"

        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("https://staging.example.com/mobile/v1/?token=abc", baseUrl = customBaseUrl))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://staging.example.com/mobile/v10/", baseUrl = customBaseUrl))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://web.eu-pl.koda.ai/mobile/v1/", baseUrl = customBaseUrl))
    }

    @Test
    fun customBaseUrlEndingWithSlashIsRespected() {
        val customBaseUrl = "https://staging.example.com/mobile/v1/"

        assertEquals(WebNavigationAction.LOAD_IN_WEBVIEW, resolve("https://staging.example.com/mobile/v1/?token=abc", baseUrl = customBaseUrl))
    }

    @Test
    fun emptyBaseUrlNeverMatches() {
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://example.com/", baseUrl = ""))
    }

    @Test
    fun thirdPartyFrameLoadedWithoutUserGestureIsBlocked() {
        assertEquals(WebNavigationAction.BLOCK, resolve("https://www.youtube.com/embed/abc", isForMainFrame = false))
        assertEquals(WebNavigationAction.BLOCK, resolve("tel:+48123456789", isForMainFrame = false))
        assertEquals(WebNavigationAction.BLOCK, resolve("kodaunknown://x", isForMainFrame = false))
    }

    @Test
    fun linkClickedInsideFrameOpensExternally() {
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://www.example.com/", isForMainFrame = false, hasGesture = true))
        assertEquals(WebNavigationAction.DIAL, resolve("tel:+48123456789", isForMainFrame = false, hasGesture = true))
    }

    @Test
    fun telUrlOpensDialer() {
        assertEquals(WebNavigationAction.DIAL, resolve("tel:+48123456789"))
        assertEquals(WebNavigationAction.DIAL, resolve("TEL:123", hasGesture = true))
    }

    @Test
    fun urlStartingWithTelButOtherSchemeIsNotDialed() {
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("telegram://resolve?domain=example"))
    }

    @Test
    fun externalMainFrameUrlOpensExternally() {
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://www.example.com/promocje", hasGesture = true))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("https://www.example.com/promocje"))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("mailto:kontakt@example.com"))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("intent://scan/#Intent;scheme=zxing;end"))
    }

    @Test
    fun urlWithoutSchemeOpensExternally() {
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve("www.example.com"))
        assertEquals(WebNavigationAction.OPEN_EXTERNALLY, resolve(""))
    }
}
