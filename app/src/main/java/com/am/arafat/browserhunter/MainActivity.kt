package com.am.arafat.browserhunter

import android.app.Activity
import android.app.DownloadManager
import android.os.Environment
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.PermissionRequest
import android.webkit.GeolocationPermissions
import androidx.webkit.WebViewClientCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.SafeBrowsingResponseCompat
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import android.speech.tts.TextToSpeech
import java.io.File
import androidx.webkit.WebViewFeature
import androidx.webkit.WebSettingsCompat
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : Activity() {
    private lateinit var address: EditText
    private var pageLoading = false
    private var activityResumed = false
    private lateinit var home: View
    private lateinit var container: FrameLayout
    private var browser: WebView? = null
    private var darkPages = false
    private var desktop = false
    private var images = true
    private val adCount = AtomicInteger()
    private val trackerCount = AtomicInteger()
    private val threatCount = AtomicInteger()
    private val redirectCount = AtomicInteger()
    // Memory-only exact-origin exception. Threat and transport protections never consult it.
    private val compatibilityExceptions = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var activeCompatibilityOrigin: String? = null
    // Publish both domain sets as one immutable generation for request-thread consistency.
    @Volatile private var shieldDomainIndex = ShieldDomainIndex(emptySet(), emptySet(), 0L)
    private val downloadedShieldDomainCount: Int get() = shieldDomainIndex.threatCount
    private fun shieldEnabled(): Boolean = prefs.getBoolean("shield_enabled", true)
    private fun shieldAutoMode(): Boolean = prefs.getBoolean("shield_auto_mode", false)
    private fun sourceEnabled(index: Int): Boolean = prefs.getBoolean("shield_source_enabled_$index", true)
    @Volatile private var effectiveShieldModeSnapshot: String = "normal"

    /**
     * Resolve preferences and network state only at navigation/settings boundaries.
     * WebView calls shouldInterceptRequest on a resource-request thread, so that
     * hot path must read one volatile value rather than query Android services
     * and SharedPreferences for every image/script request.
     */
    private fun refreshEffectiveShieldMode() {
        val unmetered = try {
            val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            manager?.isActiveNetworkMetered == false
        } catch (_: Exception) {
            false
        }
        effectiveShieldModeSnapshot = ShieldModePolicy.resolve(
            enabled = shieldEnabled(),
            autoMode = shieldAutoMode(),
            manualMode = activeShieldMode,
            unmetered = unmetered
        )
    }

    private fun effectiveShieldMode(): String = effectiveShieldModeSnapshot
    private val prefs by lazy { getSharedPreferences("browser_hunter_data", Context.MODE_PRIVATE) }
    private val history = mutableListOf<String>()
    private val bookmarks = linkedSetOf<String>()
    private var speech: TextToSpeech? = null
    private var speechReady = false
    private val tabs = mutableListOf<String>()
    private val recentlyClosedTabs = mutableListOf<String>()
    private var activeTab = 0
    // Keep only the active tab's opaque WebView state per tab; never retain multiple live WebViews.
    // A 64 KiB cap per tab bounds four-tab saved state well below Android's Binder transaction limit.
    private val tabWebStates = mutableMapOf<Int, Bundle>()
    private val maxTabWebStateBytes = 64 * 1024
    private var tabNavigation = TabNavigationStore.restore(null, emptyList())
    private var pendingHistoryTarget: String? = null
    private var dataSaverEnabled = false
    @Volatile private var activeShieldMode: String = "normal"
    private val dataSaverBlockedCount = AtomicInteger()
    private val defaultUserAgent by lazy { android.webkit.WebSettings.getDefaultUserAgent(this) }
    // Keep threat-list disk I/O off the UI thread on low-memory devices.
    private val shieldIo = Executors.newSingleThreadExecutor()
    @Volatile private var shieldLoadPending = false
    @Volatile private var shieldReloadRequested = false
    private var speechInitializing = false
    private var ghostMode = false
    private var normalPageBeforeGhost: String? = null
    private var pendingWebPermission: PermissionRequest? = null
    private var pendingFileChooser: ValueCallback<Array<Uri>>? = null
    private var pendingGeoCallback: GeolocationPermissions.Callback? = null
    private var pendingPermissionOrigin: String? = null
    private var pendingPermissionResources: Array<String> = emptyArray()
    private var pendingPermissionRemember = false
    private var pendingPermissionIsGeo = false
    private var backgroundAudioEnabled = false
    private var fullscreenVideoView: View? = null
    private var fullscreenVideoCallback: WebChromeClient.CustomViewCallback? = null
    private var previousSystemUiVisibility = 0
    private var ghostCleanupPending = false
    // Track the paged menu so it is dismissed before this Activity is destroyed.
    private var activeMenuDialog: AlertDialog? = null

    private data class WallpaperRenderResult(
        val bitmap: android.graphics.Bitmap,
        val palette: WallpaperPaletteResult
    )
    private val wallpaperExecutor = Executors.newSingleThreadExecutor()
    private val diagnosticsExecutor = Executors.newSingleThreadExecutor()
    private val wallpaperGeneration = AtomicInteger()
    private val wallpaperMainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    // Keep only a small processed-image cache; eviction never recycles a bitmap still displayed.
    private val wallpaperCache = object : android.util.LruCache<String, WallpaperRenderResult>(6 * 1024) {
        override fun sizeOf(key: String, value: WallpaperRenderResult): Int =
            (value.bitmap.byteCount / 1024).coerceAtLeast(1)
    }

    private val adRules = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "adnxs.com", "adform.net", "popads.net",
        "popcash.net", "exoclick.com", "trafficjunky.net", "taboola.com",
        "outbrain.com", "propellerads.com"
    )
    private val trackerRules = setOf(
        "google-analytics.com", "googletagmanager.com", "connect.facebook.net",
        "hotjar.com", "scorecardresearch.com", "quantserve.com", "clarity.ms",
        "segment.io", "mixpanel.com"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        setContentView(R.layout.activity_main)
        activeShieldMode = prefs.getString("shield_mode", "normal") ?: "normal"
        refreshEffectiveShieldMode()
        // Android 15/16 enforce edge-to-edge. Keep the bottom browser controls
        // above the IME so taps on Back/Forward/Home/Tabs/Menu still reach the app
        // while the address field has focus and the keyboard is open.
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val rootView = findViewById<View>(R.id.root)
            rootView.setOnApplyWindowInsetsListener { view, insets ->
                // API 36 enforces edge-to-edge for modern target SDKs. Keep the
                // browser header below status bars and controls above navigation/IME.
                val systemBars = insets.getInsets(android.view.WindowInsets.Type.systemBars())
                val imeBottom = insets.getInsets(android.view.WindowInsets.Type.ime()).bottom
                val bottomInset = maxOf(imeBottom, systemBars.bottom)
                view.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomInset)
                insets
            }
            rootView.requestApplyInsets()
        }
        val orderedHistory = prefs.getString("history_ordered", null)
        if (!orderedHistory.isNullOrBlank()) {
            try {
                val savedHistory = org.json.JSONArray(orderedHistory)
                for (index in 0 until savedHistory.length()) {
                    val item = savedHistory.optString(index)
                    if (item.isNotBlank()) history.add(item)
                }
            } catch (_: Exception) {
                history.addAll(prefs.getStringSet("history", emptySet()) ?: emptySet())
            }
        } else {
            // Migrate history saved by older builds; legacy StringSet order was not guaranteed.
            history.addAll(prefs.getStringSet("history", emptySet()) ?: emptySet())
        }
        bookmarks.addAll(prefs.getStringSet("bookmarks", emptySet()) ?: emptySet())
        dataSaverEnabled = prefs.getBoolean("data_saver_enabled", false)
        backgroundAudioEnabled = prefs.getBoolean("background_audio_enabled", false)
        try {
            val closed = org.json.JSONArray(prefs.getString("recently_closed_tabs", "[]") ?: "[]")
            for (i in 0 until closed.length()) closed.optString(i).takeIf { it.isNotBlank() }?.let { recentlyClosedTabs.add(it) }
        } catch (_: Exception) { recentlyClosedTabs.clear() }
        restoreOpenTabs()
        savedInstanceState?.getBundle("browser_hunter_tab_web_states")?.let { savedStates ->
            for (index in tabs.indices) {
                savedStates.getBundle(index.toString())?.let { tabWebStates[index] = Bundle(it) }
            }
        }
        refreshShieldDomains()
        if (BackgroundUpdateScheduler.isEnabled(this)) {
            BackgroundUpdateScheduler.schedule(this)
        }
        ShieldProtection.checkOnAppOpen(this)
        // Retry cleanup after a previous crash or failed deletion before allowing a new private session.
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            ghostCleanupPending = !deleteGhostProfile()
        }
        address = findViewById(R.id.addressBar)
        home = findViewById(R.id.homeContent)
        container = findViewById(R.id.webContainer)
        applySavedHomepageBackground()

        address.setOnEditorActionListener { _, action, event ->
            if (action == EditorInfo.IME_ACTION_GO ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                loadAddress(address.text.toString()); true
            } else false
        }
        findViewById<TextView>(R.id.homeTitle).setOnClickListener { focusAddress() }
        findViewById<TextView>(R.id.shieldButton).setOnClickListener { showShield() }
        findViewById<TextView>(R.id.backButton).setOnClickListener {
            if (ghostMode) {
                if (browser?.canGoBack() == true) browser?.goBack() else closeGhostProfile()
            } else if (!navigateTabHistory(-1) && browser?.visibility == View.VISIBLE) showHome()
        }
        findViewById<TextView>(R.id.forwardButton).setOnClickListener {
            if (ghostMode) { if (browser?.canGoForward() == true) browser?.goForward() }
            else navigateTabHistory(1)
        }
        findViewById<TextView>(R.id.homeButton).setOnClickListener { showHome() }
        findViewById<TextView>(R.id.menuButton).setOnClickListener { showMenu() }
        // Bind shortcut actions in Kotlin instead of deprecated android:onClick XML reflection.
        findViewById<TextView>(R.id.shortcutGoogle).setOnClickListener { openGoogle(it) }
        findViewById<TextView>(R.id.shortcutYouTube).setOnClickListener { openYouTube(it) }
        findViewById<TextView>(R.id.shortcutFacebook).setOnClickListener { openFacebook(it) }
        findViewById<TextView>(R.id.shortcutAdd).setOnClickListener { addShortcut(it) }
        val restoredActiveUrl = tabs.getOrNull(activeTab).orEmpty()
        if (!restoreActiveTabWebState()) {
            if (restoredActiveUrl.isBlank()) showHome() else loadAddress(restoredActiveUrl)
        }
    }

    private fun setPageLoading(loading: Boolean) {
        pageLoading = loading
        // Loading state is retained for the Settings panel's Refresh / Stop action.
    }

    private fun focusAddress() {
        address.requestFocus()
        address.selectAll()
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .showSoftInput(address, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun normalized(raw: String): String {
        val engine = prefs.getString("search_engine", "Google") ?: "Google"
        return SearchUrlPolicy.normalize(raw, engine)
    }

    private fun loadAddress(raw: String) {
        val url = normalized(raw)
        if (url.isBlank()) return
        val uri = Uri.parse(url)
        if (uri.scheme != "http" && uri.scheme != "https") {
            toast("Only HTTP and HTTPS pages are supported"); return
        }
        refreshEffectiveShieldMode()
        val view = ensureBrowser()
        home.visibility = View.GONE
        view.visibility = View.VISIBLE
        // Leaving an offline archive restores the full untrusted-web security baseline.
        applyUntrustedWebSettings(view)
        view.loadUrl(url)
        if (!ghostMode) {
            if (tabs.isEmpty()) {
                tabs.add(url)
                activeTab = 0
                tabNavigation = TabNavigationStore.ensureTabCount(tabNavigation, tabs.size)
            } else tabs[activeTab] = url
            persistOpenTabs()
        }
        address.setText(url)
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(address.windowToken, 0)
    }

    /** Apply strict defaults whenever untrusted internet content is loaded. */
    private fun applyUntrustedWebSettings(view: WebView) {
        view.settings.apply {
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptEnabled = prefs.getBoolean("javascript_enabled", true)
        }
    }

    private fun ensureBrowser(): WebView {
        browser?.let { return it }
        val view = WebView(this)
        if (ghostMode) {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                toast("Ghost Mode needs a newer Android System WebView. Update WebView first.")
                throw IllegalStateException("Multi-profile WebView is unavailable")
            }
            androidx.webkit.WebViewCompat.setProfile(view, GHOST_PROFILE)
        }
        view.setBackgroundColor(android.graphics.Color.BLACK)
        view.settings.javaScriptEnabled = prefs.getBoolean("javascript_enabled", true)
        view.settings.domStorageEnabled = true
        view.settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
        view.settings.loadsImagesAutomatically = images && !dataSaverEnabled
        view.settings.javaScriptCanOpenWindowsAutomatically = false
        view.settings.setSupportMultipleWindows(false)
        view.settings.mediaPlaybackRequiresUserGesture = true
        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            try { WebSettingsCompat.setSafeBrowsingEnabled(view.settings, true) } catch (_: Exception) { }
        }
        applyUntrustedWebSettings(view)
        view.settings.databaseEnabled = false
        applyDarkMode(view)
        view.setDownloadListener { url, userAgent, disposition, mimeType, _ ->
            if (ghostMode) { toast("Downloads are disabled in Ghost Mode so files are not left behind"); return@setDownloadListener }
            try {
                val downloadId = enqueueBrowserDownload(url, userAgent, disposition, mimeType, browser?.url.orEmpty())
                toast(if (downloadId >= 0) "Download added to Browser Hunter queue" else "Download could not be queued")
            } catch (e: Exception) { toast("Download failed: " + (e.message ?: "unknown error")) }
        }
        view.settings.setGeolocationEnabled(true)
        view.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: WebChromeClient.FileChooserParams
            ): Boolean {
                // A page may replace a pending chooser request; always complete the old callback.
                pendingFileChooser?.onReceiveValue(null)
                pendingFileChooser = filePathCallback
                return try {
                    startActivityForResult(fileChooserParams.createIntent(), REQUEST_FILE_CHOOSER)
                    true
                } catch (error: Exception) {
                    pendingFileChooser = null
                    filePathCallback.onReceiveValue(null)
                    toast("The file picker is not available on this device")
                    true
                }
            }

            override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
                if (fullscreenVideoView != null) {
                    callback.onCustomViewHidden()
                    return
                }
                fullscreenVideoView = view
                fullscreenVideoCallback = callback
                previousSystemUiVisibility = window.decorView.systemUiVisibility
                (window.decorView as? FrameLayout)?.addView(
                    view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                )
                findViewById<View>(R.id.root).visibility = View.GONE
                window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
            }
            override fun onHideCustomView() {
                exitFullscreenVideo(false)
            }
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread { handleWebPermissionRequest(request) }
            }
            override fun onPermissionRequestCanceled(request: PermissionRequest) {
                if (pendingWebPermission === request) clearPendingSitePermission()
            }
            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                runOnUiThread { handleGeolocationRequest(origin, callback) }
            }
            override fun onGeolocationPermissionsHidePrompt() {
                if (pendingPermissionIsGeo) clearPendingSitePermission()
            }
        }
        view.webViewClient = object : WebViewClientCompat() {
            @android.annotation.TargetApi(27)
            override fun onSafeBrowsingHit(
                view: WebView,
                request: WebResourceRequest,
                threatType: Int,
                callback: SafeBrowsingResponseCompat
            ) {
                var responseDelivered = false
                val backToSafetySupported = WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_RESPONSE_BACK_TO_SAFETY)
                val interstitialSupported = WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_RESPONSE_SHOW_INTERSTITIAL)
                for (action in SafeBrowsingResponsePolicy.responseOrder(backToSafetySupported, interstitialSupported)) {
                    try {
                        when (action) {
                            SafeBrowsingResponsePolicy.Action.BACK_TO_SAFETY -> callback.backToSafety(true)
                            SafeBrowsingResponsePolicy.Action.SHOW_INTERSTITIAL -> callback.showInterstitial(true)
                        }
                        responseDelivered = true
                        break
                    } catch (_: Exception) {
                        // Try the alternate fail-closed response if this WebView provider rejects one.
                    }
                }
                if (!responseDelivered) {
                    android.util.Log.e("BrowserHunter", "Safe Browsing detected a threat but no response method was accepted")
                }
                runOnUiThread {
                    toast(
                        if (responseDelivered) "Arafat Shield / Google Safe Browsing blocked a known unsafe page"
                        else "Unsafe page detected, but the browser could not confirm the block response"
                    )
                    recordPermissionEvent(
                        request.url.toString(),
                        "Safe Browsing threat type " + threatType,
                        if (responseDelivered) "BLOCKED" else "BLOCK_RESPONSE_ERROR"
                    )
                }
            }
            override fun onReceivedSslError(
                v: WebView,
                handler: android.webkit.SslErrorHandler,
                error: android.net.http.SslError
            ) {
                // Never let a user bypass certificate validation from an untrusted page.
                handler.cancel()
                recordPermissionEvent(error.url.orEmpty(), "TLS certificate validation error", "BLOCKED")
            }

            override fun onRenderProcessGone(
                v: WebView,
                detail: android.webkit.RenderProcessGoneDetail
            ): Boolean {
                // A renderer crash must not take the whole browser process down.
                if (browser === v) {
                    browser = null
                    container.removeView(v)
                    v.destroy()
                    home.visibility = View.VISIBLE
                    toast("A webpage stopped unexpectedly. Browser Hunter recovered.")
                } else {
                    container.removeView(v)
                    v.destroy()
                }
                return true
            }

            override fun shouldInterceptRequest(v: WebView, request: WebResourceRequest): WebResourceResponse? {
                val host = request.url.host?.lowercase(Locale.ROOT) ?: return null
                val acceptHeader = request.requestHeaders.entries.firstOrNull { it.key.equals("Accept", true) }?.value.orEmpty()
                if (dataSaverEnabled && !request.isForMainFrame && acceptHeader.contains("image/", true)) {
                    dataSaverBlockedCount.incrementAndGet()
                    return blockedResponse()
                }
                val mode = effectiveShieldMode()
                if (mode != "off" && isThreatDomain(host)) {
                    threatCount.incrementAndGet()
                    return blockedResponse()
                }
                // shouldInterceptRequest runs off the UI thread. Never call WebView.getUrl()
                // here; use the immutable-origin snapshot published by onPageStarted.
                val compatibilityActive = activeCompatibilityOrigin != null
                if (mode != "off" && !compatibilityActive && !request.isForMainFrame && (isRuleMatch(host, adRules) || isAdDomain(host))) {
                    adCount.incrementAndGet(); return blockedResponse()
                }
                if (mode == "strict" && !compatibilityActive && !request.isForMainFrame && isRuleMatch(host, trackerRules)) {
                    trackerCount.incrementAndGet(); return blockedResponse()
                }
                return super.shouldInterceptRequest(v, request)
            }
            override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                val scheme = request.url.scheme?.lowercase(Locale.ROOT)
                if (scheme != "http" && scheme != "https") {
                    redirectCount.incrementAndGet()
                    toast("Blocked unsupported redirect")
                    return true
                }
                // Only a top-level navigation leaves the offline archive.
                // An iframe request must not re-enable scripts in its parent page.
                if (request.isForMainFrame) {
                    applyUntrustedWebSettings(v)
                }
                val host = request.url.host?.lowercase(Locale.ROOT)
                if (host != null && effectiveShieldMode() != "off" && isThreatDomain(host)) {
                    threatCount.incrementAndGet()
                    toast("Arafat Shield blocked a known malicious or phishing domain")
                    return true
                }
                return false
            }
            override fun onPageStarted(v: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(v, url, favicon)
                setPageLoading(true)
                if (!url.isNullOrBlank()) {
                    refreshEffectiveShieldMode()
                    val pageUri = Uri.parse(url)
                    if (pageUri.scheme.equals("file", ignoreCase = true)) {
                        val archive = pageUri.path?.let { File(it) }
                        if (archive == null || !isSavedOfflinePage(archive)) {
                            v.stopLoading()
                            toast("Blocked access to an unapproved local file")
                            return
                        }
                        // MHTML files contain remote-origin HTML. Render them
                        // without JavaScript while the narrowly scoped archive is open.
                        v.settings.javaScriptEnabled = false
                        v.settings.allowFileAccess = true
                        v.settings.allowContentAccess = false
                        v.settings.allowFileAccessFromFileURLs = false
                        v.settings.allowUniversalAccessFromFileURLs = false
                        v.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    } else {
                        applyUntrustedWebSettings(v)
                    }
                    address.setText(url)
                    val nextOrigin = WebsiteSecurityPolicy.normalizeOrigin(url)
                    val previousCompatibilityOrigin = activeCompatibilityOrigin
                    if (previousCompatibilityOrigin != null && previousCompatibilityOrigin != nextOrigin) {
                        compatibilityExceptions.remove(previousCompatibilityOrigin)
                    }
                    activeCompatibilityOrigin =
                        CompatibilityExceptionPolicy.activeOrigin(nextOrigin, compatibilityExceptions)
                }
            }
            override fun onPageFinished(v: WebView, url: String?) {
                super.onPageFinished(v, url)
                setPageLoading(false)
                if (!url.isNullOrBlank()) {
                    if (!ghostMode) {
                        history.remove(url)
                        history.add(url)
                        while (history.size > 500) history.removeAt(0)
                        if (tabs.isNotEmpty()) {
                            tabs[activeTab] = url
                            val traversingHistory = pendingHistoryTarget == url
                            if (traversingHistory) pendingHistoryTarget = null
                            tabNavigation = TabNavigationStore.record(tabNavigation, activeTab, url, traversingHistory)
                        }
                        persistLists()
                        persistOpenTabs()
                    }
                }
                url?.let { address.setText(it) }
            }
        }
        view.setOnLongClickListener {
            val hit = view.hitTestResult
            val link = hit?.extra
            if (!link.isNullOrBlank() && (hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE || hit.type == WebView.HitTestResult.IMAGE_ANCHOR_TYPE)) {
                showSmartLinkActions(link)
                true
            } else false
        }
        container.addView(view, FrameLayout.LayoutParams(-1, -1))
        browser = view
        if (activityResumed) view.onResume()
        return view
    }

    /** Capture the active WebView's bounded navigation/page state before a tab is suspended. */
    private fun saveActiveTabWebState() {
        if (ghostMode || activeTab !in tabs.indices) return
        val view = browser?.takeIf { it.visibility == View.VISIBLE } ?: return
        view.url?.takeIf { it.isNotBlank() }?.let { tabs[activeTab] = it }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.SAVE_STATE)) {
            tabWebStates.remove(activeTab)
            persistOpenTabs()
            return
        }
        val state = Bundle()
        try {
            WebViewCompat.saveState(view, state, maxTabWebStateBytes, true)
            if (!state.isEmpty) tabWebStates[activeTab] = state else tabWebStates.remove(activeTab)
        } catch (error: Exception) {
            // The URL and bounded app-owned history remain the safe fallback.
            tabWebStates.remove(activeTab)
            android.util.Log.w("BrowserHunter", "WebView tab state could not be saved; using URL fallback", error)
        }
        persistOpenTabs()
    }

    /** Restore a suspended tab before any loadUrl call; unsupported/invalid snapshots fall back to its URL. */
    private fun restoreActiveTabWebState(): Boolean {
        if (ghostMode || activeTab !in tabs.indices) return false
        val saved = tabWebStates.remove(activeTab) ?: return false
        val view = ensureBrowser()
        return try {
            val restored = view.restoreState(Bundle(saved))
            val restoredUrl = restored?.currentItem?.url
            if (restored == null || restored.size == 0 || restoredUrl.isNullOrBlank()) {
                destroyActiveBrowser()
                false
            } else {
                home.visibility = View.GONE
                view.visibility = View.VISIBLE
                tabs[activeTab] = restoredUrl
                address.setText(restoredUrl)
                setPageLoading(false)
                persistOpenTabs()
                true
            }
        } catch (error: Exception) {
            android.util.Log.w("BrowserHunter", "WebView tab state could not be restored; using URL fallback", error)
            destroyActiveBrowser()
            false
        }
    }

    /** Only one live WebView is kept at a time to protect memory on 4 GB devices. */
    private fun destroyActiveBrowser() {
        val old = browser ?: return
        browser = null
        old.stopLoading()
        container.removeView(old)
        old.removeAllViews()
        old.destroy()
    }

    private fun switchToTab(index: Int) {
        if (index !in tabs.indices || index == activeTab) return
        saveActiveTabWebState()
        destroyActiveBrowser()
        activeTab = index
        pendingHistoryTarget = null
        if (!restoreActiveTabWebState()) {
            val target = tabs[activeTab]
            if (target.isBlank()) showHome() else loadAddress(target)
        }
        persistOpenTabs()
    }

    private fun removeTabWebState(index: Int) {
        val shifted = mutableMapOf<Int, Bundle>()
        tabWebStates.forEach { (oldIndex, state) ->
            when {
                oldIndex < index -> shifted[oldIndex] = state
                oldIndex > index -> shifted[oldIndex - 1] = state
            }
        }
        tabWebStates.clear()
        tabWebStates.putAll(shifted)
    }

    private fun restoreOpenTabs() {
        if (ghostMode) {
            tabs.add("")
            activeTab = 0
            return
        }
        val session = BrowserTabSessionStore.restore(
            prefs.getString("open_tabs", null),
            prefs.getInt("active_tab", 0)
        )
        tabs.clear()
        tabs.addAll(session.urls)
        activeTab = session.activeIndex
        tabNavigation = TabNavigationStore.restore(prefs.getString("tab_navigation_v1", null), tabs)
        pendingHistoryTarget = null
    }

    private fun persistOpenTabs() {
        if (ghostMode) return
        val session = BrowserTabSessionStore.sanitize(tabs, activeTab)
        val encoded = BrowserTabSessionStore.encode(session)
        prefs.edit()
            .putString("open_tabs", encoded)
            .putInt("active_tab", session.activeIndex)
            .putString("tab_navigation_v1", TabNavigationStore.encode(tabNavigation))
            .apply()
    }

    private fun persistLists() {
        val ordered = history.takeLast(500)
        val historyJson = org.json.JSONArray()
        ordered.forEach { historyJson.put(it) }
        prefs.edit()
            .putString("history_ordered", historyJson.toString())
            .putStringSet("bookmarks", LinkedHashSet(bookmarks))
            .apply()
    }

    // O(label-count) lookup instead of scanning up to 250,000 threat domains per request.
    private fun isThreatDomain(host: String): Boolean = shieldDomainIndex.isThreat(host)

    private fun refreshShieldDomains() {
        if (isFinishing || isDestroyed) return
        if (shieldLoadPending) {
            shieldReloadRequested = true
            return
        }
        shieldLoadPending = true
        try {
            shieldIo.execute {
                var nextIndex: ShieldDomainIndex? = null
                try {
                    // Read each source once on the I/O executor, then publish one immutable snapshot.
                    val loadedThreats = buildSet {
                        if (sourceEnabled(0)) addAll(ShieldProtection.sourceDomains(this@MainActivity, 0))
                        if (sourceEnabled(1)) addAll(ShieldProtection.sourceDomains(this@MainActivity, 1))
                    }
                    val loadedAds = if (sourceEnabled(2)) {
                        ShieldProtection.sourceDomains(this@MainActivity, 2)
                    } else emptySet()
                    nextIndex = ShieldDomainIndex(
                        threatDomains = loadedThreats,
                        adDomains = loadedAds,
                        version = shieldDomainIndex.version + 1L
                    )
                } catch (error: Exception) {
                    android.util.Log.w("BrowserHunter", "Shield database snapshot could not be loaded", error)
                } finally {
                    val snapshot = nextIndex
                    if (snapshot != null && !isFinishing && !isDestroyed) {
                        runOnUiThread {
                            if (!isFinishing && !isDestroyed) shieldDomainIndex = snapshot
                        }
                    }
                    // Never leave the refresh gate stuck after an I/O or executor failure.
                    shieldLoadPending = false
                    if (shieldReloadRequested && !isFinishing && !isDestroyed) {
                        shieldReloadRequested = false
                        refreshShieldDomains()
                    }
                }
            }
        } catch (rejected: java.util.concurrent.RejectedExecutionException) {
            shieldLoadPending = false
            shieldReloadRequested = false
            android.util.Log.w("BrowserHunter", "Shield refresh skipped because the activity is shutting down", rejected)
        }
    }

    private fun isRuleMatch(host: String, rules: Set<String>) =
        ShieldDomainMatcher.matches(host, rules)

    private fun isAdDomain(host: String): Boolean = shieldDomainIndex.isAd(host)

    private fun blockedResponse() = WebResourceResponse(
        "text/plain", "UTF-8", 204, "No Content",
        mapOf("Access-Control-Allow-Origin" to "*"), ByteArrayInputStream(ByteArray(0))
    )

    private fun applyDarkMode(view: WebView) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            WebSettingsCompat.setForceDark(view.settings,
                if (darkPages) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF)
        }
    }

    private fun navigateTabHistory(direction: Int): Boolean {
        if (ghostMode || tabs.isEmpty()) return false
        val destination = TabNavigationStore.move(tabNavigation, activeTab, direction) ?: return false
        pendingHistoryTarget = destination
        persistOpenTabs()
        val view = browser?.takeIf { it.visibility == View.VISIBLE }
        val nativeHistory = view?.copyBackForwardList()
        val nativeIndex = nativeHistory?.currentIndex?.plus(direction) ?: -1
        val nativeTarget = if (nativeHistory != null && nativeIndex in 0 until nativeHistory.size) {
            nativeHistory.getItemAtIndex(nativeIndex)?.url
        } else null
        if (nativeTarget == destination) {
            if (direction < 0) view?.goBack() else view?.goForward()
        } else {
            loadAddress(destination)
        }
        return true
    }

    private fun showHome() {
        if (!ghostMode && tabs.isNotEmpty()) {
            tabWebStates.remove(activeTab)
            tabs[activeTab] = ""
            tabNavigation = TabNavigationStore.resetTab(tabNavigation, activeTab)
            pendingHistoryTarget = null
            persistOpenTabs()
        }
        destroyActiveBrowser()
        home.visibility = View.VISIBLE
        address.setText("")
    }

    private fun showShield() {
        refreshEffectiveShieldMode()
        refreshShieldDomains()

        val pageUrl = browser?.url.orEmpty()
        val host = try { Uri.parse(pageUrl).host } catch (_: Exception) { null }
        val current = host ?: "No active website"
        val mode = effectiveShieldMode()
        val threatCountLoaded = downloadedShieldDomainCount
        val verdict = when {
            host.isNullOrBlank() -> "Open a website to see its threat-feed assessment."
            isThreatDomain(host) -> "Known threat: this host matches an enabled malware or phishing feed."
            threatCountLoaded == 0 -> "Threat database unavailable or still loading. Google Safe Browsing remains separate."
            else -> "No match in enabled threat feeds. This is not a safety certification."
        }
        val origin = browser?.url?.let { WebsiteSecurityPolicy.normalizeOrigin(it) }
        val compatibilityOn = origin != null && compatibilityExceptions.contains(origin)
        val last = prefs.getLong("shield_last_update", 0L)
        val updated = if (last > 0) java.text.DateFormat.getDateTimeInstance()
            .format(java.util.Date(last)) else "Not updated yet"
        // Build #94 stores only the three canonical source snapshots; report their
        // aggregate on-disk size instead of the removed legacy hosts.txt file.
        val databaseSize = (0..2).sumOf { index ->
            File(filesDir, "shield/source_$index.txt").takeIf { it.isFile }?.length() ?: 0L
        }
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()

        val panel = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            background = getDrawable(R.drawable.glass_tile)
            elevation = dp(5).toFloat()
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        val statusCard = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(15), dp(13), dp(15), dp(13))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(if (mode == "off") android.graphics.Color.rgb(48, 43, 36)
                    else android.graphics.Color.rgb(20, 48, 37))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), if (mode == "off") android.graphics.Color.rgb(115, 91, 54)
                    else android.graphics.Color.rgb(57, 119, 82))
            }
        }
        val statusLine = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        statusLine.addView(TextView(this).apply {
            text = if (mode == "off") "◉" else "●"
            textSize = 19f
            setTextColor(if (mode == "off") android.graphics.Color.rgb(242, 183, 91)
                else android.graphics.Color.rgb(93, 224, 150))
            setPadding(0, 0, dp(9), 0)
        })
        statusLine.addView(TextView(this).apply {
            text = "PROTECTION STATUS"
            textSize = 11f
            letterSpacing = 0.12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(android.graphics.Color.rgb(190, 205, 198))
        })
        statusLine.addView(TextView(this).apply {
            text = if (mode == "off") "PAUSED" else "ACTIVE"
            textSize = 10f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(if (mode == "off") android.graphics.Color.rgb(255, 205, 132)
                else android.graphics.Color.rgb(120, 245, 174))
            setPadding(dp(8), 0, 0, 0)
        })
        statusCard.addView(statusLine)
        statusCard.addView(TextView(this).apply {
            text = current
            textSize = 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(android.graphics.Color.WHITE)
            maxLines = 2
            setPadding(0, dp(8), 0, dp(4))
        })
        statusCard.addView(TextView(this).apply {
            text = verdict
            textSize = 11f
            setTextColor(android.graphics.Color.rgb(198, 207, 202))
            setLineSpacing(dp(2).toFloat(), 1f)
        })
        panel.addView(statusCard)

        val metrics = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, dp(3))
        }
        fun metric(label: String, value: String): android.widget.LinearLayout {
            return android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(android.graphics.Color.rgb(31, 35, 44))
                    cornerRadius = dp(13).toFloat()
                    setStroke(dp(1), android.graphics.Color.rgb(66, 72, 84))
                }
                setPadding(dp(5), dp(9), dp(5), dp(9))
                addView(TextView(this@MainActivity).apply {
                    text = value
                    textSize = 17f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    setTextColor(android.graphics.Color.WHITE)
                })
                addView(TextView(this@MainActivity).apply {
                    text = label
                    textSize = 9f
                    letterSpacing = 0.04f
                    setTextColor(android.graphics.Color.rgb(170, 179, 191))
                    setPadding(0, dp(2), 0, 0)
                })
            }
        }
        val metricLabels = listOf(
            metric("ADS BLOCKED", adCount.get().toString()),
            metric("TRACKERS", trackerCount.get().toString()),
            metric("THREATS", threatCount.get().toString())
        )
        metricLabels.forEachIndexed { index, item ->
            val params = android.widget.LinearLayout.LayoutParams(0, dp(62), 1f).apply {
                if (index > 0) marginStart = dp(7)
            }
            metrics.addView(item, params)
        }
        panel.addView(metrics)

        fun heading(value: String) {
            panel.addView(TextView(this).apply {
                text = value
                textSize = 10f
                letterSpacing = 0.11f
                setTextColor(android.graphics.Color.rgb(126, 190, 158))
                setPadding(0, dp(16), 0, dp(6))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            })
        }
        fun detail(value: String) {
            panel.addView(TextView(this).apply {
                text = value
                textSize = 11f
                setTextColor(android.graphics.Color.rgb(185, 192, 203))
                setPadding(0, dp(3), 0, dp(3))
                setLineSpacing(dp(1).toFloat(), 1f)
            })
        }
        fun toggle(label: String, key: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
            val control = android.widget.Switch(this).apply {
                text = label
                textSize = 12f
                setTextColor(android.graphics.Color.WHITE)
                isChecked = checked
                setPadding(0, dp(5), 0, dp(5))
                setOnCheckedChangeListener { _, value ->
                    prefs.edit().putBoolean(key, value).apply()
                    onChanged(value)
                }
            }
            panel.addView(control)
        }
        fun actionButton(label: String): android.widget.Button =
            android.widget.Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                minHeight = dp(46)
                setTextColor(android.graphics.Color.WHITE)
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.rgb(40, 103, 72)
                )
            }

        heading("SHIELD CONTROLS")
        detail("Arafat Shield combines local domain filters with Android WebView Safe Browsing.")
        toggle("Shield protection", "shield_enabled", shieldEnabled()) { enabled ->
            refreshEffectiveShieldMode()
            refreshShieldDomains()
            toast(if (enabled) "Arafat Shield enabled"
                else "Arafat Shield filtering paused; Google Safe Browsing remains enabled")
        }
        toggle("Special Auto Mode", "shield_auto_mode", shieldAutoMode()) { enabled ->
            refreshEffectiveShieldMode()
            toast(if (enabled) "Auto mode: Strict on unmetered networks, Normal on metered networks"
                else "Manual protection mode enabled")
        }

        heading("PROTECTION MODE")
        val modeGroup = android.widget.RadioGroup(this).apply {
            orientation = android.widget.RadioGroup.VERTICAL
        }
        listOf("normal" to "Normal", "strict" to "Strict", "off" to "Off").forEach { (value, label) ->
            val radio = android.widget.RadioButton(this).apply {
                text = label
                tag = value
                textSize = 12f
                setTextColor(android.graphics.Color.WHITE)
                isChecked = activeShieldMode == value
                setPadding(dp(4), dp(3), 0, dp(3))
                setOnClickListener {
                    activeShieldMode = value
                    prefs.edit().putString("shield_mode", value).apply()
                    refreshEffectiveShieldMode()
                    if (shieldAutoMode()) toast("Manual mode saved; Auto Mode currently selects the active profile")
                    else toast("$label protection selected")
                }
            }
            modeGroup.addView(radio)
        }
        panel.addView(modeGroup)

        heading("BLOCKLIST SOURCES")
        val sourceLabels = listOf(
            "URLhaus — malware hosting domains",
            "phishing.army — phishing domains",
            "AdGuard Filter 1 — ads and trackers"
        )
        sourceLabels.forEachIndexed { index, label ->
            val count = prefs.getInt("shield_source_domains_$index", 0)
            detail("$label  •  $count rules")
            toggle("Use this source", "shield_source_enabled_$index", sourceEnabled(index)) {
                refreshShieldDomains()
                toast(if (it) "Source enabled" else "Source disabled; other sources remain active")
            }
        }

        heading("THREAT DATABASE")
        detail("Enabled threat domains: $threatCountLoaded")
        detail("Database size: ${DownloadDisplayPolicy.formatBytes(databaseSize)} / 6 MiB maximum")
        detail("Sources checked successfully: ${prefs.getInt("shield_source_count", 0)}/3")
        detail("Last update: $updated")
        detail("Protection mode now: ${mode.replaceFirstChar { it.uppercase() }}")
        detail("Google Safe Browsing is managed by Android System WebView when supported.")

        heading("WEBSITE COMPATIBILITY")
        detail("Temporary compatibility applies only to this exact website's ad/tracker filters. It never relaxes threat blocking, HTTPS checks, certificate validation or Google Safe Browsing.")
        val compatibility = actionButton(
            if (compatibilityOn) "End temporary compatibility" else "Temporarily improve this site's compatibility"
        ).apply {
            isEnabled = origin != null
            setOnClickListener {
                if (origin == null) return@setOnClickListener
                if (compatibilityOn) {
                    compatibilityExceptions.remove(origin)
                    activeCompatibilityOrigin = null
                    toast("Temporary compatibility ended")
                } else {
                    activeCompatibilityOrigin?.let { compatibilityExceptions.remove(it) }
                    compatibilityExceptions.add(origin)
                    activeCompatibilityOrigin = origin
                    toast("Only this site's ad/tracker filters are relaxed temporarily")
                }
                browser?.reload()
            }
        }
        panel.addView(compatibility)

        val update = actionButton("Update all 3 sources now").apply {
            setOnClickListener {
                isEnabled = false
                text = "Updating Shield feeds…"
                ShieldProtection.updateNow(this@MainActivity) { success ->
                    isEnabled = true
                    text = "Update all 3 sources now"
                    if (success) refreshShieldDomains()
                    toast(if (success) "All Shield sources updated"
                        else "Update failed; previous verified database retained")
                    showShield()
                }
            }
        }
        val updateParams = android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ).apply { topMargin = dp(12) }
        panel.addView(update, updateParams)

        val reset = actionButton("Reset session counters").apply {
            setOnClickListener {
                adCount.set(0)
                trackerCount.set(0)
                threatCount.set(0)
                redirectCount.set(0)
                toast("Session counters reset")
            }
        }
        val resetParams = android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ).apply { topMargin = dp(7) }
        panel.addView(reset, resetParams)

        val scroll = android.widget.ScrollView(this).apply {
            addView(panel)
            isFillViewport = true
            clipToPadding = false
            setPadding(0, dp(4), 0, dp(4))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Arafat Shield")
            .setMessage("Protection: ${mode.replaceFirstChar { it.uppercase() }}")
            .setView(scroll)
            .setPositiveButton("Done", null)
            .create()
        styleGlassDialog(dialog)
        dialog.show()
    }

    private fun styleGlassDialog(dialog: AlertDialog) {
        dialog.window?.let { dialogWindow ->
            dialogWindow.setBackgroundDrawableResource(R.drawable.glass_panel)
            dialogWindow.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            dialogWindow.setDimAmount(0.68f)
        }
    }

    /** Add a tab and its matching navigation-history slot as one state mutation. */
    private fun appendTab(url: String): Boolean {
        if (tabs.size >= BrowserTabSessionStore.MAX_TABS) return false
        saveActiveTabWebState()
        destroyActiveBrowser()
        tabs.add(url)
        activeTab = tabs.lastIndex
        tabNavigation = TabNavigationStore.ensureTabCount(tabNavigation, tabs.size)
        persistOpenTabs()
        return true
    }

    private fun showTabs() {
        if (ghostMode) { toast("Tabs are disabled in Ghost Mode; close the private session to return to normal tabs"); return }
        val current = if (browser?.visibility == View.VISIBLE) browser?.url.orEmpty() else tabs.getOrNull(activeTab).orEmpty()
        if (tabs.isEmpty()) {
            tabs.add(current)
            activeTab = 0
            tabNavigation = TabNavigationStore.ensureTabCount(tabNavigation, tabs.size)
        } else if (current.isNotBlank()) tabs[activeTab] = current
        persistOpenTabs()
        val labels = tabs.mapIndexed { index, url ->
            (if (index == activeTab) "● " else "") + "Tab " + (index + 1) + ": " + (url.ifBlank { "Homepage" })
        }.toTypedArray()
        val dialog = AlertDialog.Builder(this).setTitle("Tabs (" + tabs.size + "/" + BrowserTabSessionStore.MAX_TABS + ")")
            .setItems(labels) { _, index ->
                switchToTab(index)
            }
            .setNeutralButton("New tab") { _, _ ->
                if (!appendTab("")) {
                    toast("Maximum " + BrowserTabSessionStore.MAX_TABS + " tabs on this lightweight build")
                } else {
                    showHome()
                    toast("New tab opened")
                }
            }
            .setNegativeButton("Close tab") { _, _ ->
                saveActiveTabWebState()
                val closingIndex = activeTab
                val closingUrl = tabs.getOrNull(closingIndex).orEmpty()
                if (closingUrl.isNotBlank()) rememberClosedTab(closingUrl)
                destroyActiveBrowser()
                if (tabs.size > 1) {
                    tabs.removeAt(closingIndex)
                    removeTabWebState(closingIndex)
                    tabNavigation = TabNavigationStore.removeTab(tabNavigation, closingIndex)
                    activeTab = activeTab.coerceAtMost(tabs.lastIndex)
                    if (!restoreActiveTabWebState()) {
                        val target = tabs[activeTab]
                        if (target.isBlank()) showHome() else loadAddress(target)
                    }
                    persistOpenTabs()
                } else {
                    tabs[0] = ""
                    tabWebStates.remove(0)
                    tabNavigation = TabNavigationStore.resetTab(tabNavigation, 0)
                    persistOpenTabs()
                    showHome()
                }
            }.create()
        styleGlassDialog(dialog)
        dialog.show()
    }

    private fun rememberClosedTab(url: String) {
        recentlyClosedTabs.remove(url)
        recentlyClosedTabs.add(url)
        while (recentlyClosedTabs.size > 20) recentlyClosedTabs.removeAt(0)
        val json = org.json.JSONArray()
        recentlyClosedTabs.forEach { json.put(it) }
        prefs.edit().putString("recently_closed_tabs", json.toString()).apply()
    }

    private fun showRecentlyClosedTabs() {
        if (ghostMode) return toast("Recently closed tabs are unavailable in Ghost Mode")
        if (recentlyClosedTabs.isEmpty()) return toast("No recently closed tabs")
        val labels = recentlyClosedTabs.asReversed().map { it.take(72) }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Recently closed tabs")
            .setItems(labels) { _, index ->
                if (tabs.size >= 4) {
                    toast("Close a tab first; maximum 4 tabs")
                } else {
                    val url = recentlyClosedTabs.removeAt(recentlyClosedTabs.lastIndex - index)
                    val json = org.json.JSONArray()
                    recentlyClosedTabs.forEach { json.put(it) }
                    prefs.edit().putString("recently_closed_tabs", json.toString()).apply()
                    if (appendTab(url)) loadAddress(url)
                    else toast("Maximum " + BrowserTabSessionStore.MAX_TABS + " tabs on this lightweight build")
                }
            }.setNegativeButton("Close", null).show()
    }

    private fun duplicateCurrentTab() {
        if (ghostMode) return toast("Duplicate tabs are unavailable in Ghost Mode")
        val url = browser?.takeIf { it.visibility == View.VISIBLE }?.url
            ?: tabs.getOrNull(activeTab).orEmpty()
        if (!appendTab(url.orEmpty())) {
            return toast("Maximum " + BrowserTabSessionStore.MAX_TABS + " tabs; close one before duplicating")
        }
        if (url.isNullOrBlank()) showHome() else loadAddress(url)
        toast("Tab duplicated")
    }

    private fun toggleDataSaver() {
        dataSaverEnabled = !dataSaverEnabled
        prefs.edit().putBoolean("data_saver_enabled", dataSaverEnabled).apply()
        browser?.let { view ->
            view.settings.loadsImagesAutomatically = images && !dataSaverEnabled
            if (view.url != null) view.reload()
        }
        toast(if (dataSaverEnabled) "Smart Data Saver enabled — images and image requests are reduced" else "Smart Data Saver disabled")
    }

    private fun showQuickActions() {
        val url = browser?.url
        if (url.isNullOrBlank()) return toast("Open a page first")
        val actions = arrayOf("Copy link", "Share link", "Reload page", "Find in page", "Save page")
        AlertDialog.Builder(this).setTitle("Quick actions")
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> {
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Browser Hunter link", url))
                        toast("Link copied")
                    }
                    1 -> sharePage()
                    2 -> browser?.reload()
                    3 -> findText()
                    4 -> savePage()
                }
            }.setNegativeButton("Close", null).show()
    }

    private fun showSmartLinkActions(link: String) {
        val actions = arrayOf("Open in new tab", "Copy link", "Share link")
        AlertDialog.Builder(this).setTitle("Link actions")
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> {
                        if (ghostMode) toast("Open this link in the current Ghost session")
                        else if (tabs.size >= 4) toast("Maximum 4 tabs; close one first")
                        else {
                            val uri = Uri.parse(link)
                            if (uri.scheme == "http" || uri.scheme == "https") {
                                if (appendTab(link)) loadAddress(link)
                                else toast("Maximum " + BrowserTabSessionStore.MAX_TABS + " tabs; close one first")
                            } else toast("Only HTTP and HTTPS links can be opened")
                        }
                    }
                    1 -> {
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Browser Hunter link", link))
                        toast("Link copied")
                    }
                    2 -> {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link)
                        startActivity(Intent.createChooser(send, "Share link"))
                    }
                }
            }.setNegativeButton("Cancel", null).show()
    }


    private fun siteRiskSummary(origin: String): String {
        val host = try { java.net.URI(origin).host?.lowercase(Locale.ROOT) } catch (_: Exception) { null }
        val secure = origin.startsWith("https://", true)
        return when {
            host.isNullOrBlank() -> "UNKNOWN: invalid website origin"
            isThreatDomain(host) -> "KNOWN THREAT: matched URLhaus/phishing threat feeds. Do not grant permissions."
            !secure -> "WARNING: this site uses HTTP, so the connection is not encrypted."
            (downloadedShieldDomainCount == 0) -> "UNKNOWN: Shield threat database is unavailable; Google Safe Browsing may provide a separate check."
            else -> "No match in Shield threat feeds. This is not a safety certification; unknown/new threats may not be listed."
        }
    }

    private fun permissionLabel(resource: String): String = when (resource) {
        PermissionRequest.RESOURCE_VIDEO_CAPTURE -> "Camera"
        PermissionRequest.RESOURCE_AUDIO_CAPTURE -> "Microphone"
        else -> resource
    }

    private fun androidPermissionsFor(resources: Array<String>): Array<String>? {
        val required = linkedSetOf<String>()
        for (resource in resources) {
            when (resource) {
                PermissionRequest.RESOURCE_VIDEO_CAPTURE -> required.add(android.Manifest.permission.CAMERA)
                PermissionRequest.RESOURCE_AUDIO_CAPTURE -> required.add(android.Manifest.permission.RECORD_AUDIO)
                else -> return null
            }
        }
        return required.toTypedArray()
    }

    private fun handleWebPermissionRequest(request: PermissionRequest) {
        if (ghostMode) {
            request.deny()
            recordPermissionEvent(request.origin.toString(), request.resources.joinToString { permissionLabel(it) }, "BLOCKED (Ghost Mode)")
            return
        }
        val origin = WebsiteSecurityPolicy.normalizeOrigin(request.origin.toString())
        val resources = request.resources?.distinct()?.toTypedArray() ?: emptyArray()
        val androidPermissions = androidPermissionsFor(resources)
        if (origin == null || !WebViewHardeningPolicy.isSecureOrigin(origin) ||
            resources.isEmpty() || androidPermissions == null) {
            request.deny()
            recordPermissionEvent(request.origin.toString(), "Unsupported permission resource", "BLOCKED")
            return
        }
        val risk = siteRiskSummary(origin)
        if (risk.startsWith("KNOWN THREAT")) {
            request.deny()
            recordPermissionEvent(origin, resources.joinToString { permissionLabel(it) }, "BLOCKED (known threat)")
            toast("Shield blocked a permission request from a known threat")
            return
        }
        val allowed = prefs.getStringSet("site_permission_allow:" + origin, emptySet()) ?: emptySet()
        val denied = prefs.getStringSet("site_permission_block:" + origin, emptySet()) ?: emptySet()
        if (resources.all { allowed.contains(it) } && androidPermissions.all { checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }) {
            try { request.grant(resources); recordPermissionEvent(origin, resources.joinToString { permissionLabel(it) }, "ALLOWED (saved)") }
            catch (_: Exception) { request.deny() }
            return
        }
        if (resources.any { denied.contains(it) }) {
            request.deny()
            recordPermissionEvent(origin, resources.joinToString { permissionLabel(it) }, "BLOCKED (saved)")
            return
        }
        showSitePermissionDialog(origin, resources, androidPermissions, request, null)
    }

    private fun handleGeolocationRequest(originValue: String, callback: GeolocationPermissions.Callback) {
        val origin = WebsiteSecurityPolicy.normalizeOrigin(originValue)
        if (ghostMode || origin == null || !WebViewHardeningPolicy.isSecureOrigin(origin)) {
            callback.invoke(originValue, false, false)
            recordPermissionEvent(originValue, "Location", "BLOCKED")
            return
        }
        val risk = siteRiskSummary(origin)
        if (risk.startsWith("KNOWN THREAT")) {
            callback.invoke(originValue, false, false)
            recordPermissionEvent(origin, "Location", "BLOCKED (known threat)")
            toast("Shield blocked a location request from a known threat")
            return
        }
        val saved = prefs.getString("site_location_decision:" + origin, "") ?: ""
        if (saved == "block") {
            callback.invoke(originValue, false, true)
            recordPermissionEvent(origin, "Location", "BLOCKED (saved)")
            return
        }
        if (saved == "allow" && checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            callback.invoke(originValue, true, true)
            recordPermissionEvent(origin, "Location", "ALLOWED (saved)")
            return
        }
        showSitePermissionDialog(origin, arrayOf("Location"), arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION), null, callback)
    }

    private fun showSitePermissionDialog(
        origin: String,
        resources: Array<String>,
        androidPermissions: Array<String>,
        webRequest: PermissionRequest?,
        geoCallback: GeolocationPermissions.Callback?
    ) {
        val labels = if (resources.contentEquals(arrayOf("Location"))) "Location" else resources.joinToString { permissionLabel(it) }
        val risk = siteRiskSummary(origin)
        AlertDialog.Builder(this)
            .setTitle("Website permission request")
            .setMessage("Website: " + origin + "\nRequested access: " + labels + "\n\nArafat Shield assessment: " + risk + "\n\nOnly allow access if you trust this website and need this feature.")
            .setPositiveButton("Allow once") { _, _ ->
                beginSitePermissionGrant(origin, resources, androidPermissions, webRequest, geoCallback, false)
            }
            .setNeutralButton("Always allow") { _, _ ->
                beginSitePermissionGrant(origin, resources, androidPermissions, webRequest, geoCallback, true)
            }
            .setNegativeButton("Block") { _, _ ->
                if (geoCallback != null) {
                    geoCallback.invoke(origin, false, true)
                    prefs.edit().putString("site_location_decision:" + origin, "block").apply()
                } else {
                    try { webRequest?.deny() } catch (_: Exception) { }
                    val old = prefs.getStringSet("site_permission_block:" + origin, emptySet()) ?: emptySet()
                    prefs.edit().putStringSet("site_permission_block:" + origin, old + resources).apply()
                }
                recordPermissionEvent(origin, labels, "BLOCKED")
            }
            .setOnCancelListener {
                try { webRequest?.deny() } catch (_: Exception) { }
                geoCallback?.invoke(origin, false, false)
                recordPermissionEvent(origin, labels, "BLOCKED (dismissed)")
            }
            .show()
    }

    private fun beginSitePermissionGrant(
        origin: String,
        resources: Array<String>,
        androidPermissions: Array<String>,
        webRequest: PermissionRequest?,
        geoCallback: GeolocationPermissions.Callback?,
        remember: Boolean
    ) {
        pendingWebPermission = webRequest
        pendingGeoCallback = geoCallback
        pendingPermissionOrigin = origin
        pendingPermissionResources = resources
        pendingPermissionRemember = remember
        pendingPermissionIsGeo = geoCallback != null
        val missing = androidPermissions.filter {
            checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }.toTypedArray()
        if (missing.isNotEmpty()) requestPermissions(missing, REQUEST_SITE_PERMISSION)
        else completeSitePermissionGrant(true)
    }

    private fun completeSitePermissionGrant(granted: Boolean) {
        val origin = pendingPermissionOrigin ?: return clearPendingSitePermission()
        val resources = pendingPermissionResources
        val remember = pendingPermissionRemember
        val isGeo = pendingPermissionIsGeo
        val webRequest = pendingWebPermission
        val geoCallback = pendingGeoCallback
        if (granted) {
            try {
                if (isGeo) geoCallback?.invoke(origin, true, remember)
                else webRequest?.grant(resources)
                if (remember) {
                    if (isGeo) prefs.edit().putString("site_location_decision:" + origin, "allow").apply()
                    else {
                        val old = prefs.getStringSet("site_permission_allow:" + origin, emptySet()) ?: emptySet()
                        prefs.edit().putStringSet("site_permission_allow:" + origin, old + resources).apply()
                    }
                }
                recordPermissionEvent(origin, if (isGeo) "Location" else resources.joinToString { permissionLabel(it) }, if (remember) "ALLOWED (saved)" else "ALLOWED (once)")
            } catch (_: Exception) {
                try { webRequest?.deny() } catch (_: Exception) { }
                geoCallback?.invoke(origin, false, false)
                recordPermissionEvent(origin, "Permission", "FAILED")
            }
        } else {
            try { webRequest?.deny() } catch (_: Exception) { }
            geoCallback?.invoke(origin, false, false)
            recordPermissionEvent(origin, if (isGeo) "Location" else resources.joinToString { permissionLabel(it) }, "BLOCKED (Android permission denied)")
        }
        clearPendingSitePermission()
    }

    private fun clearPendingSitePermission() {
        pendingWebPermission = null
        pendingGeoCallback = null
        pendingPermissionOrigin = null
        pendingPermissionResources = emptyArray()
        pendingPermissionRemember = false
        pendingPermissionIsGeo = false
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_SITE_PERMISSION) {
            completeSitePermissionGrant(grantResults.isNotEmpty() && grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED })
        }
    }

    private fun recordPermissionEvent(origin: String, permission: String, decision: String) {
        if (ghostMode) return
        val json = try { org.json.JSONArray(prefs.getString("site_permission_events", "[]") ?: "[]") } catch (_: Exception) { org.json.JSONArray() }
        val item = org.json.JSONObject().put("origin", WebsiteSecurityPolicy.normalizeOrigin(origin) ?: origin.take(180))
            .put("permission", permission.take(100)).put("decision", decision.take(80))
            .put("time", System.currentTimeMillis())
        json.put(item)
        val bounded = org.json.JSONArray()
        for (i in (json.length() - 50).coerceAtLeast(0) until json.length()) bounded.put(json.getJSONObject(i))
        prefs.edit().putString("site_permission_events", bounded.toString()).apply()
    }

    private fun showWebsiteSecurityMonitor() {
        val current = browser?.url?.let { WebsiteSecurityPolicy.normalizeOrigin(it) }
        val currentSummary = current?.let { it + "\n" + siteRiskSummary(it) } ?: "No active website"
        val events = try { org.json.JSONArray(prefs.getString("site_permission_events", "[]") ?: "[]") } catch (_: Exception) { org.json.JSONArray() }
        val lines = mutableListOf<String>()
        for (i in events.length() - 1 downTo 0) {
            val item = events.optJSONObject(i) ?: continue
            lines.add(item.optString("origin") + " — " + item.optString("permission") + ": " + item.optString("decision"))
        }
        val report = "Current website\n" + currentSummary + "\n\nRecent permission/security events\n" +
            if (lines.isEmpty()) "No website permission events recorded." else lines.take(12).joinToString("\n")
        val builder = AlertDialog.Builder(this).setTitle("Website security & permissions").setMessage(report)
            .setPositiveButton("Close", null)
        if (current != null) {
            builder.setNeutralButton("Clear this site's decisions") { _, _ ->
                prefs.edit().remove("site_permission_allow:" + current).remove("site_permission_block:" + current)
                    .remove("site_location_decision:" + current).apply()
                toast("Saved decisions cleared for this site")
            }
        }
        builder.setNegativeButton("Clear event log") { _, _ ->
            prefs.edit().remove("site_permission_events").apply()
            toast("Website security event log cleared")
        }
        builder.show()
    }

    private fun showMenu() {
        if (isFinishing || isDestroyed || !window.decorView.isAttachedToWindow) return
        val firstPage = if (ghostMode)
            arrayOf("Tabs", "Refresh / Stop", "Night mode", "Share", "Ghost Mode", "Browser Preferences")
        else arrayOf("Tabs", "Refresh / Stop", "Night mode", "Bookmarks", "History", "Downloads", "Share", "Add bookmark", "Desktop site", "Ghost Mode", "Browser Preferences")
        val pages = arrayOf(
            firstPage,
            arrayOf("Quick actions", "Recently closed tabs", "Duplicate tab", "Smart Data Saver", "Website permissions & security", "Find in page", "Save page", "Saved pages", "Translate", "View source", "Full screen", "Show images"),
            arrayOf("Read aloud", "Floating window (PiP)", "Orientation", "Ad blocking", "Text size", "Clear data", "Background audio")
        )
        var page = 0
        fun render() {
            // A queued page transition must never attach a dialog to a finishing Activity.
            if (isFinishing || isDestroyed || !window.decorView.isAttachedToWindow) return
            // A dismissed dialog can remain referenced briefly during the platform's
            // dismissal callback. Only a dialog that is still showing blocks a new menu.
            val existingDialog = activeMenuDialog
            if (existingDialog?.isShowing == true) return
            if (existingDialog != null) activeMenuDialog = null

            val entries = pages[page]
            val dialog = AlertDialog.Builder(this)
                .setTitle("Settings  •  Page " + (page + 1) + " of 3")
                .setItems(entries) { dismissed, index ->
                    val action = entries[index]
                    // Close the menu before opening another dialog/page. This avoids
                    // overlapping AlertDialogs and stale activeMenuDialog references.
                    dismissed.dismiss()
                    window.decorView.post {
                        if (!isFinishing && !isDestroyed &&
                            window.decorView.isAttachedToWindow
                        ) runMenuAction(action)
                    }
                }
                .setPositiveButton(if (page == 2) "Close" else "Next") { dismissed, _ ->
                    if (page < 2) {
                        page++
                        // Match AlertDialog's normal button-dismiss lifecycle before opening the next page.
                        dismissed.dismiss()
                        window.decorView.post {
                            if (!isFinishing && !isDestroyed &&
                                window.decorView.isAttachedToWindow && activeMenuDialog == null
                            ) render()
                        }
                    }
                }
                .setNegativeButton(if (page == 0) "Close" else "Previous") { dismissed, _ ->
                    if (page > 0) {
                        page--
                        dismissed.dismiss()
                        window.decorView.post {
                            if (!isFinishing && !isDestroyed &&
                                window.decorView.isAttachedToWindow && activeMenuDialog == null
                            ) render()
                        }
                    }
                }
                .create()
            dialog.setOnDismissListener { dismissedDialog ->
                if (activeMenuDialog === dismissedDialog) activeMenuDialog = null
            }
            activeMenuDialog = dialog
            styleGlassDialog(dialog)
            dialog.show()
        }
        render()
    }

    private fun runMenuAction(action: String) {
        when (action) {
            "Tabs" -> showTabs()
            "Refresh / Stop" -> {
                val page = browser?.takeIf { it.visibility == View.VISIBLE && !it.url.isNullOrBlank() }
                if (page == null) toast("Open a website first")
                else if (pageLoading) { page.stopLoading(); setPageLoading(false) }
                else { setPageLoading(true); page.reload() }
            }
            "Night mode" -> { darkPages = !darkPages; browser?.let { applyDarkMode(it) }; toast("Night mode " + if (darkPages) "on where supported" else "off") }
            "Bookmarks" -> showSavedList("Bookmarks", bookmarks.toList())
            "History" -> showSavedList("History", history.asReversed())
            "Downloads" -> showDownloadManager()
            "Share" -> sharePage()
            "Add bookmark" -> { if (ghostMode) toast("Bookmarks are disabled in Ghost Mode") else { val url = browser?.url; if (url == null) toast("Open a page first") else { bookmarks.add(url); persistLists(); toast("Bookmark saved") } } }
            "Ghost Mode" -> toggleGhostMode()
            "Desktop site" -> {
                desktop = !desktop
                browser?.let { view ->
                    view.settings.userAgentString = if (desktop) DESKTOP_UA else defaultUserAgent
                    view.settings.useWideViewPort = desktop
                    view.settings.loadWithOverviewMode = desktop
                    view.reload()
                }
                toast(if (desktop) "Desktop site enabled" else "Mobile site enabled")
            }
            "Quick actions" -> showQuickActions()
            "Recently closed tabs" -> showRecentlyClosedTabs()
            "Duplicate tab" -> duplicateCurrentTab()
            "Smart Data Saver" -> toggleDataSaver()
            "Website permissions & security" -> showWebsiteSecurityMonitor()
            "Find in page" -> findText()
            "Show images" -> { images = !images; browser?.settings?.loadsImagesAutomatically = images && !dataSaverEnabled; browser?.reload(); toast(if (dataSaverEnabled && images) "Data Saver is still blocking images" else "Images " + if (images) "enabled" else "disabled") }
            "Translate" -> browser?.url?.let { loadAddress("https://translate.google.com/translate?sl=auto&tl=bn&u=" + URLEncoder.encode(it, "UTF-8")) } ?: toast("Open a page first")
            "Saved pages" -> showOfflinePages()
            "Read aloud" -> readPageAloud()
            "Floating window (PiP)" -> enterFloatingWindow()
            "Background audio" -> toggleBackgroundAudio()
            "Orientation" -> { requestedOrientation = if (requestedOrientation == android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            "Text size" -> { val field = EditText(this); field.inputType = android.text.InputType.TYPE_CLASS_NUMBER; field.setText((browser?.settings?.textZoom ?: 100).toString()); AlertDialog.Builder(this).setTitle("Text size (50–200%)").setView(field).setPositiveButton("Apply") { _, _ -> browser?.settings?.textZoom = (field.text.toString().toIntOrNull() ?: 100).coerceIn(50, 200) }.setNegativeButton("Cancel", null).show() }
            "Full screen" -> {
                window.decorView.systemUiVisibility = if (window.decorView.systemUiVisibility == 0)
                    View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY else 0
            }
            "Ad blocking" -> showShield()
            "Clear data" -> clearDataDialog()
            "Save page" -> savePage()
            "View source" -> showSource()
            "Browser Preferences" -> showSettings()
            else -> toast("This option is not available in this version.")
        }
    }

    private fun enterFloatingWindow() {
        if (fullscreenVideoView == null) {
            toast("First open a video's full-screen mode; PiP is only for active video playback")
            return
        }
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O ||
            !packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            toast("Picture-in-picture is not supported on this device")
            return
        }
        try {
            val bounds = android.graphics.Rect()
            fullscreenVideoView?.getGlobalVisibleRect(bounds)
            val builder = android.app.PictureInPictureParams.Builder()
                .setAspectRatio(android.util.Rational(16, 9))
            if (!bounds.isEmpty) builder.setSourceRectHint(bounds)
            val params = builder.build()
            setPictureInPictureParams(params)
            if (!enterPictureInPictureMode(params)) toast("Picture-in-picture could not be opened")
        } catch (_: Exception) {
            toast("Picture-in-picture is not available in the current device settings")
        }
    }

    private fun toggleBackgroundAudio() {
        backgroundAudioEnabled = !backgroundAudioEnabled
        prefs.edit().putBoolean("background_audio_enabled", backgroundAudioEnabled).apply()
        toast(if (backgroundAudioEnabled)
            "Background audio enabled. WebView will remain active when minimized; this may use more battery and some sites may still stop playback."
        else "Background audio disabled. Normal WebView pause behavior restored.")
    }

    private fun exitFullscreenVideo(notifyWeb: Boolean) {
        val view = fullscreenVideoView ?: return
        val callback = fullscreenVideoCallback
        fullscreenVideoView = null
        fullscreenVideoCallback = null
        (window.decorView as? FrameLayout)?.removeView(view)
        findViewById<View>(R.id.root)?.visibility = View.VISIBLE
        window.decorView.systemUiVisibility = previousSystemUiVisibility
        if (notifyWeb) {
            try { callback?.onCustomViewHidden() } catch (_: Exception) { }
        }
    }

    @android.annotation.TargetApi(26)
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: android.content.res.Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        findViewById<View>(R.id.root)?.visibility =
            if (isInPictureInPictureMode || fullscreenVideoView != null) View.GONE else View.VISIBLE
    }

    private fun deleteGhostProfile(): Boolean {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) return true
        return try {
            // false means the profile did not exist; that is already a clean state.
            androidx.webkit.ProfileStore.getInstance().deleteProfile(GHOST_PROFILE)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun toggleGhostMode() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            toast("Ghost Mode unavailable: update Android System WebView to a version supporting isolated profiles")
            return
        }
        if (!ghostMode) {
            if (ghostCleanupPending) {
                ghostCleanupPending = !deleteGhostProfile()
                if (ghostCleanupPending) {
                    toast("Previous Ghost session cleanup is still pending; restart the app and try again")
                    return
                }
            }
            normalPageBeforeGhost = browser?.url
            saveActiveTabWebState()
            destroyActiveBrowser()
            ghostMode = true
            home.visibility = View.VISIBLE
            address.setText("")
            toast("Ghost Mode on — separate cookies/storage; history and downloads are not saved")
            focusAddress()
        } else {
            closeGhostProfile()
        }
    }

    private fun closeGhostProfile() {
        val old = browser
        browser = null
        old?.let { view ->
            container.removeView(view)
            view.stopLoading()
            view.removeAllViews()
            view.destroy()
        }
        ghostMode = false
        // The WebView is destroyed above before deleting its isolated profile.
        ghostCleanupPending = !deleteGhostProfile()
        if (ghostCleanupPending) {
            toast("Ghost profile cleanup could not be confirmed; restart the app before another Ghost session")
        }
        home.visibility = View.VISIBLE
        address.setText("")
        val restore = normalPageBeforeGhost
        normalPageBeforeGhost = null
        if (!restoreActiveTabWebState()) {
            if (!restore.isNullOrBlank()) loadAddress(restore)
            else toast("Ghost Mode off — private session closed")
        }
    }

    private fun enqueueBrowserDownload(
        url: String,
        userAgent: String?,
        disposition: String?,
        mimeType: String?,
        referer: String?
    ): Long {
        val uri = Uri.parse(url)
        require(uri.scheme == "http" || uri.scheme == "https") { "Only HTTP and HTTPS downloads are supported" }
        val name = android.webkit.URLUtil.guessFileName(url, disposition, mimeType)
        val request = DownloadManager.Request(uri)
            .setTitle(name)
            .setDescription("Browser Hunter download")
            .setMimeType(mimeType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
        if (!userAgent.isNullOrBlank()) request.addRequestHeader("User-Agent", userAgent)
        if (!referer.isNullOrBlank() && (referer.startsWith("http://") || referer.startsWith("https://"))) {
            request.addRequestHeader("Referer", referer)
        }
        // Reuse the active WebView session for sites that require login cookies.
        android.webkit.CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }?.let {
            request.addRequestHeader("Cookie", it)
        }
        val id = (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
        if (id >= 0) rememberDownload(id, url, userAgent, disposition, mimeType, referer)
        return id
    }

    private fun rememberDownload(
        id: Long,
        url: String,
        userAgent: String?,
        disposition: String?,
        mimeType: String?,
        referer: String?
    ) {
        val ids = try {
            org.json.JSONArray(prefs.getString("managed_download_ids", "[]") ?: "[]")
        } catch (_: Exception) { org.json.JSONArray() }
        val updated = org.json.JSONArray()
        val retained = mutableListOf<Long>()
        val start = (ids.length() - 99).coerceAtLeast(0)
        for (i in start until ids.length()) {
            val oldId = ids.optLong(i, -1L)
            if (oldId >= 0 && oldId != id) { updated.put(oldId); retained.add(oldId) }
        }
        updated.put(id)
        val metadata = try {
            org.json.JSONObject(prefs.getString("download_retry_metadata", "{}") ?: "{}")
        } catch (_: Exception) { org.json.JSONObject() }
        val item = org.json.JSONObject()
            .put("url", url)
            .put("userAgent", userAgent ?: "")
            .put("disposition", disposition ?: "")
            .put("mimeType", mimeType ?: "")
            .put("referer", referer ?: "")
        metadata.put(id.toString(), item)
        val keep = (retained + id).toSet()
        val keys = metadata.keys()
        val removeKeys = mutableListOf<String>()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.toLongOrNull() !in keep) removeKeys.add(key)
        }
        removeKeys.forEach { metadata.remove(it) }
        prefs.edit()
            .putString("managed_download_ids", updated.toString())
            .putString("download_retry_metadata", metadata.toString())
            .apply()
    }

    private fun forgetDownload(id: Long) {
        val ids = try {
            org.json.JSONArray(prefs.getString("managed_download_ids", "[]") ?: "[]")
        } catch (_: Exception) { org.json.JSONArray() }
        val updated = org.json.JSONArray()
        for (i in 0 until ids.length()) {
            val value = ids.optLong(i, -1L)
            if (value >= 0 && value != id) updated.put(value)
        }
        val metadata = try {
            org.json.JSONObject(prefs.getString("download_retry_metadata", "{}") ?: "{}")
        } catch (_: Exception) { org.json.JSONObject() }
        metadata.remove(id.toString())
        prefs.edit().putString("managed_download_ids", updated.toString())
            .putString("download_retry_metadata", metadata.toString()).apply()
    }

    private fun retryDownload(id: Long) {
        val metadata = try {
            org.json.JSONObject(prefs.getString("download_retry_metadata", "{}") ?: "{}")
                .optJSONObject(id.toString())
        } catch (_: Exception) { null }
        if (metadata == null) {
            (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id)
            forgetDownload(id)
            toast("Original link unavailable; failed partial download deleted")
            return
        }
        val url = metadata.optString("url")
        (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id)
        forgetDownload(id)
        try {
            val newId = enqueueBrowserDownload(
                url,
                metadata.optString("userAgent").takeIf { it.isNotBlank() },
                metadata.optString("disposition").takeIf { it.isNotBlank() },
                metadata.optString("mimeType").takeIf { it.isNotBlank() },
                metadata.optString("referer").takeIf { it.isNotBlank() }
            )
            toast(if (newId >= 0) "Failed partial file removed; a fresh download was queued" else "Retry could not be queued")
        } catch (e: Exception) {
            toast("Retry failed: " + (e.message ?: "unknown error"))
        }
    }

    private fun showDownloadManager() {
        val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val ids = try {
            val saved = org.json.JSONArray(prefs.getString("managed_download_ids", "[]") ?: "[]")
            (0 until saved.length()).map { saved.getLong(it) }.asReversed()
        } catch (_: Exception) { emptyList() }
        if (ids.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Browser Hunter Downloads")
                .setMessage("No downloads started from Browser Hunter yet.")
                .setPositiveButton("Open system downloads") { _, _ ->
                    try { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
                    catch (_: Exception) { toast("System downloads are unavailable") }
                }.setNegativeButton("Close", null).show()
            return
        }
        val labels = mutableListOf<String>()
        val availableIds = mutableListOf<Long>()
        ids.forEach { id ->
            try {
                manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                    if (cursor != null && cursor.moveToFirst()) {
                        val title = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)) ?: "Download"
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        val soFar = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val statusText = when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> "Completed"
                            DownloadManager.STATUS_FAILED -> "Failed"
                            DownloadManager.STATUS_PAUSED -> "Paused by system"
                            DownloadManager.STATUS_PENDING -> "Waiting"
                            DownloadManager.STATUS_RUNNING -> "Downloading"
                            else -> "Status unavailable"
                        }
                        val progress = DownloadDisplayPolicy.progressPercent(soFar, total)
                            ?.let { " • $it%" } ?: ""
                        val sizeSummary = DownloadDisplayPolicy.progressText(soFar, total)
                        labels.add("$title — $statusText$progress\n$sizeSummary")
                        availableIds.add(id)
                    }
                }
            } catch (_: Exception) { }
        }
        if (labels.isEmpty()) {
            prefs.edit().putString("managed_download_ids", "[]").apply()
            toast("No active Browser Hunter downloads found")
            return
        }
        AlertDialog.Builder(this).setTitle("Browser Hunter Downloads (${labels.size})")
            .setItems(labels.toTypedArray()) { _, index ->
                val id = availableIds[index]
                try {
                    manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                        if (cursor != null && cursor.moveToFirst()) {
                            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                                val uri = manager.getUriForDownloadedFile(id)
                                if (uri != null) {
                                    val mime = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE))
                                        ?.takeIf { it.isNotBlank() } ?: "*/*"
                                    val title = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE))
                                        ?: "Downloaded file"
                                    AlertDialog.Builder(this).setTitle(title)
                                        .setItems(arrayOf("Open file", "Share file", "Delete downloaded file")) { _, choice ->
                                            when (choice) {
                                                0 -> try {
                                                    startActivity(
                                                        Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    )
                                                } catch (_: Exception) {
                                                    toast("No app can open this file")
                                                }
                                                1 -> try {
                                                    val share = Intent(Intent.ACTION_SEND).setType(mime)
                                                        .putExtra(Intent.EXTRA_STREAM, uri)
                                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    startActivity(Intent.createChooser(share, "Share downloaded file"))
                                                } catch (_: Exception) {
                                                    toast("This file could not be shared")
                                                }
                                                2 -> AlertDialog.Builder(this)
                                                    .setTitle("Delete downloaded file?")
                                                    .setMessage("This removes the downloaded file from device storage.")
                                                    .setPositiveButton("Delete") { _, _ ->
                                                        manager.remove(id)
                                                        forgetDownload(id)
                                                        toast("Downloaded file deleted")
                                                    }
                                                    .setNegativeButton("Keep file", null)
                                                    .show()
                                            }
                                        }
                                        .setNegativeButton("Close", null)
                                        .show()
                                } else toast("Downloaded file could not be opened")
                            } else if (status == DownloadManager.STATUS_FAILED) {
                                val retryData = try {
                                    org.json.JSONObject(prefs.getString("download_retry_metadata", "{}") ?: "{}")
                                        .optJSONObject(id.toString())
                                } catch (_: Exception) { null }
                                AlertDialog.Builder(this).setTitle("Download failed")
                                    .setMessage("The failed download will not resume. Retry removes its partial file and starts a fresh download." +
                                        if (retryData == null) "\nThe original link was not saved, so retry is unavailable." else "")
                                    .setPositiveButton(if (retryData == null) "Delete failed file" else "Retry fresh") { _, _ ->
                                        if (retryData == null) {
                                            manager.remove(id)
                                            forgetDownload(id)
                                            toast("Failed download and partial file deleted")
                                        } else retryDownload(id)
                                    }.setNegativeButton("Close", null).show()
                            } else {
                                AlertDialog.Builder(this).setTitle("Download options")
                                    .setMessage("Status: " + when (status) {
                                        DownloadManager.STATUS_PAUSED -> "Paused / waiting for network. Android Download Manager will resume when possible."
                                        DownloadManager.STATUS_PENDING -> "Waiting to start."
                                        DownloadManager.STATUS_RUNNING -> "Downloading."
                                        else -> "Not complete."
                                    })
                                    .setPositiveButton("Cancel and delete") { _, _ ->
                                        manager.remove(id)
                                        forgetDownload(id)
                                        toast("Download cancelled and partial file deleted")
                                    }.setNegativeButton("Keep downloading", null).show()
                            }
                        }
                    }
                } catch (_: Exception) { toast("Could not open this download") }
            }
            .setPositiveButton("Refresh") { _, _ -> showDownloadManager() }
            .setNeutralButton("System downloads") { _, _ ->
                try { startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
                catch (_: Exception) { toast("System downloads are unavailable") }
            }.setNegativeButton("Close", null).show()
    }

    private fun showSavedList(title: String, values: List<String>) {
        if (ghostMode) return toast(title + " are unavailable in Ghost Mode")
        val isBookmarks = title.equals("Bookmarks", ignoreCase = true)
        val entries = values.toMutableList()
        val visibleEntries = mutableListOf<String>()
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()

        val content = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        val search = EditText(this).apply {
            hint = "Search " + title
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val instruction = TextView(this).apply {
            text = "Tap to open • long-press to delete"
            textSize = 12f
            setTextColor(android.graphics.Color.LTGRAY)
            setPadding(0, dp(6), 0, dp(6))
        }
        val empty = TextView(this).apply {
            text = "No matching " + title.lowercase(Locale.ROOT)
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setTextColor(android.graphics.Color.LTGRAY)
            setPadding(dp(12), dp(20), dp(12), dp(20))
        }
        val list = android.widget.ListView(this).apply {
            id = android.R.id.list
            emptyView = empty
        }

        var pendingDelete: String? = null

        fun finishDelete(selected: String) {
            if (isBookmarks) bookmarks.remove(selected) else history.remove(selected)
            entries.remove(selected)
            visibleEntries.remove(selected)
            pendingDelete = null
            persistLists()
            (list.adapter as? android.widget.ArrayAdapter<*>)?.notifyDataSetChanged()
            empty.text = if (search.text.isBlank()) {
                "No " + title.lowercase(Locale.ROOT) + " saved yet"
            } else {
                "No matching " + title.lowercase(Locale.ROOT)
            }
            toast(if (isBookmarks) "Bookmark deleted" else "History entry deleted")
        }

        // Keep confirmation inside the saved-item row. Stacking a second
        // AlertDialog over this custom ListView dialog was unreliable on API 36.
        list.adapter = object : android.widget.ArrayAdapter<String>(
            this,
            android.R.layout.simple_list_item_1,
            visibleEntries
        ) {
            override fun getView(
                position: Int,
                convertView: View?,
                parent: android.view.ViewGroup
            ): View {
                val selected = getItem(position).orEmpty()
                val confirming = pendingDelete == selected
                val row = android.widget.LinearLayout(this@MainActivity).apply {
                    orientation = android.widget.LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(dp(8), dp(4), dp(4), dp(4))
                }
                val label = TextView(this@MainActivity).apply {
                    text = if (confirming) "Delete this item?\\n$selected" else selected
                    textSize = 14f
                    setTextColor(android.graphics.Color.WHITE)
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                }
                row.addView(label, android.widget.LinearLayout.LayoutParams(
                    0,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ))
                val action = android.widget.Button(this@MainActivity).apply {
                    text = if (confirming) "Delete" else "Remove"
                    isAllCaps = false
                    contentDescription = if (confirming) "Confirm delete saved item" else "Remove saved item"
                    isFocusable = false
                    isFocusableInTouchMode = false
                    setOnClickListener {
                        if (pendingDelete == selected) {
                            finishDelete(selected)
                        } else {
                            pendingDelete = selected
                            (list.adapter as? android.widget.ArrayAdapter<*>)?.notifyDataSetChanged()
                        }
                    }
                }
                row.addView(action, android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ))
                if (confirming) {
                    val cancel = android.widget.Button(this@MainActivity).apply {
                        text = "Cancel"
                        isAllCaps = false
                        contentDescription = "Cancel delete saved item"
                        isFocusable = false
                        isFocusableInTouchMode = false
                        setOnClickListener {
                            pendingDelete = null
                            (list.adapter as? android.widget.ArrayAdapter<*>)?.notifyDataSetChanged()
                        }
                    }
                    row.addView(cancel, android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                    ))
                }
                row.setOnLongClickListener {
                    pendingDelete = selected
                    (list.adapter as? android.widget.ArrayAdapter<*>)?.notifyDataSetChanged()
                    true
                }
                return row
            }
        }
        content.addView(search, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        content.addView(instruction)
        content.addView(empty, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            dp(110)
        ))
        content.addView(list, android.widget.LinearLayout.LayoutParams(
            android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
            dp(300)
        ))

        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(content)
            .setPositiveButton("Close", null)
            .create()

        fun refreshEntries(query: String = search.text.toString()) {
            visibleEntries.clear()
            visibleEntries.addAll(SavedItemsPolicy.filter(entries, query))
            (list.adapter as android.widget.ArrayAdapter<*>).notifyDataSetChanged()
            empty.text = if (query.isBlank()) {
                "No " + title.lowercase(Locale.ROOT) + " saved yet"
            } else {
                "No matching " + title.lowercase(Locale.ROOT)
            }
        }

        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                refreshEntries(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        list.setOnItemClickListener { _, _, position, _ ->
            val selected = visibleEntries.getOrNull(position) ?: return@setOnItemClickListener
            dialog.dismiss()
            loadAddress(selected)
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val selected = visibleEntries.getOrNull(position)
            if (selected != null) {
                pendingDelete = selected
                (list.adapter as? android.widget.ArrayAdapter<*>)?.notifyDataSetChanged()
            }
            true
        }
        refreshEntries("")
        dialog.show()
        styleGlassDialog(dialog)
    }

    private fun sharePage() {
        val url = browser?.url ?: return toast("Open a page first")
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
        startActivity(Intent.createChooser(send, "Share page"))
    }

    private fun findText() {
        val field = EditText(this); field.hint = "Text to find"
        AlertDialog.Builder(this).setTitle("Find in page").setView(field)
            .setPositiveButton("Find") { _, _ -> browser?.findAllAsync(field.text.toString()) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun clearDataDialog() {
        if (ghostMode) { toast("Ghost session data is isolated and will be deleted when Ghost Mode closes"); return }
        val choices = arrayOf("Cache", "History", "Cookies", "Web storage")
        val checked = booleanArrayOf(true, true, false, false)
        AlertDialog.Builder(this).setTitle("Clear browsing data")
            .setMultiChoiceItems(choices, checked) { _, which, value -> checked[which] = value }
            .setPositiveButton("Clear") { _, _ ->
                if (checked[0]) browser?.clearCache(true)
                if (checked[1]) { browser?.clearHistory(); history.clear(); persistLists() }
                if (checked[2]) android.webkit.CookieManager.getInstance().removeAllCookies(null)
                if (checked[3]) android.webkit.WebStorage.getInstance().deleteAllData()
                toast("Selected data cleared")
            }.setNegativeButton("Cancel", null).show()
    }

    private fun savePage() {
        val view = browser ?: return toast("Open a page first")
        if (view.url.isNullOrBlank()) return toast("Wait for the page to finish loading")
        val dir = getExternalFilesDir("saved-pages") ?: filesDir
        if (!dir.exists()) dir.mkdirs()
        val path = dir.absolutePath + "/page-" + System.currentTimeMillis() + ".mhtml"
        view.saveWebArchive(path, false) { saved ->
            runOnUiThread {
                if (saved == null || !File(saved).exists()) toast("Save failed")
                else {
                    val paths = (prefs.getStringSet("saved_pages", emptySet()) ?: emptySet()).toMutableSet()
                    paths.add(saved)
                    prefs.edit().putStringSet("saved_pages", paths).apply()
                    toast("Offline page saved")
                }
            }
        }
    }

    private fun isSavedOfflinePage(file: File): Boolean {
        return try {
            val root = (getExternalFilesDir("saved-pages") ?: filesDir).canonicalFile
            val candidate = file.canonicalFile
            candidate.isFile &&
                candidate.extension.equals("mhtml", ignoreCase = true) &&
                candidate.parentFile == root
        } catch (_: Exception) {
            false
        }
    }

    private fun showOfflinePages() {
        // Only open MHTML archives created in the app's dedicated saved-pages
        // directory; never enable file access for arbitrary preference paths.
        val paths = (prefs.getStringSet("saved_pages", emptySet()) ?: emptySet())
            .filter { isSavedOfflinePage(File(it)) }
            .sortedDescending()
        if (paths.isEmpty()) return toast("No offline pages saved yet")
        val labels = paths.map { File(it).name.removeSuffix(".mhtml") + " • " + (File(it).length() / 1024) + " KB" }
        AlertDialog.Builder(this).setTitle("Offline saved pages")
            .setItems(labels.toTypedArray()) { _, index ->
                val file = File(paths[index])
                val view = ensureBrowser()
                view.settings.javaScriptEnabled = false
                view.settings.allowFileAccess = true
                view.settings.allowContentAccess = false
                view.settings.allowFileAccessFromFileURLs = false
                view.settings.allowUniversalAccessFromFileURLs = false
                view.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                home.visibility = View.GONE
                view.visibility = View.VISIBLE
                view.loadUrl(Uri.fromFile(file).toString())
                address.setText("Offline: " + file.name)
            }
            .setNeutralButton("Delete all") { _, _ ->
                paths.forEach { File(it).delete() }
                prefs.edit().remove("saved_pages").apply()
                toast("Offline pages deleted")
            }.setPositiveButton("Close", null).show()
    }

    private fun readPageAloud() {
        val view = browser ?: return toast("Open a page first")
        // Start Android TTS only when requested, not during browser startup.
        if (speech == null) {
            if (speechInitializing) return toast("Speech engine is preparing")
            speechInitializing = true
            speech = TextToSpeech(this) { status ->
                speechInitializing = false
                speechReady = status == TextToSpeech.SUCCESS
                if (speechReady) readPageAloud() else toast("Speech engine is unavailable")
            }
            return
        }
        if (!speechReady) return toast("Speech engine is preparing")
        view.evaluateJavascript("(document.body ? document.body.innerText : document.documentElement.innerText).slice(0,12000)") { raw ->
            val pageText = try { org.json.JSONTokener(raw ?: "\"").nextValue() as? String ?: "" } catch (_: Exception) { "" }
            if (pageText.isBlank()) toast("No readable page text found")
            else {
                speech?.speak(pageText, TextToSpeech.QUEUE_FLUSH, null, "browser-hunter-page")
                toast("Reading page aloud")
            }
        }
    }

    private fun showSource() {
        val view = browser ?: return toast("Open a page first")
        view.evaluateJavascript("(function(){return document.documentElement.outerHTML})()") { raw ->
            AlertDialog.Builder(this).setTitle("Source preview").setMessage(raw?.take(3500) ?: "Unavailable")
                .setPositiveButton("Close", null).show()
        }
    }

    private fun showSettings() {
        val engine = prefs.getString("search_engine", "Google") ?: "Google"
        val jsEnabled = prefs.getBoolean("javascript_enabled", true)
        // Preserve the existing browser controls and expose the opt-in daily background feed updater.
        val backgroundUpdates = BackgroundUpdateScheduler.isEnabled(this)
        val options = arrayOf(
            "Search engine: " + engine,
            "JavaScript: " + if (jsEnabled) "On" else "Off",
            "App wallpaper & appearance",
            "Background updates: " + if (backgroundUpdates) "On" else "Off",
            "Internet Center"
        )
        val dialog = AlertDialog.Builder(this).setTitle("Settings")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val engines = arrayOf("Google", "Bing", "DuckDuckGo")
                        val selected = engines.indexOf(engine).coerceAtLeast(0)
                        AlertDialog.Builder(this).setTitle("Choose search engine")
                            .setSingleChoiceItems(engines, selected) { dialog, index ->
                                prefs.edit().putString("search_engine", engines[index]).apply()
                                dialog.dismiss()
                                toast("Search engine set to " + engines[index])
                            }.setNegativeButton("Cancel", null).show()
                    }
                    1 -> {
                        val enabled = !jsEnabled
                        prefs.edit().putBoolean("javascript_enabled", enabled).apply()
                        browser?.settings?.javaScriptEnabled = enabled
                        toast("JavaScript " + if (enabled) "enabled" else "disabled")
                    }
                    2 -> showHomepageBackgroundOptions()
                    3 -> {
                        val enabled = !BackgroundUpdateScheduler.isEnabled(this)
                        BackgroundUpdateScheduler.setEnabled(this, enabled)
                        toast(
                            if (enabled) "Background Shield updates enabled; Android will run them about daily when connected"
                            else "Background Shield updates disabled; foreground protection remains active"
                        )
                    }
                    4 -> showInternetCenter()
                }
            }.setPositiveButton("Close", null).create()
        styleGlassDialog(dialog)
        dialog.show()
    }

    /**
     * Runs on-demand diagnostics using Android network APIs and ordinary HTTPS requests.
     * Throughput and packet loss are never guessed; the optional speed test opens
     * Cloudflare's official page rather than using undocumented endpoints.
     */
    private fun showInternetCenter() {
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val content = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        val report = TextView(this).apply {
            text = "Run a Quick Test for connection status, DNS and HTTPS reachability. Full Diagnostics checks additional endpoints.\n\nNo test runs until you tap a button."
            textSize = 13f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(0, 0, 0, dp(14))
        }
        val quick = android.widget.Button(this).apply { text = "Quick Test" }
        val full = android.widget.Button(this).apply { text = "Full Diagnostics" }
        val speed = android.widget.Button(this).apply { text = "Open official Cloudflare Speed Test" }
        val privacy = TextView(this).apply {
            text = "Privacy: diagnostic requests contact the listed test hosts and reveal your public IP to those services. Not measured here: download/upload speed, packet loss, jitter, or ISP identity."
            textSize = 11f
            setTextColor(android.graphics.Color.LTGRAY)
            setPadding(0, dp(10), 0, 0)
        }
        content.addView(report)
        content.addView(quick)
        content.addView(full)
        content.addView(speed)
        content.addView(privacy)
        val scroll = android.widget.ScrollView(this).apply { addView(content) }
        val dialog = AlertDialog.Builder(this).setTitle("Internet Center").setView(scroll)
            .setNegativeButton("Close", null).create()
        fun runTest(expanded: Boolean) {
            quick.isEnabled = false
            full.isEnabled = false
            report.text = if (expanded) "Full Diagnostics running…\nPlease wait." else "Quick Test running…\nPlease wait."
            diagnosticsExecutor.execute {
                val result = try {
                    InternetDiagnostics.inspect(applicationContext, expanded)
                } catch (error: Exception) {
                    InternetDiagnostics.DiagnosticReport(
                        networkType = "Unavailable", validated = null, metered = null, vpn = null,
                        dnsServers = emptyList(), ipv4Addresses = emptyList(), ipv6Addresses = emptyList(),
                        signalStrengthValue = null, dnsLookupMs = null, dnsError = error.javaClass.simpleName,
                        probes = emptyList(), full = expanded
                    )
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && dialog.isShowing) {
                        report.text = InternetDiagnostics.format(result)
                        quick.isEnabled = true
                        full.isEnabled = true
                    }
                }
            }
        }
        quick.setOnClickListener { runTest(false) }
        full.setOnClickListener { runTest(true) }
        speed.setOnClickListener {
            dialog.dismiss()
            loadAddress("https://speed.cloudflare.com/")
        }
        styleGlassDialog(dialog)
        dialog.show()
    }
    private fun showHomepageBackgroundOptions() {
        val choices = arrayOf("Choose a photo", "Background blur", "Dark overlay", "Use default background")
        val dialog = AlertDialog.Builder(this).setTitle("App wallpaper")
            .setItems(choices) { _, which ->
                when (which) {
                    0 -> {
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "image/*"
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                        }
                        try { startActivityForResult(intent, REQUEST_HOMEPAGE_BACKGROUND) }
                        catch (_: Exception) { toast("Photo picker is unavailable") }
                    }
                    1 -> showWallpaperSlider("Background blur", "wallpaper_blur", 0, 100, 0)
                    2 -> showWallpaperSlider("Dark overlay", "wallpaper_overlay_alpha", 0, 80, 112)
                    3 -> {
                        wallpaperGeneration.incrementAndGet()
                        wallpaperCache.evictAll()
                        prefs.edit().remove("homepage_background_uri").apply()
                        findViewById<View>(R.id.root).setBackgroundResource(R.drawable.home_background)
                        restoreDefaultWallpaperPalette()
                        toast("Default app background restored")
                    }
                }
            }.setNegativeButton("Cancel", null).create()
        styleGlassDialog(dialog)
        dialog.show()
    }

    private fun showWallpaperSlider(title: String, key: String, min: Int, max: Int, fallback: Int) {
        val storedValue = prefs.getInt(key, fallback)
        val current = if (key == "wallpaper_overlay_alpha") {
            WallpaperSettings.overlayPercentFromAlpha(storedValue).coerceIn(min, max)
        } else storedValue.coerceIn(min, max)
        val content = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }
        val valueLabel = TextView(this).apply {
            text = "${current}%"
            textSize = 14f
            setTextColor(android.graphics.Color.WHITE)
        }
        val slider = android.widget.SeekBar(this).apply {
            this.max = max - min
            progress = current - min
        }
        slider.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                valueLabel.text = "${progress + min}%"
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
        })
        content.addView(valueLabel)
        content.addView(slider)
        val dialog = AlertDialog.Builder(this).setTitle(title).setView(content)
            .setPositiveButton("Apply") { _, _ ->
                val selected = slider.progress + min
                val stored = if (key == "wallpaper_overlay_alpha") {
                    WallpaperSettings.overlayAlphaFromPercent(selected)
                } else selected
                prefs.edit().putInt(key, stored).apply()
                applySavedHomepageBackground()
            }
            .setNegativeButton("Cancel", null).create()
        styleGlassDialog(dialog)
        dialog.show()
    }

    private fun applySavedHomepageBackground() {
        val saved = prefs.getString("homepage_background_uri", null) ?: return
        val blurPercent = prefs.getInt("wallpaper_blur", 0).coerceIn(0, 100)
        val overlayAlpha = prefs.getInt("wallpaper_overlay_alpha", 112).coerceIn(0, 204)
        val cacheKey = WallpaperRenderPolicy.cacheKey(saved, blurPercent)
        val generation = wallpaperGeneration.incrementAndGet()

        wallpaperCache.get(cacheKey)?.let { cached ->
            applyWallpaperResult(cached, overlayAlpha)
            return
        }

        wallpaperExecutor.execute {
            var decoded: android.graphics.Bitmap? = null
            try {
                val uri = Uri.parse(saved)
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use {
                    android.graphics.BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalArgumentException("Invalid wallpaper")
                val sample = WallpaperRenderPolicy.sampleSize(bounds.outWidth, bounds.outHeight)
                decoded = contentResolver.openInputStream(uri)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream, null,
                        android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: throw IllegalStateException("Wallpaper could not be decoded")

                val palette = WallpaperPalette.from(decoded!!)
                val rendered = blurWallpaper(decoded!!, blurPercent)
                if (rendered !== decoded && decoded?.isRecycled == false) decoded?.recycle()
                val result = WallpaperRenderResult(rendered, palette)
                wallpaperCache.put(cacheKey, result)
                decoded = null
                wallpaperMainHandler.post {
                    if (generation != wallpaperGeneration.get() || isFinishing || isDestroyed) return@post
                    applyWallpaperResult(result, overlayAlpha)
                }
            } catch (_: Exception) {
                decoded?.takeIf { !it.isRecycled }?.recycle()
                wallpaperMainHandler.post {
                    if (generation != wallpaperGeneration.get() || isFinishing || isDestroyed) return@post
                    prefs.edit().remove("homepage_background_uri").apply()
                    findViewById<View>(R.id.root).setBackgroundResource(R.drawable.home_background)
                    restoreDefaultWallpaperPalette()
                    toast("Wallpaper unavailable. Choose another image.")
                }
            }
        }
    }

    private fun applyWallpaperResult(result: WallpaperRenderResult, overlayAlpha: Int) {
        applyWallpaperPalette(result.palette)
        val imageLayer = android.graphics.drawable.BitmapDrawable(resources, result.bitmap).apply {
            gravity = android.view.Gravity.FILL
            alpha = 205
        }
        val overlay = android.graphics.drawable.ColorDrawable(
            android.graphics.Color.argb(overlayAlpha, 5, 8, 14)
        )
        findViewById<View>(R.id.root).background =
            android.graphics.drawable.LayerDrawable(arrayOf(imageLayer, overlay))
    }

    /**
     * Derive a restrained accent from the chosen wallpaper. Only browser chrome is
     * tinted; WebView content is deliberately untouched. The computed accent is
     * persisted so the palette survives process restarts and wallpaper adjustments.
     */
    private fun applyWallpaperPalette(palette: WallpaperPaletteResult) {
        prefs.edit().putInt("wallpaper_palette_accent", palette.accent)
            .putInt("wallpaper_palette_surface", palette.surface).apply()
        val accent = palette.accent
        intArrayOf(R.id.homeTitle, R.id.shieldButton, R.id.backButton,
            R.id.forwardButton, R.id.homeButton, R.id.menuButton).forEach { id ->
            findViewById<TextView>(id)?.setTextColor(accent)
        }
        val density = resources.displayMetrics.density
        address.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 26f * density
            setColor(palette.surface)
            setStroke((1f * density).toInt().coerceAtLeast(1),
                android.graphics.Color.argb(150, android.graphics.Color.red(accent),
                    android.graphics.Color.green(accent), android.graphics.Color.blue(accent)))
        }
        val bottomBar = findViewById<View>(R.id.menuButton).parent as? View
        bottomBar?.backgroundTintList = android.content.res.ColorStateList.valueOf(palette.surface)
    }

    private fun restoreDefaultWallpaperPalette() {
        val defaultText = android.graphics.Color.parseColor("#D6DCE6")
        intArrayOf(R.id.homeTitle, R.id.shieldButton, R.id.backButton,
            R.id.forwardButton, R.id.homeButton, R.id.menuButton)
            .forEach { id -> findViewById<TextView>(id)?.setTextColor(defaultText) }
        address.setBackgroundResource(R.drawable.address_capsule)
    }

    // Blur a small working copy only; the full-resolution source is never expanded in memory.
    private fun blurWallpaper(source: android.graphics.Bitmap, intensity: Int): android.graphics.Bitmap {
        if (intensity <= 0) return source
        val scale = minOf(1f, 320f / maxOf(source.width, source.height).toFloat())
        val small = android.graphics.Bitmap.createScaledBitmap(
            source, (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1), true
        )
        val width = small.width
        val height = small.height
        var pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        val passes = 1 + (intensity * 5 / 100)
        repeat(passes) {
            val horizontal = IntArray(pixels.size)
            for (y in 0 until height) for (x in 0 until width) {
                var a = 0; var r = 0; var g = 0; var b = 0; var count = 0
                for (dx in -2..2) {
                    val sx = (x + dx).coerceIn(0, width - 1)
                    val c = pixels[y * width + sx]
                    a += c ushr 24; r += (c shr 16) and 255
                    g += (c shr 8) and 255; b += c and 255; count++
                }
                horizontal[y * width + x] = (a / count shl 24) or
                    (r / count shl 16) or (g / count shl 8) or (b / count)
            }
            val vertical = IntArray(pixels.size)
            for (y in 0 until height) for (x in 0 until width) {
                var a = 0; var r = 0; var g = 0; var b = 0; var count = 0
                for (dy in -2..2) {
                    val sy = (y + dy).coerceIn(0, height - 1)
                    val c = horizontal[sy * width + x]
                    a += c ushr 24; r += (c shr 16) and 255
                    g += (c shr 8) and 255; b += c and 255; count++
                }
                vertical[y * width + x] = (a / count shl 24) or
                    (r / count shl 16) or (g / count shl 8) or (b / count)
            }
            pixels = vertical
        }
        val blurred = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        blurred.setPixels(pixels, 0, width, 0, 0, width, height)
        if (small !== source && !small.isRecycled) small.recycle()
        return if (blurred.width == source.width && blurred.height == source.height) blurred
            else android.graphics.Bitmap.createScaledBitmap(blurred, source.width, source.height, true).also { blurred.recycle() }
    }

    @Deprecated("Use the system photo picker through ACTION_OPEN_DOCUMENT")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_FILE_CHOOSER) {
            val callback = pendingFileChooser
            pendingFileChooser = null
            if (callback != null) {
                val selected = try {
                    if (resultCode == RESULT_OK) WebChromeClient.FileChooserParams.parseResult(resultCode, data)
                    else null
                } catch (_: Exception) {
                    null
                }
                callback.onReceiveValue(WebFileChooserPolicy.filterSafeContentUris(selected, packageName))
            }
            return
        }
        if (requestCode != REQUEST_HOMEPAGE_BACKGROUND || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.edit().putString("homepage_background_uri", uri.toString()).apply()
            applySavedHomepageBackground()
            toast("Homepage background updated")
        } catch (_: Exception) {
            toast("Could not use this photo. Please choose another image.")
        }
    }

    fun openGoogle(view: View) = loadAddress("https://www.google.com")
    fun openYouTube(view: View) = loadAddress("https://m.youtube.com")
    fun openFacebook(view: View) = loadAddress("https://m.facebook.com")
    fun addShortcut(view: View) {
        val field = EditText(this); field.hint = "https://example.com"
        AlertDialog.Builder(this).setTitle("Open a shortcut").setView(field)
            .setPositiveButton("Open") { _, _ -> loadAddress(field.text.toString()) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onSaveInstanceState(outState: Bundle) {
        saveActiveTabWebState()
        val savedStates = Bundle()
        tabWebStates.forEach { (index, state) -> savedStates.putBundle(index.toString(), Bundle(state)) }
        outState.putBundle("browser_hunter_tab_web_states", savedStates)
        super.onSaveInstanceState(outState)
    }

    override fun onBackPressed() {
        if (fullscreenVideoView != null) exitFullscreenVideo(true)
        else if (ghostMode && browser?.canGoBack() != true) closeGhostProfile()
        else if (!ghostMode && navigateTabHistory(-1)) return
        else if (browser?.visibility == View.VISIBLE) showHome()
        else super.onBackPressed()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            wallpaperCache.evictAll()
        }
    }

    override fun onStart() {
        super.onStart()
        if (!isInPictureInPictureMode && !backgroundAudioEnabled) browser?.resumeTimers()
    }
    override fun onPause() {
        activityResumed = false
        // Android PiP playback must continue. Background audio is explicitly opt-in.
        if (!isInPictureInPictureMode && !backgroundAudioEnabled) browser?.onPause()
        super.onPause()
    }
    override fun onStop() {
        // Pause page timers when the browser is fully hidden to reduce background CPU/network work.
        if (!isInPictureInPictureMode && !backgroundAudioEnabled) browser?.pauseTimers()
        super.onStop()
    }
    override fun onResume() {
        super.onResume()
        activityResumed = true
        refreshEffectiveShieldMode()
        refreshShieldDomains()
        browser?.onResume()
    }
    override fun onDestroy() {
        diagnosticsExecutor.shutdownNow()
        try { activeMenuDialog?.setOnDismissListener(null); activeMenuDialog?.dismiss() } catch (_: Exception) { }
        activeMenuDialog = null
        try { pendingWebPermission?.deny() } catch (_: Exception) { }
        try { pendingFileChooser?.onReceiveValue(null) } catch (_: Exception) { }
        pendingFileChooser = null
        try { pendingGeoCallback?.invoke(pendingPermissionOrigin.orEmpty(), false, false) } catch (_: Exception) { }
        clearPendingSitePermission()
        // WebView must be detached and destroyed before its Ghost profile can be deleted.
        val wasGhostMode = ghostMode
        browser?.let { view ->
            container.removeView(view)
            view.stopLoading()
            view.removeAllViews()
            view.destroy()
        }
        browser = null
        if (wasGhostMode) ghostCleanupPending = !deleteGhostProfile()
        ghostMode = false
        exitFullscreenVideo(false)
        speech?.stop()
        speech?.shutdown()
        speech = null
        shieldIo.shutdownNow()
        wallpaperGeneration.incrementAndGet()
        wallpaperExecutor.shutdownNow()
        wallpaperCache.evictAll()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_SITE_PERMISSION = 7301
        private const val REQUEST_FILE_CHOOSER = 7402
        private const val REQUEST_HOMEPAGE_BACKGROUND = 8801
        private const val GHOST_PROFILE = "browser_hunter_ghost_session"
        private const val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126.0.0.0 Safari/537.36"
    }
}
