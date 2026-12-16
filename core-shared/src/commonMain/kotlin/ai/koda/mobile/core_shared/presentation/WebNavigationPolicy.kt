package ai.koda.mobile.core_shared.presentation

internal enum class WebNavigationAction {
    LOAD_IN_WEBVIEW,
    BLOCK,
    DIAL,
    OPEN_EXTERNALLY,
}

internal object WebNavigationPolicy {
    private val webViewInternalSchemes = setOf("blob", "data", "about")
    private val blockedSchemes = setOf("javascript", "file", "content")
    private const val DIAL_SCHEME = "tel"
    private const val BASE_URL_BOUNDARY_CHARS = "/?#"

    fun resolve(
        url: String,
        isForMainFrame: Boolean,
        hasGesture: Boolean,
        baseUrl: String
    ): WebNavigationAction {
        val scheme = schemeOf(url)

        return when {
            isBlocked(url) -> WebNavigationAction.BLOCK
            scheme in webViewInternalSchemes -> WebNavigationAction.LOAD_IN_WEBVIEW
            isWithinBaseUrl(url, baseUrl) -> WebNavigationAction.LOAD_IN_WEBVIEW
            !isForMainFrame && !hasGesture -> WebNavigationAction.BLOCK
            scheme == DIAL_SCHEME -> WebNavigationAction.DIAL
            else -> WebNavigationAction.OPEN_EXTERNALLY
        }
    }

    fun isBlocked(url: String): Boolean = schemeOf(url) in blockedSchemes

    private fun schemeOf(url: String): String? {
        val separatorIndex = url.indexOf(':')
        if (separatorIndex <= 0) {
            return null
        }

        return url.substring(0, separatorIndex).trim().lowercase()
    }

    private fun isWithinBaseUrl(url: String, baseUrl: String): Boolean {
        if (baseUrl.isEmpty() || !url.startsWith(baseUrl, ignoreCase = true)) {
            return false
        }

        if (url.length == baseUrl.length || baseUrl.endsWith("/")) {
            return true
        }

        return url[baseUrl.length] in BASE_URL_BOUNDARY_CHARS
    }
}
