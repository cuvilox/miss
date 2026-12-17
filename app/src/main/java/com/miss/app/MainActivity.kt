package com.miss.app

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Outline
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.widget.doAfterTextChanged
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.ImageViewCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import eightbitlab.com.blurview.BlurTarget
import eightbitlab.com.blurview.BlurView
import org.json.JSONArray
import org.json.JSONTokener
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {

    private class WebPane(
        val webView: WebView,
        val swipeRefresh: SwipeRefreshLayout,
        val progressBar: ProgressBar,
        val errorView: LinearLayout,
        val errorMessage: TextView,
        val syncMenuOnFinish: Boolean,
        val onHistoryChanged: (() -> Unit)? = null,
    ) {
        var lastFailedUrl: String? = null
        var lastForcedFromUrl: String? = null
        var hasMainFrameError: Boolean = false
        var pendingClearHistory: Boolean = false
    }

    companion object {
        private const val DEFAULT_HOST = "missav.ws"

        private val CHINESE_HEADERS = mapOf(
            "Accept-Language" to "zh-CN,zh;q=0.9",
        )

        private val NON_CN_LOCALE_REGEX = Regex(
            "^(/dm\\d+)?/(ja|en|ko|ms|th|de|fr|vi|id|fil|pt)(/.*)?$",
            RegexOption.IGNORE_CASE,
        )

        private val SKIP_LOCALE_PREFIXES = listOf(
            "/cdn-cgi/",
            "/build/",
            "/img/",
            "/assets/",
            "/api/",
            "/livewire/",
            "/storage/",
            "/js/",
            "/css/",
            "/fonts/",
        )

        private fun buildDefaultMenuSections(host: String): List<MineMenuSection> {
            val base = "https://$host"
            return listOf(
                MineMenuSection(
                    key = "saved",
                    title = "个人",
                    items = listOf(
                        MineMenuItem("影片收藏", "$base/cn/saved"),
                        MineMenuItem("播放列表", "$base/cn/playlists"),
                        MineMenuItem("女优收藏", "$base/cn/saved/actresses"),
                        MineMenuItem("观看历史", "$base/cn/history"),
                        MineMenuItem("升级 VIP", "$base/cn/vip"),
                    ),
                ),
                MineMenuSection(
                    key = "jav",
                    title = "精选",
                    items = listOf(
                        MineMenuItem("最近更新", "$base/cn/new"),
                        MineMenuItem("新作上市", "$base/cn/release"),
                        MineMenuItem("中文字幕", "$base/cn/chinese-subtitle"),
                        MineMenuItem("无码流出", "$base/cn/uncensored-leak"),
                        MineMenuItem("今日热门", "$base/cn/today-hot"),
                        MineMenuItem("本周热门", "$base/cn/weekly-hot"),
                        MineMenuItem("本月热门", "$base/cn/monthly-hot"),
                        MineMenuItem("女优一览", "$base/cn/actresses"),
                        MineMenuItem("女优排行榜", "$base/cn/actresses/ranking"),
                        MineMenuItem("类型", "$base/cn/genres"),
                        MineMenuItem("发行商", "$base/cn/makers"),
                        MineMenuItem("VR", "$base/cn/genres/VR"),
                    ),
                ),
                MineMenuSection(
                    key = "amateur",
                    title = "素人",
                    items = listOf(
                        MineMenuItem("SIRO", "$base/cn/siro"),
                        MineMenuItem("LUXU", "$base/cn/luxu"),
                        MineMenuItem("GANA", "$base/cn/gana"),
                        MineMenuItem("PRESTIGE PREMIUM", "$base/cn/maan"),
                        MineMenuItem("S-CUTE", "$base/cn/scute"),
                        MineMenuItem("ARA", "$base/cn/ara"),
                    ),
                ),
                MineMenuSection(
                    key = "uncensored",
                    title = "无码",
                    items = listOf(
                        MineMenuItem("无码流出", "$base/cn/uncensored-leak"),
                        MineMenuItem("FC2", "$base/cn/fc2"),
                        MineMenuItem("HEYZO", "$base/cn/heyzo"),
                        MineMenuItem("东京热", "$base/cn/tokyohot"),
                        MineMenuItem("一本道", "$base/cn/1pondo"),
                        MineMenuItem("加勒比", "$base/cn/caribbeancom"),
                        MineMenuItem("加勒比 PPV", "$base/cn/caribbeancompr"),
                        MineMenuItem("天然むすめ", "$base/cn/10musume"),
                        MineMenuItem("Pacopacomama", "$base/cn/pacopacomama"),
                        MineMenuItem("Gachinco", "$base/cn/gachinco"),
                        MineMenuItem("XXX-AV", "$base/cn/xxxav"),
                        MineMenuItem("人妻斩", "$base/cn/marriedslash"),
                        MineMenuItem("H4610", "$base/cn/naughty4610"),
                        MineMenuItem("H0930", "$base/cn/naughty0930"),
                    ),
                ),
                MineMenuSection(
                    key = "madou",
                    title = "亚洲",
                    items = listOf(
                        MineMenuItem("麻豆传媒", "$base/cn/madou"),
                        MineMenuItem("TWAV", "$base/cn/twav"),
                        MineMenuItem("Furuke", "$base/cn/furuke"),
                        MineMenuItem("韩国直播", "$base/cn/klive"),
                        MineMenuItem("中文直播", "$base/cn/clive"),
                    ),
                ),
            )
        }

        private val BLOCKED_HOST_KEYWORDS = listOf(
            "doubleclick.net",
            "googlesyndication",
            "googleadservices",
            "adservice.google",
            "googletagmanager",
            "google-analytics",
            "adnxs",
            "popads",
            "popcash",
            "propeller",
            "exoclick",
            "juicyads",
            "trafficjunky",
            "adsterra",
            "clickadu",
            "hilltopads",
            "magsrv",
            "tsyndicate",
            "plugrush",
            "ero-advertising",
            "realsrv",
            "ocsp.",
            "syndication.realsrv",
            "myavlive",
            "trackwilltrk",
            "tscdn",
            "jads.co",
            "banner",
            "adserver",
            "adsystem",
            "onclick",
            "popunder",
            "creative",
            "mc.yandex",
            "greentrafsa",
            "doppiocdn",
            "stripcash",
            "medialhot",
        )

        private val BLOCKED_URL_KEYWORDS = listOf(
            "/ads/",
            "popunder",
            "popup",
            "banner",
            "advert",
            "sponsor",
            "smartpop",
            "stripcash",
            "videoslider",
            "impressionid",
            "creativeid",
        )
    }

    private lateinit var mainContent: FrameLayout
    private lateinit var blurTarget: BlurTarget
    private lateinit var contentContainer: FrameLayout
    private lateinit var browseContainer: FrameLayout
    private lateinit var mineContainer: FrameLayout
    private lateinit var mineComposeView: ComposeView
    private lateinit var mineDetailContainer: FrameLayout

    private lateinit var floatingDockBlur: BlurView
    private lateinit var dockTabsMode: FrameLayout
    private lateinit var dockReturnMode: LinearLayout
    private lateinit var dockSearchMode: LinearLayout
    private lateinit var dockSearchInput: EditText
    private lateinit var btnDockSearchSubmit: TextView
    private lateinit var btnDockSearchClear: ImageButton
    private lateinit var dockIndicator: View
    private lateinit var tabBrowse: LinearLayout
    private lateinit var tabBrowseIcon: ImageView
    private lateinit var tabBrowseLabel: TextView
    private lateinit var tabMenu: LinearLayout
    private lateinit var tabMenuIcon: ImageView
    private lateinit var tabMenuLabel: TextView
    private lateinit var btnDockBack: LinearLayout
    private lateinit var dockReturnTitle: TextView
    private lateinit var btnDockSearch: ImageButton
    private lateinit var fullscreenContainer: FullscreenPlayerContainer

    private lateinit var browsePane: WebPane
    private lateinit var minePane: WebPane

    private val mainHandler = Handler(Looper.getMainLooper())
    private var loginPollRunnable: Runnable? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var fullscreenPane: WebPane? = null
    private var menuSectionsState by mutableStateOf(buildDefaultMenuSections(DEFAULT_HOST))
    private var mineAccountState by mutableStateOf(MineAccountState())
    private var minePrefsState by mutableStateOf(MinePreferencesState())
    private var isAccountSettingsOpen by mutableStateOf(false)
    private var pendingTriggerLoginModal = false
    private var awaitingLoginCompletion = false
    private var isDockHidden = false
    private var isMineTabActive = false
    private var isDockInReturnMode = false
    private var isDockInSearchMode = false
    private var activeLocalFilterQuery = ""
    private var preSearchHistoryIndex = -1
    private var activeModuleSearchScope: ModuleSearchScope? = null
    private var lastBackPressedAt = 0L

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = filePathCallback ?: return@registerForActivityResult
            val data = result.data
            val uris = when {
                result.resultCode != RESULT_OK -> null
                data == null -> null
                data.clipData != null -> {
                    val clip = data.clipData!!
                    Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
                }
                data.data != null -> arrayOf(data.data!!)
                else -> null
            }
            callback.onReceiveValue(uris)
            filePathCallback = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        mainContent = findViewById(R.id.mainContent)
        blurTarget = findViewById(R.id.blurTarget)
        contentContainer = findViewById(R.id.contentContainer)
        browseContainer = findViewById(R.id.browseContainer)
        mineContainer = findViewById(R.id.mineContainer)
        mineComposeView = findViewById(R.id.mineComposeView)
        mineDetailContainer = findViewById(R.id.mineDetailContainer)

        floatingDockBlur = findViewById(R.id.floatingDockBlur)
        dockTabsMode = findViewById(R.id.dockTabsMode)
        dockReturnMode = findViewById(R.id.dockReturnMode)
        dockSearchMode = findViewById(R.id.dockSearchMode)
        dockSearchInput = findViewById(R.id.dockSearchInput)
        btnDockSearchSubmit = findViewById(R.id.btnDockSearchSubmit)
        btnDockSearchClear = findViewById(R.id.btnDockSearchClear)
        dockIndicator = findViewById(R.id.dockIndicator)
        tabBrowse = findViewById(R.id.tabBrowse)
        tabBrowseIcon = findViewById(R.id.tabBrowseIcon)
        tabBrowseLabel = findViewById(R.id.tabBrowseLabel)
        tabMenu = findViewById(R.id.tabMenu)
        tabMenuIcon = findViewById(R.id.tabMenuIcon)
        tabMenuLabel = findViewById(R.id.tabMenuLabel)
        btnDockBack = findViewById(R.id.btnDockBack)
        dockReturnTitle = findViewById(R.id.dockReturnTitle)
        btnDockSearch = findViewById(R.id.btnDockSearch)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)

        browsePane = WebPane(
            webView = findViewById(R.id.webView),
            swipeRefresh = findViewById(R.id.swipeRefresh),
            progressBar = findViewById(R.id.progressBar),
            errorView = findViewById(R.id.errorView),
            errorMessage = findViewById(R.id.errorMessage),
            syncMenuOnFinish = true,
        ) {
            syncDockState(animate = true)
        }

        minePane = WebPane(
            webView = findViewById(R.id.mineWebView),
            swipeRefresh = findViewById(R.id.mineSwipeRefresh),
            progressBar = findViewById(R.id.mineProgressBar),
            errorView = findViewById(R.id.mineErrorView),
            errorMessage = findViewById(R.id.mineErrorMessage),
            syncMenuOnFinish = false,
        ) {
            syncDockState(animate = true)
        }

        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        WebView.setWebContentsDebuggingEnabled(isDebuggable)

        loadMinePreferences()
        setupWindowInsets()
        configureWebPane(browsePane)
        configureWebPane(minePane)
        setupMineComposePage()
        setupFloatingBlurDock()
        setupFullscreenGestures()
        setupBackHandler()

        findViewById<Button>(R.id.retryButton).setOnClickListener {
            reloadPane(browsePane)
        }
        findViewById<Button>(R.id.mineRetryButton).setOnClickListener {
            reloadPane(minePane)
        }

        if (savedInstanceState != null) {
            browsePane.webView.restoreState(savedInstanceState)
        } else {
            loadChineseUrl(browsePane, currentHomeUrl())
        }
    }

    private fun setupWindowInsets() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false

        val dockBaseMarginBottom = (14 * resources.displayMetrics.density).toInt()
        val dockSearchImeMarginBottom = (10 * resources.displayMetrics.density).toInt()
        val rootView: View = findViewById(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val imeVisible = ime.bottom > 0
            contentContainer.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                if (imeVisible) ime.bottom else systemBars.bottom,
            )
            floatingDockBlur.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = if (imeVisible && isDockInSearchMode) {
                    ime.bottom + dockSearchImeMarginBottom
                } else {
                    systemBars.bottom + dockBaseMarginBottom
                }
            }
            floatingDockBlur.isVisible = (customView == null) && (!imeVisible || isDockInSearchMode)
            insets
        }
    }

    private fun currentHomeUrl(): String = "https://${minePrefsState.activeSourceHost}/cn"

    private fun normalizeSourceHost(raw: String): String? {
        val trimmed = raw.trim().lowercase()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val host = runCatching { withScheme.toUri().host }.getOrNull()?.lowercase()?.trim().orEmpty()
        if (host.isEmpty() || !host.contains(".")) return null
        if (host.startsWith(".") || host.endsWith(".") || host.startsWith("-") || host.endsWith("-")) return null
        if (!host.matches(Regex("^[a-z0-9.-]+$"))) return null
        return host
    }

    private fun loadMinePreferences() {
        val sp = getSharedPreferences("miss_prefs", MODE_PRIVATE)
        val rawCustomJson = sp.getString("custom_source_hosts", "[]").orEmpty()
        val parsedCustom = mutableListOf<String>()
        try {
            val arr = JSONArray(rawCustomJson)
            for (i in 0 until arr.length()) {
                val h = normalizeSourceHost(arr.optString(i)) ?: continue
                if (h !in DEFAULT_SOURCE_HOSTS && h !in parsedCustom) {
                    parsedCustom.add(h)
                }
            }
        } catch (_: Exception) {
        }

        val savedHost = normalizeSourceHost(sp.getString("active_source_host", DEFAULT_HOST).orEmpty())
            ?: DEFAULT_HOST
        val customSources = if (savedHost !in DEFAULT_SOURCE_HOSTS && savedHost !in parsedCustom) {
            parsedCustom + savedHost
        } else {
            parsedCustom.toList()
        }
        val availableSources = (DEFAULT_SOURCE_HOSTS + customSources).distinct()

        minePrefsState = MinePreferencesState(
            adBlockEnabled = sp.getBoolean("ad_block_enabled", true),
            forceChineseEnabled = sp.getBoolean("force_chinese_enabled", true),
            dedupeVideosEnabled = sp.getBoolean("dedupe_videos_enabled", true),
            accentThemeIndex = sp.getInt("accent_theme_index", 0),
            activeSourceHost = savedHost,
            availableSources = availableSources,
            customSources = customSources,
        )
        menuSectionsState = buildDefaultMenuSections(savedHost)

        val hasRememberCookie = hasRememberLoginCookie()
        val savedName = sp.getString("account_display_name", "").orEmpty()
        if (hasRememberCookie) {
            mineAccountState = MineAccountState(isLoggedIn = true, displayName = savedName)
        }
    }

    private fun hasRememberLoginCookie(): Boolean {
        val cookies = CookieManager.getInstance()
            .getCookie("https://${minePrefsState.activeSourceHost}")
            .orEmpty()
        return cookies.contains("remember_web_", ignoreCase = true)
    }

    private fun updateMinePreferences(transform: (MinePreferencesState) -> MinePreferencesState) {
        val updated = transform(minePrefsState)
        minePrefsState = updated
        val customArray = JSONArray()
        updated.customSources.forEach { customArray.put(it) }
        getSharedPreferences("miss_prefs", MODE_PRIVATE).edit {
            putBoolean("ad_block_enabled", updated.adBlockEnabled)
            putBoolean("force_chinese_enabled", updated.forceChineseEnabled)
            putBoolean("dedupe_videos_enabled", updated.dedupeVideosEnabled)
            putInt("accent_theme_index", updated.accentThemeIndex)
            putString("active_source_host", updated.activeSourceHost)
            putString("custom_source_hosts", customArray.toString())
        }
    }

    private fun applyActiveSourceSwitch(newHost: String) {
        menuSectionsState = buildDefaultMenuSections(newHost)
        val hasCookie = hasRememberLoginCookie()
        val savedName = getSharedPreferences("miss_prefs", MODE_PRIVATE)
            .getString("account_display_name", "")
            .orEmpty()
        mineAccountState = if (hasCookie) {
            MineAccountState(isLoggedIn = true, displayName = savedName)
        } else {
            MineAccountState(isLoggedIn = false, displayName = "")
        }

        browsePane.lastFailedUrl = null
        browsePane.errorView.isVisible = false
        browsePane.pendingClearHistory = true
        loadChineseUrl(browsePane, currentHomeUrl())

        if (mineDetailContainer.isVisible) {
            closeMineDetail()
        }
    }

    private fun selectSourceHost(host: String) {
        val normalized = normalizeSourceHost(host) ?: return
        if (normalized == minePrefsState.activeSourceHost) return
        updateMinePreferences { prefs ->
            val updatedCustom = if (normalized !in DEFAULT_SOURCE_HOSTS && normalized !in prefs.customSources) {
                prefs.customSources + normalized
            } else {
                prefs.customSources
            }
            prefs.copy(
                activeSourceHost = normalized,
                customSources = updatedCustom,
                availableSources = (DEFAULT_SOURCE_HOSTS + updatedCustom).distinct(),
            )
        }
        applyActiveSourceSwitch(normalized)
        Toast.makeText(this, "已切换线路：$normalized", Toast.LENGTH_SHORT).show()
    }

    private fun addCustomSourceHost(raw: String) {
        val normalized = normalizeSourceHost(raw)
        if (normalized == null) {
            Toast.makeText(this, "域名格式无效，请输入如 missav.ai", Toast.LENGTH_SHORT).show()
            return
        }
        if (normalized in minePrefsState.availableSources) {
            if (normalized != minePrefsState.activeSourceHost) {
                selectSourceHost(normalized)
            } else {
                Toast.makeText(this, "当前已在使用该线路：$normalized", Toast.LENGTH_SHORT).show()
            }
            return
        }
        updateMinePreferences { prefs ->
            val updatedCustom = prefs.customSources + normalized
            prefs.copy(
                activeSourceHost = normalized,
                customSources = updatedCustom,
                availableSources = (DEFAULT_SOURCE_HOSTS + updatedCustom).distinct(),
            )
        }
        applyActiveSourceSwitch(normalized)
        Toast.makeText(this, "已添加并切换线路：$normalized", Toast.LENGTH_SHORT).show()
    }

    private fun removeCustomSourceHost(host: String) {
        if (host in DEFAULT_SOURCE_HOSTS) return
        val wasActive = minePrefsState.activeSourceHost == host
        updateMinePreferences { prefs ->
            val updatedCustom = prefs.customSources.filterNot { it == host }
            val nextActive = if (prefs.activeSourceHost == host) DEFAULT_HOST else prefs.activeSourceHost
            prefs.copy(
                activeSourceHost = nextActive,
                customSources = updatedCustom,
                availableSources = (DEFAULT_SOURCE_HOSTS + updatedCustom).distinct(),
            )
        }
        if (wasActive) {
            applyActiveSourceSwitch(minePrefsState.activeSourceHost)
        }
        Toast.makeText(this, "已删除自定义源：$host", Toast.LENGTH_SHORT).show()
    }

    private fun setupMineComposePage() {
        mineComposeView.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed,
        )
        mineComposeView.setContent {
            MineMiuixScreen(
                sections = menuSectionsState,
                account = mineAccountState,
                prefs = minePrefsState,
                showAccountSettings = isAccountSettingsOpen,
                onOpenAccountSettings = { openAccountSettings() },
                onOpenUrl = { url -> openInMine(url) },
                onOpenLogin = { openLoginInMine() },
                onLogout = { logoutAccount() },
                onSelectSource = { host -> selectSourceHost(host) },
                onAddCustomSource = { raw -> addCustomSourceHost(raw) },
                onRemoveCustomSource = { host -> removeCustomSourceHost(host) },
                onAdBlockChange = { enabled ->
                    updateMinePreferences { it.copy(adBlockEnabled = enabled) }
                },
                onForceChineseChange = { enabled ->
                    updateMinePreferences { it.copy(forceChineseEnabled = enabled) }
                },
                onDedupeVideosChange = { enabled ->
                    updateMinePreferences { it.copy(dedupeVideosEnabled = enabled) }
                    val toggleJs = "window.__missDedupeEnabled = $enabled; window.__missDedupeRun && window.__missDedupeRun();"
                    browsePane.webView.evaluateJavascript(toggleJs, null)
                    minePane.webView.evaluateJavascript(toggleJs, null)
                },
                onAccentThemeChange = { index ->
                    updateMinePreferences { it.copy(accentThemeIndex = index) }
                },
                onClearCache = {
                    browsePane.webView.clearCache(true)
                    minePane.webView.clearCache(true)
                    Toast.makeText(this, "已清理页面缓存，登录状态已保留", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebPane(pane: WebPane) {
        val webView = pane.webView
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.loadsImagesAutomatically = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.setSupportZoom(true)
        settings.mediaPlaybackRequiresUserGesture = false
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.setSupportMultipleWindows(false)
        settings.allowFileAccess = false
        settings.allowContentAccess = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean {
                val uri = request.url
                val scheme = uri.scheme ?: return true
                if ((scheme != "http") && (scheme != "https")) {
                    return !request.hasGesture() || openExternal(uri)
                }
                return when {
                    isChallengeHost(uri.host) -> false
                    isBlockedUrl(uri) -> true
                    isInternalHost(uri.host) -> {
                        val cnUrl = forceChineseUrl(uri)
                        if (cnUrl != null) {
                            loadChineseUrl(pane, cnUrl)
                            true
                        } else {
                            false
                        }
                    }
                    !request.hasGesture() -> true
                    else -> openExternal(uri)
                }
            }

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                if (isBlockedUrl(request.url)) {
                    return emptyResponse()
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank()) {
                    val cnUrl = forceChineseUrl(url.toUri())
                    if ((cnUrl != null) && (url != pane.lastForcedFromUrl)) {
                        pane.lastForcedFromUrl = url
                        webView.stopLoading()
                        webView.loadUrl(cnUrl, CHINESE_HEADERS)
                        return
                    }
                }
                pane.hasMainFrameError = false
                pane.progressBar.isVisible = true
                pane.errorView.isVisible = false
                if (!isChallengeUrl(url)) {
                    injectAdBlocker(webView)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                pane.progressBar.isVisible = false
                pane.swipeRefresh.isRefreshing = false
                CookieManager.getInstance().flush()
                if (pane.pendingClearHistory && !url.isNullOrBlank() && (url != "about:blank")) {
                    webView.clearHistory()
                    pane.pendingClearHistory = false
                }
                pane.onHistoryChanged?.invoke()
                if (!pane.hasMainFrameError) {
                    pane.lastFailedUrl = null
                    pane.errorView.isVisible = false
                    if (!isChallengeUrl(url)) {
                        injectAdBlocker(webView)
                        injectPlayerEnhancements(webView)
                        syncAccountFromPage(webView)
                        if ((pane === minePane) && pendingTriggerLoginModal) {
                            pendingTriggerLoginModal = false
                            triggerSiteLoginModal(webView)
                        }
                    }
                    if (pane.syncMenuOnFinish && !isChallengeUrl(url)) {
                        syncMenuFromPage(webView)
                    }
                }
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                if (!isChallengeUrl(url)) {
                    injectPlayerEnhancements(webView)
                }
                pane.onHistoryChanged?.invoke()
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    pane.hasMainFrameError = true
                    pane.lastFailedUrl = request.url.toString()
                    showPaneError(pane, error.description?.toString() ?: "网络错误")
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?,
            ): Boolean = false

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                pane.progressBar.progress = newProgress
                pane.progressBar.isVisible = newProgress in (1..99)
                if (newProgress > 80) {
                    pane.swipeRefresh.isRefreshing = false
                }
            }

            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                val intent = try {
                    fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                } catch (_: Exception) {
                    Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                }
                return try {
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    filePathCallback = null
                    Toast.makeText(this@MainActivity, "无法打开文件选择器", Toast.LENGTH_SHORT).show()
                    false
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null) return
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                fullscreenPane = pane
                fullscreenContainer.isVisible = true
                fullscreenContainer.setFullscreenVideoView(view)
                floatingDockBlur.isVisible = false
                pane.swipeRefresh.isEnabled = false
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                enterFullscreen()
            }

            override fun onHideCustomView() {
                hideCustomView()
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            handleDownload(url, userAgent, contentDisposition, mimeType)
        }

        pane.swipeRefresh.setColorSchemeResources(R.color.accent)
        pane.swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.brand)
        pane.swipeRefresh.setOnRefreshListener {
            if (pane.errorView.isVisible) {
                reloadPane(pane)
            } else {
                webView.reload()
            }
        }

        webView.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            pane.swipeRefresh.isEnabled = (scrollY == 0) && (customView == null)
            val isActiveBrowseRoot = (pane === browsePane) && !isMineTabActive && !isDockInReturnMode
            if (isActiveBrowseRoot) {
                val dy = scrollY - oldScrollY
                if ((dy > 18) && (scrollY > 120)) {
                    setDockHidden(hidden = true)
                } else if ((dy < -12) || (scrollY <= 40)) {
                    setDockHidden(hidden = false)
                }
            }
        }
    }

    private fun setupFloatingBlurDock() {
        floatingDockBlur.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, view.height / 2f)
            }
        }
        floatingDockBlur.clipToOutline = true
        floatingDockBlur.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            v.invalidateOutline()
        }
        floatingDockBlur.setupWith(blurTarget)
            .setBlurRadius(22f)

        tabBrowse.setOnClickListener {
            if (isMineTabActive) {
                showMineTab(show = false, animate = true)
            } else {
                browsePane.webView.scrollTo(0, 0)
            }
        }
        tabMenu.setOnClickListener {
            if (!isMineTabActive) {
                showMineTab(show = true, animate = true)
            } else if (mineDetailContainer.isVisible) {
                closeMineDetail()
            } else if (isAccountSettingsOpen) {
                closeAccountSettings()
            }
        }
        btnDockBack.setOnClickListener {
            when {
                isMineTabActive && mineDetailContainer.isVisible -> navigateBackInMineDetail()
                isMineTabActive && isAccountSettingsOpen -> closeAccountSettings()
                !isMineTabActive && hasRealBrowseBackHistory() -> navigateBackInBrowse()
            }
        }
        btnDockSearch.setOnClickListener {
            openInlineModuleSearch()
        }
        val submitInlineSearch = {
            val query = dockSearchInput.text?.toString().orEmpty().trim()
            val scope = activeModuleSearchScope ?: resolveModuleSearchScope(minePane.webView.url)
            closeInlineModuleSearch(hideKeyboard = true)
            executeModuleSearch(scope, query)
        }
        btnDockSearchSubmit.setOnClickListener {
            submitInlineSearch()
        }
        dockSearchInput.doAfterTextChanged { editable ->
            btnDockSearchSubmit.isVisible = !editable.isNullOrBlank()
        }
        btnDockSearchClear.setOnClickListener {
            val currentText = dockSearchInput.text?.toString().orEmpty()
            if (currentText.isNotEmpty()) {
                dockSearchInput.setText("")
                if (activeLocalFilterQuery.isNotEmpty()) {
                    applyLocalPageFilter("")
                }
            } else {
                closeInlineModuleSearch(hideKeyboard = true)
            }
        }
        dockSearchInput.setOnEditorActionListener { _, actionId, event ->
            val isEnter = (event != null) &&
                (event.keyCode == KeyEvent.KEYCODE_ENTER) &&
                (event.action == KeyEvent.ACTION_DOWN)
            if ((actionId == EditorInfo.IME_ACTION_SEARCH) || (actionId == EditorInfo.IME_ACTION_DONE) || isEnter) {
                submitInlineSearch()
                true
            } else {
                false
            }
        }
        showMineTab(show = false, animate = false)
        setDockReturnMode(returnMode = false, animate = false)
    }

    private fun setDockReturnMode(returnMode: Boolean, animate: Boolean) {
        if ((isDockInReturnMode == returnMode) && animate) return
        isDockInReturnMode = returnMode
        dockTabsMode.animate().cancel()
        dockReturnMode.animate().cancel()

        val density = resources.displayMetrics.density
        val targetHeight = ((if (returnMode) 40f else 48f) * density).toInt()
        val applyTargetHeight = {
            floatingDockBlur.updateLayoutParams<ViewGroup.LayoutParams> {
                height = targetHeight
            }
            floatingDockBlur.invalidateOutline()
        }

        if (!animate) {
            applyTargetHeight()
            dockTabsMode.isVisible = !returnMode
            dockTabsMode.alpha = 1f
            dockTabsMode.scaleX = 1f
            dockTabsMode.scaleY = 1f
            dockReturnMode.isVisible = returnMode
            dockReturnMode.alpha = 1f
            dockReturnMode.scaleX = 1f
            dockReturnMode.scaleY = 1f
            return
        }

        val outView: View = if (returnMode) dockTabsMode else dockReturnMode
        val inView: View = if (returnMode) dockReturnMode else dockTabsMode

        outView.animate()
            .alpha(0f)
            .scaleX(0.92f)
            .scaleY(0.92f)
            .setDuration(110L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                outView.isVisible = false
                outView.alpha = 1f
                outView.scaleX = 1f
                outView.scaleY = 1f

                applyTargetHeight()
                inView.alpha = 0f
                inView.scaleX = 0.92f
                inView.scaleY = 0.92f
                inView.isVisible = true
                inView.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(190L)
                    .setInterpolator(OvershootInterpolator(0.9f))
                    .start()
            }
            .start()
    }

    private fun setDockHidden(hidden: Boolean) {
        if (isDockHidden == hidden) return
        isDockHidden = hidden
        val targetY = if (hidden) (100f * resources.displayMetrics.density) else 0f
        floatingDockBlur.animate()
            .translationY(targetY)
            .alpha(if (hidden) 0f else 1f)
            .setDuration(200L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun showMineTab(show: Boolean, animate: Boolean) {
        isMineTabActive = show
        setDockHidden(hidden = false)

        val tabWidth = tabBrowse.width.takeIf { it > 0 }?.toFloat()
            ?: (82f * resources.displayMetrics.density)
        val indicatorTargetX = if (show) tabWidth else 0f
        dockIndicator.animate().cancel()
        if (animate) {
            dockIndicator.animate()
                .translationX(indicatorTargetX)
                .setDuration(280L)
                .setInterpolator(OvershootInterpolator(0.85f))
                .start()
        } else {
            dockIndicator.translationX = indicatorTargetX
        }

        if (animate) {
            val activeIcon = if (show) tabMenuIcon else tabBrowseIcon
            activeIcon.animate().cancel()
            activeIcon.scaleX = 0.84f
            activeIcon.scaleY = 0.84f
            activeIcon.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240L)
                .setInterpolator(OvershootInterpolator(1.6f))
                .start()
        }

        if (show) {
            browsePane.webView.onPause()
            if (mineDetailContainer.isVisible) {
                minePane.webView.onResume()
            }
            mineContainer.animate().cancel()
            if (animate) {
                mineContainer.alpha = 0f
                mineContainer.scaleX = 0.985f
                mineContainer.scaleY = 0.985f
                mineContainer.isVisible = true
                mineContainer.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(190L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction { browseContainer.isInvisible = true }
                    .start()
            } else {
                mineContainer.alpha = 1f
                mineContainer.scaleX = 1f
                mineContainer.scaleY = 1f
                mineContainer.isVisible = true
                browseContainer.isInvisible = true
            }
        } else {
            minePane.webView.onPause()
            browsePane.webView.onResume()
            browseContainer.isInvisible = false
            mineContainer.animate().cancel()
            if (animate && mineContainer.isVisible) {
                mineContainer.animate()
                    .alpha(0f)
                    .scaleX(0.985f)
                    .scaleY(0.985f)
                    .setDuration(160L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction {
                        mineContainer.isVisible = false
                        mineContainer.alpha = 1f
                        mineContainer.scaleX = 1f
                        mineContainer.scaleY = 1f
                    }
                    .start()
            } else {
                mineContainer.isVisible = false
            }
        }

        val activeColor = "#FFFFFF".toColorInt()
        val inactiveColor = "#A0A0AA".toColorInt()

        ImageViewCompat.setImageTintList(
            tabBrowseIcon,
            ColorStateList.valueOf(if (show) inactiveColor else activeColor),
        )
        tabBrowseLabel.setTextColor(if (show) inactiveColor else activeColor)
        tabBrowseLabel.setTypeface(null, if (show) Typeface.NORMAL else Typeface.BOLD)

        ImageViewCompat.setImageTintList(
            tabMenuIcon,
            ColorStateList.valueOf(if (show) activeColor else inactiveColor),
        )
        tabMenuLabel.setTextColor(if (show) activeColor else inactiveColor)
        tabMenuLabel.setTypeface(null, if (show) Typeface.BOLD else Typeface.NORMAL)

        syncDockState(animate = animate)
    }

    private fun isHomePageUrl(url: String?): Boolean {
        if (url.isNullOrBlank() || (url == "about:blank")) return true
        val path = url.toUri().encodedPath.orEmpty().trimEnd('/')
        return path.isEmpty() || Regex("^(/dm\\d+)?/(cn|ja|en|ko|ms|th|de|fr|vi|id|fil|pt)?$", RegexOption.IGNORE_CASE).matches(path)
    }

    private fun hasRealBrowseBackHistory(): Boolean {
        if (browsePane.pendingClearHistory) return false
        val currentUrl = browsePane.webView.url
        if (isHomePageUrl(currentUrl)) return false
        val history = browsePane.webView.copyBackForwardList()
        val idx = history.currentIndex
        if (idx <= 0) return false
        val prevUrl = history.getItemAtIndex(idx - 1)?.url.orEmpty()
        return prevUrl.isNotBlank() && (prevUrl != "about:blank")
    }

    private fun hasRealMineBackHistory(): Boolean {
        if (minePane.pendingClearHistory) return false
        val history = minePane.webView.copyBackForwardList()
        val idx = history.currentIndex
        if (idx <= 0) return false
        val prevUrl = history.getItemAtIndex(idx - 1)?.url.orEmpty()
        return prevUrl.isNotBlank() && (prevUrl != "about:blank")
    }

    private fun syncDockState(animate: Boolean) {
        if (isDockInSearchMode) return
        val returnMode = if (isMineTabActive) {
            mineDetailContainer.isVisible || isAccountSettingsOpen
        } else {
            hasRealBrowseBackHistory()
        }
        if (returnMode) {
            setDockHidden(hidden = false)
        }
        setDockReturnMode(returnMode = returnMode, animate = animate)

        val currentMineUrl = minePane.webView.url.orEmpty()
        val onModuleSearchResults = isMineTabActive &&
            mineDetailContainer.isVisible &&
            (preSearchHistoryIndex >= 0) &&
            currentMineUrl.lowercase().contains("/search/")
        if (isMineTabActive && mineDetailContainer.isVisible && (preSearchHistoryIndex >= 0)) {
            val currentIdx = minePane.webView.copyBackForwardList().currentIndex
            if (currentIdx <= preSearchHistoryIndex) {
                preSearchHistoryIndex = -1
                activeModuleSearchScope = null
            }
        }

        dockReturnTitle.text = when {
            isMineTabActive && mineDetailContainer.isVisible && activeLocalFilterQuery.isNotEmpty() -> "退出筛选"
            onModuleSearchResults -> "退出搜索"
            else -> getString(R.string.action_back)
        }

        btnDockSearch.isVisible = isMineTabActive &&
            mineDetailContainer.isVisible &&
            !awaitingLoginCompletion &&
            isSearchableModuleUrl(currentMineUrl)
    }

    private data class ModuleSearchScope(
        val label: String,
        val isLocalFilter: Boolean,
        val keywordTag: String = "",
        val filterParam: String = "",
    )

    private fun isSearchableModuleUrl(url: String?): Boolean {
        if (url.isNullOrBlank() || (url == "about:blank")) return false
        val path = url.toUri().encodedPath.orEmpty().lowercase()
        // Hide search icon on individual video code pages (e.g. /cn/pred-196-uncensored-leak)
        if (Regex("/[a-z]{2,6}-\\d{2,5}").containsMatchIn(path)) return false
        return path.contains("/cn/") || path.endsWith("/cn")
    }

    private fun resolveModuleSearchScope(url: String?): ModuleSearchScope {
        val path = url.orEmpty().toUri().encodedPath.orEmpty().lowercase()
        return when {
            path.contains("/saved/actresses") -> ModuleSearchScope("女优收藏", isLocalFilter = true)
            path.contains("/saved") -> ModuleSearchScope("影片收藏", isLocalFilter = true)
            path.contains("/history") -> ModuleSearchScope("观看历史", isLocalFilter = true)
            path.contains("/playlists") -> ModuleSearchScope("播放列表", isLocalFilter = true)
            path.contains("/uncensored-leak") -> ModuleSearchScope("无码流出", isLocalFilter = false, keywordTag = "无码流出")
            path.contains("/chinese-subtitle") -> ModuleSearchScope("中文字幕", isLocalFilter = false, filterParam = "chinese-subtitle")
            path.contains("/fc2") -> ModuleSearchScope("FC2", isLocalFilter = false, keywordTag = "FC2")
            path.contains("/siro") -> ModuleSearchScope("SIRO", isLocalFilter = false, keywordTag = "SIRO")
            path.contains("/luxu") -> ModuleSearchScope("LUXU", isLocalFilter = false, keywordTag = "LUXU")
            path.contains("/gana") -> ModuleSearchScope("GANA", isLocalFilter = false, keywordTag = "GANA")
            path.contains("/maan") -> ModuleSearchScope("PRESTIGE", isLocalFilter = false, keywordTag = "MAAN")
            path.contains("/scute") -> ModuleSearchScope("S-CUTE", isLocalFilter = false, keywordTag = "S-CUTE")
            path.contains("/ara") -> ModuleSearchScope("ARA", isLocalFilter = false, keywordTag = "ARA")
            path.contains("/heyzo") -> ModuleSearchScope("HEYZO", isLocalFilter = false, keywordTag = "HEYZO")
            path.contains("/tokyohot") -> ModuleSearchScope("东京热", isLocalFilter = false, keywordTag = "东京热")
            path.contains("/1pondo") -> ModuleSearchScope("一本道", isLocalFilter = false, keywordTag = "一本道")
            path.contains("/caribbeancom") -> ModuleSearchScope("加勒比", isLocalFilter = false, keywordTag = "加勒比")
            path.contains("/10musume") -> ModuleSearchScope("天然むすめ", isLocalFilter = false, keywordTag = "天然むすめ")
            path.contains("/madou") -> ModuleSearchScope("麻豆传媒", isLocalFilter = false, keywordTag = "麻豆")
            path.contains("/twav") -> ModuleSearchScope("TWAV", isLocalFilter = false, keywordTag = "TWAV")
            path.contains("/genres/vr") -> ModuleSearchScope("VR", isLocalFilter = false, keywordTag = "VR")
            else -> ModuleSearchScope("当前模块", isLocalFilter = false)
        }
    }

    private fun openInlineModuleSearch() {
        val currentUrl = minePane.webView.url
        val scope = if (currentUrl.orEmpty().lowercase().contains("/search/") && (activeModuleSearchScope != null)) {
            activeModuleSearchScope!!
        } else {
            resolveModuleSearchScope(currentUrl)
        }
        activeModuleSearchScope = scope

        dockSearchInput.hint = when {
            scope.isLocalFilter -> "在「${scope.label}」中筛选…"
            scope.keywordTag.isNotEmpty() -> "在「${scope.label}」中搜索…"
            else -> "输入番号、女优或关键词…"
        }
        if (scope.isLocalFilter && activeLocalFilterQuery.isNotEmpty()) {
            dockSearchInput.setText(activeLocalFilterQuery)
            dockSearchInput.setSelection(activeLocalFilterQuery.length)
        } else {
            dockSearchInput.setText("")
        }

        val transition = AutoTransition().apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
        }
        TransitionManager.beginDelayedTransition(mainContent, transition)

        isDockInSearchMode = true
        dockTabsMode.isVisible = false
        dockReturnMode.isVisible = false
        dockSearchMode.isVisible = true

        val density = resources.displayMetrics.density
        val maxPillWidth = (resources.displayMetrics.widthPixels - (32 * density).toInt())
            .coerceAtMost((340 * density).toInt())
        dockSearchMode.updateLayoutParams<ViewGroup.LayoutParams> {
            width = maxPillWidth
        }
        floatingDockBlur.updateLayoutParams<ViewGroup.LayoutParams> {
            height = (42 * density).toInt()
        }
        floatingDockBlur.isVisible = true
        floatingDockBlur.invalidateOutline()

        dockSearchInput.requestFocus()
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(dockSearchInput, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeInlineModuleSearch(hideKeyboard: Boolean) {
        if (!isDockInSearchMode) return
        if (hideKeyboard) {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(dockSearchInput.windowToken, 0)
            dockSearchInput.clearFocus()
        }

        val transition = AutoTransition().apply {
            duration = 200L
            interpolator = DecelerateInterpolator()
        }
        TransitionManager.beginDelayedTransition(mainContent, transition)

        isDockInSearchMode = false
        dockSearchMode.isVisible = false
        dockReturnMode.isVisible = true
        floatingDockBlur.updateLayoutParams<ViewGroup.LayoutParams> {
            height = (40 * resources.displayMetrics.density).toInt()
        }
        floatingDockBlur.invalidateOutline()
        syncDockState(animate = false)
    }

    private fun applyLocalPageFilter(query: String) {
        activeLocalFilterQuery = query
        val escaped = org.json.JSONObject.quote(query.lowercase())
        val js = """
            (function() {
              try {
                const q = $escaped;
                const cards = Array.from(document.querySelectorAll('.thumbnail, .grid > div, [class*="grid-cols"] > div'));
                let matched = 0;
                for (const c of cards) {
                  if (!c.querySelector('a[href], img')) continue;
                  if (!q) {
                    c.removeAttribute('data-miss-filtered-out');
                    if (c.getAttribute('data-miss-deduped') !== '1') {
                      c.style.removeProperty('display');
                    }
                    matched++;
                  } else {
                    const text = (c.innerText || c.textContent || '').toLowerCase();
                    if (text.includes(q)) {
                      c.removeAttribute('data-miss-filtered-out');
                      if (c.getAttribute('data-miss-deduped') !== '1') {
                        c.style.removeProperty('display');
                      }
                      matched++;
                    } else {
                      c.setAttribute('data-miss-filtered-out', '1');
                      c.style.setProperty('display', 'none', 'important');
                    }
                  }
                }
                return matched;
              } catch (e) { return -1; }
            })();
        """.trimIndent()
        minePane.webView.evaluateJavascript(js) {
            syncDockState(animate = false)
        }
    }

    private fun executeModuleSearch(scope: ModuleSearchScope, query: String) {
        if (scope.isLocalFilter) {
            applyLocalPageFilter(query)
            return
        }

        if (query.isEmpty()) return
        if (preSearchHistoryIndex < 0) {
            preSearchHistoryIndex = minePane.webView.copyBackForwardList().currentIndex
        }
        val searchTerm = if (scope.keywordTag.isNotEmpty() && !query.contains(scope.keywordTag, ignoreCase = true)) {
            "${scope.keywordTag}+$query"
        } else {
            query
        }
        val base = "https://${minePrefsState.activeSourceHost}/cn/search/${Uri.encode(searchTerm)}"
        val targetUrl = if (scope.filterParam.isNotEmpty()) {
            "$base?filters=${scope.filterParam}"
        } else {
            base
        }
        loadChineseUrl(minePane, targetUrl)
    }

    private fun normalizedRoutePath(url: String?): String {
        if (url.isNullOrBlank() || (url == "about:blank")) return ""
        val rawPath = url.toUri().encodedPath.orEmpty().lowercase()
        val withoutMirrorPrefix = rawPath.replace(Regex("^/dm\\d+(?=/|$)"), "")
        return withoutMirrorPrefix.trimEnd('/')
    }

    /**
     * Walks back through WebView history skipping consecutive entries that share the same route path
     * (e.g. ?filters=individual, ?sort=..., ?page=2 on the same category/list page).
     * Returns a negative offset suitable for goBackOrForward(), or 0 if no earlier distinct route exists.
     */
    private fun findDistinctPreviousRouteSteps(webView: WebView): Int {
        val history = webView.copyBackForwardList()
        val currentIdx = history.currentIndex
        if (currentIdx <= 0) return 0
        val currentPath = normalizedRoutePath(history.getItemAtIndex(currentIdx)?.url ?: webView.url)
        for (i in (currentIdx - 1) downTo 0) {
            val candidateUrl = history.getItemAtIndex(i)?.url.orEmpty()
            if (candidateUrl.isBlank() || (candidateUrl == "about:blank")) continue
            val candidatePath = normalizedRoutePath(candidateUrl)
            if (candidatePath != currentPath) {
                return i - currentIdx
            }
        }
        return 0
    }

    private fun navigateBackInBrowse() {
        val steps = findDistinctPreviousRouteSteps(browsePane.webView)
        if ((steps < 0) && browsePane.webView.canGoBackOrForward(steps)) {
            browsePane.webView.goBackOrForward(steps)
        } else if (browsePane.webView.canGoBack()) {
            browsePane.webView.goBack()
        }
    }

    private fun navigateBackInMineDetail() {
        if (isDockInSearchMode) {
            closeInlineModuleSearch(hideKeyboard = true)
            return
        }
        // 1. If local page filter is active, exit filter first and stay on original page
        if (activeLocalFilterQuery.isNotEmpty()) {
            applyLocalPageFilter("")
            return
        }
        // 2. If currently on a module search results page, one tap jumps straight back to pre-search module page
        val currentUrl = minePane.webView.url.orEmpty().lowercase()
        if ((preSearchHistoryIndex >= 0) && currentUrl.contains("/search/")) {
            val currentIdx = minePane.webView.copyBackForwardList().currentIndex
            val steps = preSearchHistoryIndex - currentIdx
            if ((steps < 0) && minePane.webView.canGoBackOrForward(steps)) {
                preSearchHistoryIndex = -1
                activeModuleSearchScope = null
                minePane.webView.goBackOrForward(steps)
                return
            }
        }
        // 3. Skip same-path filter/sort/pagination entries (e.g. ?filters=individual) so Back returns
        //    directly to「我的」from a filtered module list, while video -> list still steps back naturally.
        if (hasRealMineBackHistory()) {
            val steps = findDistinctPreviousRouteSteps(minePane.webView)
            if ((steps < 0) && minePane.webView.canGoBackOrForward(steps)) {
                minePane.webView.goBackOrForward(steps)
                return
            }
        }
        closeMineDetail()
    }

    private fun openAccountSettings() {
        isAccountSettingsOpen = true
        btnDockSearch.isVisible = false
        setDockHidden(hidden = false)
        setDockReturnMode(returnMode = true, animate = true)
    }

    private fun closeAccountSettings() {
        isAccountSettingsOpen = false
        setDockHidden(hidden = false)
        setDockReturnMode(returnMode = false, animate = true)
    }

    private fun openLoginInMine() {
        pendingTriggerLoginModal = true
        awaitingLoginCompletion = true
        openInMine(currentHomeUrl())
        startLoginCompletionWatcher()
    }

    private fun startLoginCompletionWatcher() {
        stopLoginCompletionWatcher()
        val runnable = object : Runnable {
            override fun run() {
                if (!awaitingLoginCompletion || !mineDetailContainer.isVisible) {
                    stopLoginCompletionWatcher()
                    return
                }
                if (hasRememberLoginCookie()) {
                    completeLoginFlow()
                    return
                }
                syncAccountFromPage(minePane.webView)
                mainHandler.postDelayed(this, 600L)
            }
        }
        loginPollRunnable = runnable
        mainHandler.postDelayed(runnable, 1200L)
    }

    private fun stopLoginCompletionWatcher() {
        loginPollRunnable?.let { mainHandler.removeCallbacks(it) }
        loginPollRunnable = null
    }

    private fun completeLoginFlow() {
        if (!awaitingLoginCompletion) return
        awaitingLoginCompletion = false
        stopLoginCompletionWatcher()
        CookieManager.getInstance().flush()
        mineAccountState = mineAccountState.copy(isLoggedIn = true)
        browsePane.webView.reload()
        closeMineDetail()
        Toast.makeText(this, "登录成功", Toast.LENGTH_SHORT).show()
    }

    private fun logoutAccount() {
        CookieManager.getInstance().removeAllCookies {
            CookieManager.getInstance().flush()
            getSharedPreferences("miss_prefs", MODE_PRIVATE).edit {
                remove("account_display_name")
            }
            runOnUiThread {
                mineAccountState = MineAccountState(isLoggedIn = false, displayName = "")
                browsePane.webView.reload()
                Toast.makeText(this, "已退出当前账号", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun triggerSiteLoginModal(webView: WebView) {
        val js = """
            (function() {
              try {
                function isVisible(el) {
                  if (!el) return false;
                  const s = window.getComputedStyle(el);
                  return s && s.display !== 'none' && s.visibility !== 'hidden' && el.offsetHeight > 0;
                }

                function tryAlpineOpen() {
                  // 1. Try Alpine.js v3 _x_dataStack reactive properties
                  const roots = Array.from(document.querySelectorAll('[x-data]'));
                  for (const root of roots) {
                    const stack = root._x_dataStack;
                    if (!Array.isArray(stack)) continue;
                    for (const data of stack) {
                      if (!data || typeof data !== 'object') continue;
                      for (const key of Object.keys(data)) {
                        const lk = key.toLowerCase();
                        if ((lk.includes('login') || lk.includes('auth')) && typeof data[key] === 'boolean') {
                          data[key] = true;
                        } else if ((lk === 'modal' || lk === 'authmodal' || lk === 'showmodal') && typeof data[key] === 'string') {
                          data[key] = 'login';
                        } else if ((lk === 'modal' || lk === 'showmodal' || lk === 'open') && root.querySelector('#login_email') && typeof data[key] === 'boolean') {
                          data[key] = true;
                        }
                      }
                    }
                  }

                  // 2. Dispatch common Alpine custom events
                  ['open-login', 'open-auth', 'show-login', 'login'].forEach(evt => {
                    window.dispatchEvent(new CustomEvent(evt, { detail: 'login' }));
                  });

                  // 3. Click any login trigger element (even inside hidden nav)
                  const loginBtn = Array.from(document.querySelectorAll('a, button')).find(el => {
                    if (el.closest('[role="dialog"]')) return false;
                    const t = (el.textContent || '').trim();
                    const attrs = Array.from(el.attributes || []).map(a => a.name + '=' + a.value).join(' ').toLowerCase();
                    return attrs.includes('login') || attrs.includes('auth') || /^(登录|登入|login|sign in)$/i.test(t);
                  });
                  if (loginBtn) loginBtn.click();
                }

                function forceShowLoginDialog() {
                  const emailInput = document.getElementById('login_email');
                  if (!emailInput || isVisible(emailInput)) return;
                  const dialog = emailInput.closest('[role="dialog"]') || emailInput.closest('div.fixed') || emailInput.closest('form');
                  if (!dialog) return;

                  // Reveal dialog and its hidden ancestors up to body (without !important so Alpine can close it)
                  let cur = emailInput;
                  while (cur && cur !== document.body) {
                    cur.removeAttribute('x-cloak');
                    if (window.getComputedStyle(cur).display === 'none') {
                      cur.style.display = 'block';
                    }
                    if (cur === dialog) break;
                    cur = cur.parentElement;
                  }
                  dialog.style.display = 'flex';
                  dialog.style.alignItems = 'center';
                  dialog.style.justifyContent = 'center';
                  dialog.style.position = 'fixed';
                  dialog.style.inset = '0';
                  dialog.style.zIndex = '2147483640';
                  dialog.style.background = 'rgba(0,0,0,0.72)';

                  // Hide sibling register/forgot/change-password forms so only Login panel is visible
                  const loginPanel = emailInput.closest('form') ? emailInput.closest('form').parentElement : null;
                  if (loginPanel && loginPanel.parentElement) {
                    Array.from(loginPanel.parentElement.children).forEach(sib => {
                      if (sib !== loginPanel && sib.querySelector('#register_email, #forget_email, #change_password_old_password')) {
                        sib.style.setProperty('display', 'none', 'important');
                      }
                    });
                  }
                  emailInput.focus();
                }

                tryAlpineOpen();
                setTimeout(function() {
                  const emailInput = document.getElementById('login_email');
                  if (!isVisible(emailInput)) {
                    tryAlpineOpen();
                    setTimeout(forceShowLoginDialog, 250);
                  }
                }, 400);
              } catch (e) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun syncAccountFromPage(webView: WebView) {
        val hasCookieLogin = hasRememberLoginCookie()
        val js = """
            (function() {
              try {
                const allBtns = Array.from(document.querySelectorAll('a, button, form'));
                const logoutEl = document.querySelector(
                  'form[action*="logout"], a[href*="logout"], button[onclick*="logout"], [x-on\\:click*="logout" i]'
                ) || allBtns.find(el => {
                  const t = (el.textContent || '').trim();
                  const attrs = Array.from(el.attributes || []).map(a => (a.name + '=' + a.value)).join(' ').toLowerCase();
                  return /^(登出|退出|退出登录|退出登入|sign out|log ?out)$/i.test(t) || attrs.includes('logout');
                });
                const path = (window.location.pathname || '').toLowerCase();
                const onAccountPage = /\/(saved|history|playlists)/.test(path) &&
                  !!Array.from(document.querySelectorAll('button, a, span, div')).find(el =>
                    /^(我的帐户|我的账户|我的帳戶|影片收藏|观看历史|播放列表|女优收藏)$/.test((el.textContent || '').trim().replace(/\s+/g, ''))
                  );
                const navHasLoginBtn = !!Array.from(document.querySelectorAll('nav a, nav button, header a, header button')).find(el => {
                  const t = (el.textContent || '').trim();
                  return /^(登录|登入|login|sign in)$/i.test(t);
                });
                const changePwdLink = !!Array.from(document.querySelectorAll('nav a, nav button')).find(el =>
                  /更改密码|修改密码|change password/i.test((el.textContent || '').trim())
                );
                let name = '';
                const userEl = document.querySelector('[x-data] .user-name, nav a[href*="/users/"], nav button[aria-label*="user" i]');
                if (userEl) {
                  name = (userEl.textContent || '').trim().replace(/\s+/g, ' ');
                }
                if (!name && logoutEl) {
                  const menu = logoutEl.closest('div, ul, nav');
                  if (menu) {
                    const emailLike = (menu.innerText || '').match(/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/);
                    if (emailLike) name = emailLike[0];
                  }
                }
                if (!name) {
                  const bodyHtml = document.body ? document.body.innerHTML : '';
                  const userMatch = bodyHtml.match(/["']username["']\s*:\s*["']([^"']{2,32})["']/i) ||
                    bodyHtml.match(/["']email["']\s*:\s*["']([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,})["']/i);
                  if (userMatch && userMatch[1]) {
                    name = userMatch[1];
                  }
                }
                const domLoggedIn = !!(logoutEl || onAccountPage || changePwdLink);
                return JSON.stringify({
                  loggedIn: domLoggedIn,
                  explicitGuest: !domLoggedIn && navHasLoginBtn,
                  name: name
                });
              } catch (e) {
                return JSON.stringify({ loggedIn: false, explicitGuest: false, name: '' });
              }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { raw ->
            try {
                val unwrapped = (JSONTokener(raw ?: return@evaluateJavascript).nextValue() as? String)
                    ?: return@evaluateJavascript
                val obj = org.json.JSONObject(unwrapped)
                val domLoggedIn = obj.optBoolean("loggedIn", false)
                val explicitGuest = obj.optBoolean("explicitGuest", false)
                val parsedName = obj.optString("name", "").trim()
                val loggedIn = when {
                    domLoggedIn || hasCookieLogin -> true
                    explicitGuest -> false
                    else -> mineAccountState.isLoggedIn
                }
                val finalName = parsedName.ifBlank {
                    if (loggedIn) mineAccountState.displayName else ""
                }
                mineAccountState = MineAccountState(isLoggedIn = loggedIn, displayName = finalName)
                if (loggedIn && finalName.isNotBlank()) {
                    getSharedPreferences("miss_prefs", MODE_PRIVATE).edit {
                        putString("account_display_name", finalName)
                    }
                }
                if (loggedIn && awaitingLoginCompletion) {
                    completeLoginFlow()
                }
            } catch (_: Exception) {
                if (hasCookieLogin && !mineAccountState.isLoggedIn) {
                    mineAccountState = mineAccountState.copy(isLoggedIn = true)
                    if (awaitingLoginCompletion) {
                        completeLoginFlow()
                    }
                }
            }
        }
    }

    private fun openInMine(url: String) {
        minePane.errorView.isVisible = false
        minePane.pendingClearHistory = true
        minePane.webView.onResume()
        setDockHidden(hidden = false)
        setDockReturnMode(returnMode = true, animate = true)

        val slideOffset = 48f * resources.displayMetrics.density
        mineDetailContainer.animate().cancel()
        mineDetailContainer.alpha = 0f
        mineDetailContainer.translationX = slideOffset
        mineDetailContainer.isVisible = true
        mineDetailContainer.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(230L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { mineComposeView.isVisible = false }
            .start()

        loadChineseUrl(minePane, url)
    }

    private fun closeMineDetail() {
        if (isDockInSearchMode) {
            closeInlineModuleSearch(hideKeyboard = true)
        }
        activeLocalFilterQuery = ""
        preSearchHistoryIndex = -1
        activeModuleSearchScope = null
        pendingTriggerLoginModal = false
        awaitingLoginCompletion = false
        stopLoginCompletionWatcher()
        minePane.webView.stopLoading()
        minePane.webView.onPause()
        mineComposeView.isVisible = true
        btnDockSearch.isVisible = false
        dockReturnTitle.text = getString(R.string.action_back)
        setDockHidden(hidden = false)
        setDockReturnMode(returnMode = isAccountSettingsOpen, animate = true)

        val slideOffset = 48f * resources.displayMetrics.density
        mineDetailContainer.animate().cancel()
        mineDetailContainer.animate()
            .alpha(0f)
            .translationX(slideOffset)
            .setDuration(190L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                mineDetailContainer.isVisible = false
                mineDetailContainer.alpha = 1f
                mineDetailContainer.translationX = 0f
                minePane.webView.loadUrl("about:blank")
                minePane.webView.clearHistory()
            }
            .start()
    }

    private fun syncMenuFromPage(webView: WebView) {
        val currentUrl = webView.url.orEmpty()
        if (!currentUrl.contains("/cn")) return

        val js = """
            (function() {
              try {
                const keys = [
                  { key: 'saved', fallbackTitle: '个人' },
                  { key: 'jav', fallbackTitle: '精选' },
                  { key: 'amateur', fallbackTitle: '素人' },
                  { key: 'uncensored', fallbackTitle: '无码' },
                  { key: 'madou', fallbackTitle: '亚洲' }
                ];
                const sections = [];
                for (const cfg of keys) {
                  const box = document.querySelector("nav [x-show=\"showDropdown === '" + cfg.key + "'\"]");
                  if (!box) continue;
                  const seen = new Set();
                  const items = [];
                  for (const a of Array.from(box.querySelectorAll('a[href]'))) {
                    const href = a.getAttribute('href') || '';
                    const text = (a.textContent || '').trim().replace(/\s+/g, ' ');
                    if (!href || href === '#' || !text || seen.has(href)) continue;
                    seen.add(href);
                    items.push({ title: text, url: href });
                  }
                  if (items.length > 0) {
                    sections.push({ key: cfg.key, title: cfg.fallbackTitle, items: items });
                  }
                }
                return JSON.stringify(sections);
              } catch (e) {
                return '[]';
              }
            })();
        """.trimIndent()

        webView.evaluateJavascript(js) { raw ->
            val parsed = parseSyncedMenuSections(raw)
            if (parsed.isNotEmpty()) {
                menuSectionsState = parsed
            }
        }
    }

    private fun parseSyncedMenuSections(rawJsResult: String?): List<MineMenuSection> {
        if (rawJsResult.isNullOrBlank() || (rawJsResult == "null")) return emptyList()
        return try {
            val unwrapped = (JSONTokener(rawJsResult).nextValue() as? String) ?: return emptyList()
            val array = JSONArray(unwrapped)
            val result = mutableListOf<MineMenuSection>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val key = obj.optString("key")
                val title = obj.optString("title")
                val itemsJson = obj.optJSONArray("items") ?: continue
                val items = mutableListOf<MineMenuItem>()
                for (j in 0 until itemsJson.length()) {
                    val itemObj = itemsJson.optJSONObject(j) ?: continue
                    val itemTitle = itemObj.optString("title").trim()
                    val rawUrl = itemObj.optString("url").trim()
                    if (itemTitle.isEmpty() || rawUrl.isEmpty()) continue
                    val uri = rawUrl.toUri()
                    if (!isInternalHost(uri.host) || isBlockedUrl(uri)) continue
                    val finalUrl = forceChineseUrl(uri) ?: rawUrl
                    items.add(MineMenuItem(itemTitle, finalUrl))
                }
                if (items.isNotEmpty()) {
                    result.add(MineMenuSection(key = key, title = title, items = items))
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun forceChineseUrl(uri: Uri): String? {
        if (!minePrefsState.forceChineseEnabled) return null
        if (!isInternalHost(uri.host)) return null
        if (uri.query.orEmpty().contains("__cf_chl", ignoreCase = true)) return null
        val path = uri.encodedPath.orEmpty()
        if (SKIP_LOCALE_PREFIXES.any { path.startsWith(it, ignoreCase = true) }) {
            return null
        }
        val newPath = when {
            path.isEmpty() || (path == "/") -> "/cn"
            else -> {
                val match = NON_CN_LOCALE_REGEX.matchEntire(path) ?: return null
                val dmPrefix = match.groupValues[1]
                val rest = match.groupValues[3]
                "$dmPrefix/cn$rest"
            }
        }
        return uri.buildUpon()
            .encodedPath(newPath)
            .build()
            .toString()
    }

    private fun loadChineseUrl(pane: WebPane, url: String) {
        val finalUrl = forceChineseUrl(url.toUri()) ?: url
        pane.lastForcedFromUrl = null
        pane.webView.loadUrl(finalUrl, CHINESE_HEADERS)
    }

    private fun reloadPane(pane: WebPane) {
        val targetUrl = pane.lastFailedUrl
            ?: pane.webView.url?.takeIf { it != "about:blank" }
            ?: currentHomeUrl()
        pane.errorView.isVisible = false
        loadChineseUrl(pane, targetUrl)
    }

    private fun showPaneError(pane: WebPane, message: String) {
        pane.errorMessage.text = message.ifBlank { getString(R.string.error_check_network) }
        pane.errorView.isVisible = true
        pane.progressBar.isVisible = false
        pane.swipeRefresh.isRefreshing = false
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(enabled = true) {
                override fun handleOnBackPressed() {
                    when {
                        customView != null -> {
                            hideCustomView()
                        }
                        isDockInSearchMode -> {
                            closeInlineModuleSearch(hideKeyboard = true)
                        }
                        isMineTabActive && mineDetailContainer.isVisible -> {
                            navigateBackInMineDetail()
                        }
                        isMineTabActive && isAccountSettingsOpen -> {
                            closeAccountSettings()
                        }
                        isMineTabActive -> {
                            showMineTab(show = false, animate = true)
                        }
                        browsePane.webView.canGoBack() -> {
                            navigateBackInBrowse()
                        }
                        else -> {
                            val now = System.currentTimeMillis()
                            if ((now - lastBackPressedAt) < 2000L) {
                                isEnabled = false
                                onBackPressedDispatcher.onBackPressed()
                            } else {
                                lastBackPressedAt = now
                                Toast.makeText(
                                    this@MainActivity,
                                    R.string.toast_press_back_again,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }
            },
        )
    }

    private fun setupFullscreenGestures() {
        fullscreenContainer.listener = object : FullscreenPlayerContainer.Listener {
            override fun onRequestVideoSnapshot(
                callback: (currentTime: Double, duration: Double, paused: Boolean, menuOpen: Boolean) -> Unit,
            ) {
                val webView = fullscreenPane?.webView ?: return
                webView.evaluateJavascript("window.__missGetVideoSnapshot && window.__missGetVideoSnapshot()") { raw ->
                    try {
                        val unwrapped = JSONTokener(raw ?: "null").nextValue() as? String ?: return@evaluateJavascript
                        val obj = org.json.JSONObject(unwrapped)
                        callback(
                            obj.optDouble("t", 0.0),
                            obj.optDouble("d", 0.0),
                            obj.optBoolean("p", false),
                            obj.optBoolean("m", false),
                        )
                    } catch (_: Exception) {
                    }
                }
            }

            override fun onSingleTap() {
                fullscreenPane?.webView?.evaluateJavascript(
                    "window.__missToggleControls && window.__missToggleControls()",
                    null,
                )
            }

            override fun onDoubleTap() {
                fullscreenPane?.webView?.evaluateJavascript(
                    "window.__missTogglePlayPause && window.__missTogglePlayPause()",
                    null,
                )
            }

            override fun onSeekCommit(targetSeconds: Double) {
                val safeTarget = targetSeconds.coerceAtLeast(0.0)
                fullscreenPane?.webView?.evaluateJavascript(
                    "window.__missSeekTo && window.__missSeekTo($safeTarget)",
                    null,
                )
            }

            override fun onSpeedBoostStart(rate: Float) {
                fullscreenPane?.webView?.evaluateJavascript(
                    "window.__missStartSpeedBoost && window.__missStartSpeedBoost($rate)",
                    null,
                )
            }

            override fun onSpeedBoostEnd() {
                fullscreenPane?.webView?.evaluateJavascript(
                    "window.__missStopSpeedBoost && window.__missStopSpeedBoost()",
                    null,
                )
            }

            override fun onControlsTouched() {
                fullscreenPane?.webView?.evaluateJavascript(
                    "window.__missIsPlayerMenuOpen && window.__missIsPlayerMenuOpen()",
                ) { raw ->
                    fullscreenContainer.isPlayerMenuOpen = (raw == "true")
                }
            }
        }
    }

    private fun hideCustomView() {
        if (customView == null) return
        val activePane = fullscreenPane
        activePane?.webView?.evaluateJavascript(
            "window.__missPrepareExitFullscreen && window.__missPrepareExitFullscreen()",
            null,
        )
        fullscreenContainer.clearFullscreenVideoView()
        fullscreenContainer.isVisible = false
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        fullscreenPane = null
        mainContent.isVisible = true
        floatingDockBlur.isVisible = true
        browsePane.swipeRefresh.isEnabled = browsePane.webView.scrollY == 0
        minePane.swipeRefresh.isEnabled = minePane.webView.scrollY == 0
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        exitFullscreen()

        // Ensure returning to small-screen never unexpectedly pauses an actively playing video
        activePane?.webView?.let { wv ->
            val resumeJs = "window.__missResumeAfterExitFullscreen && window.__missResumeAfterExitFullscreen()"
            mainHandler.postDelayed({ wv.evaluateJavascript(resumeJs, null) }, 100L)
            mainHandler.postDelayed({ wv.evaluateJavascript(resumeJs, null) }, 280L)
            mainHandler.postDelayed({ wv.evaluateJavascript(resumeJs, null) }, 560L)
        }
    }

    private fun isInternalHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase()
        val allowed = (minePrefsState.availableSources + minePrefsState.activeSourceHost).distinct()
        return allowed.any { target -> (h == target) || h.endsWith(".$target") }
    }

    private fun isChallengeHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase()
        return (h == "challenges.cloudflare.com") || h.endsWith(".challenges.cloudflare.com")
    }

    private fun isChallengeUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase()
        return lower.contains("__cf_chl") ||
            lower.contains("/cdn-cgi/challenge") ||
            lower.contains("challenges.cloudflare.com")
    }

    private fun isBlockedHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase()
        return !isInternalHost(h) && !isChallengeHost(h) && BLOCKED_HOST_KEYWORDS.any { h.contains(it) }
    }

    private fun isBlockedUrl(uri: Uri): Boolean {
        if (!minePrefsState.adBlockEnabled) return false
        val host = uri.host
        if (isChallengeHost(host)) return false
        if (isBlockedHost(host)) return true
        val full = uri.toString().lowercase()
        return !isInternalHost(host) && BLOCKED_URL_KEYWORDS.any { full.contains(it) }
    }

    private fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0)),
        )
    }

    private fun injectAdBlocker(webView: WebView) {
        val internalHostsJson = JSONArray(
            (minePrefsState.availableSources + minePrefsState.activeSourceHost).distinct(),
        ).toString()
        val js = """
            (function() {
              try {
                const __internalHosts = $internalHostsJson;
                function isChallengePage() {
                  try {
                    const host = (window.location.hostname || '').toLowerCase();
                    if (host.includes('cloudflare') || host.includes('challenges.')) return true;
                    if (document.querySelector('#challenge-running, #challenge-stage, #challenge-form, .cf-turnstile, iframe[src*="challenges.cloudflare.com"], script[src*="/cdn-cgi/challenge-platform"]')) return true;
                    const title = (document.title || '').toLowerCase();
                    if (/just a moment|attention required|请稍候|安全检查/.test(title)) return true;
                    const bodyText = (document.body && document.body.innerText ? document.body.innerText : '').toLowerCase();
                    if (bodyText.includes('performance and security by cloudflare') || bodyText.includes('verify you are human')) return true;
                    return false;
                  } catch (e) { return false; }
                }

                if (isChallengePage()) return;

                window.open = function() { return null; };

                const styleId = '__miss_adblock_style__';
                if (!document.getElementById(styleId) && document.documentElement) {
                  const style = document.createElement('style');
                  style.id = styleId;
                  style.textContent = `
                    iframe[src*="doubleclick"], iframe[src*="exoclick"],
                    iframe[src*="tsyndicate"], iframe[src*="magsrv"], iframe[src*="myavlive"],
                    iframe[src*="medialhot"],
                    .adsbyexoclick, [class*="exoclick"], [id*="exoclick"],
                    a[href*="myavlive"], a[href*="trackwilltrk"], a[href*="tsyndicate"], a[href*="magsrv"],
                    a[href*="greentrafsa"], a[href*="smartpop"], a[href*="stripcash"],
                    img[src*="doppiocdn"],
                    div[class*="bottomRight--"], div[class*="slideAnimation--"],
                    div.fixed.bottom-2.right-2, div.fixed.right-2.bottom-2,
                    header:has(img[src*="/img/flags/"]),
                    nav:has(img[src*="/img/flags/"]),
                    div:has(> a > img[src*="/img/flags/"]),
                    div:has(> [x-show="showDropdown === 'mobile'"]),
                    footer,
                    [role="contentinfo"],
                    #html-ads {
                      display: none !important; visibility: hidden !important;
                    }
                    main {
                      padding-top: 4px !important;
                      margin-top: 0 !important;
                      min-height: 0 !important;
                    }
                    body, html {
                      min-height: 0 !important;
                    }
                    body {
                      padding-bottom: 56px !important;
                    }
                  `;
                  document.documentElement.appendChild(style);
                }

                function hideTopSiteHeader() {
                  try {
                    const trigger = document.querySelector(
                      'a[alt="搜寻"], img[src*="/img/flags/"], [x-show="showDropdown === \'mobile\'"]'
                    );
                    if (!trigger) return;
                    let bar = trigger.closest('header') || trigger.closest('nav');
                    if (!bar) {
                      let cur = trigger.parentElement;
                      while (cur && cur !== document.body && cur !== document.documentElement) {
                        const cls = typeof cur.className === 'string' ? cur.className : '';
                        const hasSiteLink = Array.from(cur.querySelectorAll('a[href]')).some(a => {
                          const href = (a.getAttribute('href') || '').toLowerCase();
                          return href === '/' || href.startsWith('/cn') || __internalHosts.some(ih => href.includes(ih));
                        });
                        if (cls.includes('justify-between') && hasSiteLink) {
                          const parent = cur.parentElement;
                          bar = (parent && parent !== document.body && parent.offsetHeight > 0 && parent.offsetHeight < 180)
                            ? parent
                            : cur;
                          break;
                        }
                        cur = cur.parentElement;
                      }
                    }
                    if (bar && bar !== document.body && !bar.querySelector('video, main') && bar.offsetHeight < 220) {
                      bar.style.setProperty('display', 'none', 'important');
                    }
                  } catch (e) {}
                }

                function hideCategoryHeroHeading() {
                  try {
                    const isVideoPlayerPage = !!document.querySelector('.plyr, .video-js, [data-plyr], #player') ||
                      Array.from(document.querySelectorAll('video')).some(v => {
                        const id = (v.id || '').toLowerCase();
                        return !id.startsWith('preview') && (v.offsetWidth || 0) >= window.innerWidth * 0.6;
                      });
                    const rawPath = (window.location.pathname || '').replace(/\/+$/, '');
                    const isHomePage = rawPath === '' || /^(\/dm\d+)?\/(cn|ja|en|ko|ms|th|de|fr|vi|id|fil|pt)?$/i.test(rawPath);

                    const topWrappers = Array.from(document.querySelectorAll('body > div, main, section, [class*="pt-"], [class*="mt-"], [class*="py-"], [class*="my-"], [class*="h-14"], [class*="h-16"]'));
                    for (const el of topWrappers) {
                      const r = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                      const docTop = r ? (r.top + window.scrollY) : 9999;
                      if (!r || docTop > 220) continue;
                      const txt = (el.innerText || '').trim();
                      if (!txt && !el.querySelector('img, input, video, svg, iframe, button') && r.height >= 16 && r.height <= 280) {
                        el.style.setProperty('display', 'none', 'important');
                        continue;
                      }
                      const cs = window.getComputedStyle(el);
                      const pt = parseFloat(cs.paddingTop || '0') || 0;
                      const mt = parseFloat(cs.marginTop || '0') || 0;
                      const pb = parseFloat(cs.paddingBottom || '0') || 0;
                      if (pt >= 20) el.style.setProperty('padding-top', '4px', 'important');
                      if (mt >= 16) el.style.setProperty('margin-top', '0px', 'important');
                      if (pb >= 28 && r.height < 360) el.style.setProperty('padding-bottom', '6px', 'important');
                    }

                    if (isVideoPlayerPage || isHomePage) return;
                    const headings = Array.from(document.querySelectorAll('h1, .text-center > h2, .text-center > div, .text-center > p'));
                    for (const h of headings) {
                      if (h.querySelector('input, form, select, button, img, video')) continue;
                      const text = (h.textContent || '').trim();
                      if (!text || text.length > 48 || /搜寻任何|搜尋任何|Search any/i.test(text)) continue;
                      const cs = window.getComputedStyle(h);
                      const fontSize = parseFloat(cs.fontSize || '0') || 0;
                      if ((h.tagName === 'DIV' || h.tagName === 'P') && fontSize < 18) continue;
                      const rect = h.getBoundingClientRect ? h.getBoundingClientRect() : null;
                      const docTop = rect ? (rect.top + window.scrollY) : 9999;
                      if (!rect || docTop > 480 || rect.height <= 0) continue;
                      h.style.setProperty('display', 'none', 'important');

                      let p = h.parentElement;
                      for (let i = 0; i < 5 && p && p !== document.body && p !== document.documentElement; i++) {
                        if (!p.querySelector('input, form, select, button, a, img, video, table') && (p.innerText || '').trim() === '') {
                          p.style.setProperty('display', 'none', 'important');
                        } else {
                          const pcs = window.getComputedStyle(p);
                          if ((parseFloat(pcs.paddingTop || '0') || 0) > 8) p.style.setProperty('padding-top', '4px', 'important');
                          if ((parseFloat(pcs.paddingBottom || '0') || 0) > 10) p.style.setProperty('padding-bottom', '4px', 'important');
                          if ((parseFloat(pcs.marginTop || '0') || 0) > 8) p.style.setProperty('margin-top', '0px', 'important');
                          if ((parseFloat(pcs.marginBottom || '0') || 0) > 10) p.style.setProperty('margin-bottom', '4px', 'important');
                          if ((parseFloat(pcs.minHeight || '0') || 0) > 40 && !p.querySelector('video, img')) {
                            p.style.setProperty('min-height', '0px', 'important');
                          }
                        }
                        p = p.parentElement;
                      }
                    }
                  } catch (e) {}
                }

                function isInternalUrl(url) {
                  try {
                    if (!url || url.startsWith('/') || url.startsWith('#') || url.startsWith('javascript:') || url.startsWith('about:')) return true;
                    const u = new URL(url, window.location.href);
                    const h = (u.hostname || '').toLowerCase();
                    const curHost = (window.location.hostname || '').toLowerCase();
                    if (curHost && (h === curHost || h.endsWith('.' + curHost))) return true;
                    return __internalHosts.some(ih => h === ih || h.endsWith('.' + ih));
                  } catch (e) { return true; }
                }

                function hasExternalAdTarget(el) {
                  try {
                    const anchors = el.tagName === 'A' ? [el] : Array.from(el.querySelectorAll('a[href]'));
                    if (anchors.some(a => !isInternalUrl(a.getAttribute('href')))) return true;
                    const iframes = el.tagName === 'IFRAME' ? [el] : Array.from(el.querySelectorAll('iframe[src]'));
                    if (iframes.some(f => !isInternalUrl(f.getAttribute('src')))) return true;
                    return false;
                  } catch (e) { return false; }
                }

                function looksLikeAuth(el) {
                  try {
                    if (!el) return false;
                    if (el.querySelector('input[type="password"], input[type="email"], form[action*="login"], form[action*="signin"]')) return true;
                    const t = ((el.innerText || '') + ' ' + (el.id || '') + ' ' + (el.className || '')).toLowerCase();
                    return /login|sign in|sign up|register|账号|登陆|登录|注册|验证码|password|email/.test(t);
                  } catch (e) { return false; }
                }

                function hideUselessFooter() {
                  try {
                    document.querySelectorAll('footer, [role="contentinfo"]').forEach(el => {
                      el.style.setProperty('display', 'none', 'important');
                    });
                    const markers = Array.from(document.querySelectorAll('a, p, span, div')).filter(el => {
                      if (el.children.length > 3) return false;
                      const t = (el.textContent || '').trim();
                      return /^(ThePornDude|JerkDolls|Supjav|123Av|Njav|广告查询|官方 AV 电报群|使用条款|地址发布|春药商城|无广告免费漫画|黄果AI短剧|AI豆包)$/i.test(t) ||
                        /亚洲最好玩的成人黄游|亚洲最火爆综合娱乐城/.test(t) ||
                        /^©\s*202\d/.test(t);
                    });
                    for (const m of markers) {
                      let box = m.closest('footer');
                      if (!box) {
                        let cur = m.parentElement;
                        while (cur && cur !== document.body && cur !== document.documentElement) {
                          if (cur.querySelector('main, video, input[type="search"], input[type="password"]')) break;
                          const txt = cur.innerText || '';
                          if ((txt.includes('ThePornDude') || txt.includes('广告查询') || txt.includes('春药商城') || txt.includes('无广告免费漫画') || txt.includes('© 202')) && cur.offsetHeight < 1400 && !txt.includes('发行日期')) {
                            box = cur;
                          }
                          cur = cur.parentElement;
                        }
                      }
                      if (box && box !== document.body && !box.querySelector('main, video')) {
                        box.style.setProperty('display', 'none', 'important');
                      } else if (m.tagName === 'A') {
                        m.style.setProperty('display', 'none', 'important');
                      }
                    }

                    // Hide Heroicons arrow-up-circle & any standalone back-to-top icon buttons
                    const svgs = Array.from(document.querySelectorAll('svg'));
                    for (const svg of svgs) {
                      if (svg.closest('nav, header, form, [role="dialog"], .plyr, .video-js, [data-plyr], #player')) continue;
                      const sr = svg.getBoundingClientRect ? svg.getBoundingClientRect() : null;
                      if (!sr || sr.width < 16 || sr.width > 96 || sr.height < 16 || sr.height > 96) continue;
                      const paths = Array.from(svg.querySelectorAll('path')).map(p => p.getAttribute('d') || '').join(' ');
                      const isHeroArrowUpCircle =
                        (paths.includes('11.25') && paths.includes('21 12')) ||
                        (paths.includes('11l3-3') && paths.includes('9 9 0 11')) ||
                        (paths.includes('15 11.25') && paths.includes('9 9 0'));
                      const host = svg.closest('a, button') || svg.parentElement || svg;
                      const visibleText = (host.innerText || '').trim();
                      const attrs = (
                        Array.from(host.attributes || []).map(a => a.name + '=' + a.value).join(' ') + ' ' +
                        Array.from(svg.attributes || []).map(a => a.name + '=' + a.value).join(' ')
                      ).toLowerCase();
                      const centered = Math.abs((sr.left + sr.width / 2) - window.innerWidth / 2) < 90;
                      const isScrollTop = /scrollto|scrolltop|back.?to.?top|回到顶部|返回顶部|top:\s*0|href=#/.test(attrs);
                      if (isHeroArrowUpCircle || (visibleText.length === 0 && (centered || isScrollTop))) {
                        const target = (host.offsetWidth > 0 && host.offsetWidth <= 120 && visibleText.length === 0) ? host : svg;
                        target.style.setProperty('display', 'none', 'important');
                        let p = target.parentElement;
                        for (let i = 0; i < 4 && p && p !== document.body && p !== document.documentElement; i++) {
                          if (!p.querySelector('img, video, input, form, a[href]:not([href="#"])') && (p.innerText || '').trim() === '') {
                            p.style.setProperty('display', 'none', 'important');
                            p = p.parentElement;
                          } else {
                            break;
                          }
                        }
                      }
                    }

                    // Collapse oversized empty bottom spacers / min-h-screen containers
                    const spacerCandidates = Array.from(document.querySelectorAll('body > div, main, section, div[class*="min-h-"], div[class*="pb-"], div[class*="mb-"], div[class*="py-"]'));
                    for (const el of spacerCandidates) {
                      if (el.closest('[role="dialog"], .plyr, .video-js')) continue;
                      const cs = window.getComputedStyle(el);
                      if (cs.minHeight && parseFloat(cs.minHeight) >= window.innerHeight * 0.6) {
                        el.style.setProperty('min-height', '0px', 'important');
                      }
                      const r = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                      if (r && r.height >= 28 && !el.querySelector('img, video, input, form, button, a, svg, table') && (el.innerText || '').trim() === '') {
                        el.style.setProperty('display', 'none', 'important');
                        continue;
                      }
                      if (r && r.bottom >= document.documentElement.scrollHeight - 260) {
                        const pb = parseFloat(cs.paddingBottom || '0') || 0;
                        const mb = parseFloat(cs.marginBottom || '0') || 0;
                        if (pb > 24) el.style.setProperty('padding-bottom', '12px', 'important');
                        if (mb > 24) el.style.setProperty('margin-bottom', '8px', 'important');
                      }
                    }
                  } catch (e) {}
                }

                function renameAccountModuleHeader() {
                  try {
                    const path = (window.location.pathname || '').toLowerCase();
                    let moduleTitle = '';
                    if (path.includes('/saved/actresses')) moduleTitle = '女优收藏';
                    else if (path.includes('/saved')) moduleTitle = '影片收藏';
                    else if (path.includes('/history')) moduleTitle = '观看历史';
                    else if (path.includes('/playlists')) moduleTitle = '播放列表';
                    else if (path.includes('/vip')) moduleTitle = '升级 VIP';
                    if (!moduleTitle) return;

                    const candidates = Array.from(document.querySelectorAll('button, a, span, div, h1, h2'));
                    for (const el of candidates) {
                      if (el.closest('[role="dialog"]')) continue;
                      if (el.offsetHeight <= 0) continue;
                      const compact = (el.textContent || '').trim().replace(/\s+/g, '');
                      if (!/^(我的帐户|我的账户|我的帳戶|myaccount)$/i.test(compact)) continue;
                      const r = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                      const docTop = r ? (r.top + window.scrollY) : 9999;
                      if (!r || docTop > 280 || r.height <= 0) continue;

                      const walker = document.createTreeWalker(el, NodeFilter.SHOW_TEXT);
                      let node;
                      let replaced = false;
                      while ((node = walker.nextNode())) {
                        if (/(我的帐户|我的账户|我的帳戶|my\s*account)/i.test(node.nodeValue || '')) {
                          node.nodeValue = moduleTitle;
                          replaced = true;
                        }
                      }
                      if (!replaced && el.children.length === 0) {
                        el.textContent = moduleTitle;
                      }
                      const btn = el.closest('button, a') || el;
                      btn.querySelectorAll('svg').forEach(svg => {
                        svg.style.setProperty('display', 'none', 'important');
                      });
                      btn.style.setProperty('pointer-events', 'none', 'important');
                    }
                  } catch (e) {}
                }

                window.__missDedupeEnabled = ${minePrefsState.dedupeVideosEnabled};

                function extractVideoCardKey(card) {
                  try {
                    const links = Array.from(card.querySelectorAll('a[href]'));
                    for (const a of links) {
                      const href = a.getAttribute('href') || '';
                      if (!href || href.startsWith('#') || href.startsWith('javascript:')) continue;
                      let path = '';
                      try {
                        path = new URL(href, window.location.href).pathname.toLowerCase();
                      } catch (e) { continue; }
                      path = path
                        .replace(/^\/dm\d+(?=\/|$)/, '')
                        .replace(/^\/(cn|ja|en|ko|ms|th|de|fr|vi|id|fil|pt)(?=\/|$)/, '')
                        .replace(/^\/+|\/+$/g, '');
                      if (!path || path.includes('/')) continue;
                      if (/^(new|release|today-hot|weekly-hot|monthly-hot|chinese-subtitle|uncensored-leak|actresses|genres|makers|saved|history|playlists|vip|siro|luxu|gana|maan|scute|ara|fc2|heyzo|tokyohot|1pondo|caribbeancom|caribbeancompr|10musume|pacopacomama|gachinco|xxxav|marriedslash|naughty4610|naughty0930|madou|twav|furuke|klive|clive|search|login|register)$/.test(path)) {
                        continue;
                      }
                      const suffixRe = /-(uncensored-leak|chinese-subtitle|english-subtitle|uncensored|leak|subtitle|sub|4k|fhd|hd|vr|mosaic-removed)+$/g;
                      const base = path.replace(suffixRe, '').replace(suffixRe, '');
                      if (/^(fc2-ppv-\d+|[a-z0-9]{2,12}[-_]\d{2,7}|\d{6}[-_]\d{2,4})/.test(base)) {
                        return { base, slug: path };
                      }
                    }
                    return null;
                  } catch (e) { return null; }
                }

                function scoreVideoCard(card, slug) {
                  let score = 1;
                  const text = (card.innerText || card.textContent || '').toLowerCase();
                  const hasLeak = slug.includes('uncensored-leak') || slug.includes('uncensored') || text.includes('无码') || text.includes('無碼');
                  const hasCn = slug.includes('chinese-subtitle') || text.includes('中文字幕') || text.includes('中字');
                  if (hasLeak && hasCn) score = 4;
                  else if (hasLeak) score = 3;
                  else if (hasCn) score = 2;
                  return score;
                }

                function deduplicateVideoCards() {
                  try {
                    const enabled = window.__missDedupeEnabled !== false;
                    if (!enabled) {
                      document.querySelectorAll('[data-miss-deduped="1"]').forEach(el => {
                        el.removeAttribute('data-miss-deduped');
                        if (!el.hasAttribute('data-miss-filtered-out')) {
                          el.style.removeProperty('display');
                        }
                      });
                      return;
                    }
                    const grids = Array.from(document.querySelectorAll('.grid, [class*="grid-cols"]'));
                    for (const grid of grids) {
                      if (grid.closest('header, nav, footer, [role="dialog"]')) continue;
                      const children = Array.from(grid.children);
                      if (children.length < 2) continue;

                      const bestByBase = new Map();
                      const entries = [];
                      for (const card of children) {
                        const info = extractVideoCardKey(card);
                        if (!info) continue;
                        const score = scoreVideoCard(card, info.slug);
                        entries.push({ card, base: info.base, score });
                        const prev = bestByBase.get(info.base);
                        if (!prev || score > prev.score) {
                          bestByBase.set(info.base, { card, score });
                        }
                      }
                      if (entries.length < 2) continue;

                      for (const entry of entries) {
                        const winner = bestByBase.get(entry.base);
                        if (winner && winner.card !== entry.card) {
                          entry.card.setAttribute('data-miss-deduped', '1');
                          entry.card.style.setProperty('display', 'none', 'important');
                        } else if (entry.card.getAttribute('data-miss-deduped') === '1') {
                          entry.card.removeAttribute('data-miss-deduped');
                          if (!entry.card.hasAttribute('data-miss-filtered-out')) {
                            entry.card.style.removeProperty('display');
                          }
                        }
                      }
                    }
                  } catch (e) {}
                }
                window.__missDedupeRun = deduplicateVideoCards;

                function clean() {
                  try {
                    if (isChallengePage()) return;
                    hideTopSiteHeader();
                    hideCategoryHeroHeading();
                    hideUselessFooter();
                    renameAccountModuleHeader();
                    deduplicateVideoCards();
                    if (!${minePrefsState.adBlockEnabled}) return;
                    const killSelectors = [
                      'iframe[src*="exoclick"]','iframe[src*="tsyndicate"]','iframe[src*="magsrv"]','iframe[src*="myavlive"]','iframe[src*="doubleclick"]','iframe[src*="medialhot"]',
                      'a[href*="myavlive"]','a[href*="trackwilltrk"]','a[href*="exoclick"]','a[href*="tsyndicate"]','a[href*="magsrv"]',
                      'a[href*="greentrafsa"]','a[href*="smartpop"]','a[href*="stripcash"]','img[src*="doppiocdn"]',
                      'script[src*="exoclick"]','script[src*="tsyndicate"]','script[src*="magsrv"]','script[src*="greentrafsa"]','script[src*="medialhot"]',
                      'div[class*="bottomRight--"]','div[class*="slideAnimation--"]'
                    ];
                    killSelectors.forEach(sel => document.querySelectorAll(sel).forEach(el => el.remove()));

                    const candidates = Array.from(document.querySelectorAll('div, a, section, aside, iframe'));
                    for (const el of candidates) {
                      if (looksLikeAuth(el)) continue;
                      const s = window.getComputedStyle(el);
                      if (!s || s.display === 'none') continue;
                      const pos = s.position;
                      if (pos !== 'fixed' && pos !== 'absolute' && pos !== 'sticky') continue;
                      const z = parseInt(s.zIndex || '0', 10) || 0;
                      const w = el.offsetWidth || 0;
                      const h = el.offsetHeight || 0;
                      const covers = w >= window.innerWidth * 0.45 && h >= window.innerHeight * 0.2;
                      const cls = typeof el.className === 'string' ? el.className : '';
                      const text = (el.id + ' ' + cls + ' ' + (el.getAttribute('href') || '') + ' ' + (el.getAttribute('src') || '')).toLowerCase();
                      const adHint = /(\bad\b|ads|advert|banner|sponsor|promo|popunder|smartpop|stripcash|bottomright--|slideanimation--|medialhot)/.test(text);
                      const hasForm = !!el.querySelector('input, form, textarea, button[type="submit"], input[type="password"], input[type="email"]');
                      const rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                      const nearBottom = rect && rect.bottom >= window.innerHeight - 60 && rect.height >= 45 && rect.height <= window.innerHeight * 0.45 && rect.width >= 80;
                      const hasMedia = el.tagName === 'IFRAME' || !!el.querySelector('img, iframe, video, canvas');
                      const externalTarget = hasExternalAdTarget(el);
                      if (hasForm) continue;
                      if (
                        (z >= 100 && covers && adHint) ||
                        (pos === 'fixed' && z >= 9999 && covers) ||
                        (pos === 'fixed' && nearBottom && (externalTarget || (hasMedia && z >= 10000) || adHint))
                      ) {
                        el.style.setProperty('display','none','important');
                        el.remove();
                      }
                    }
                  } catch (e) {}
                }

                window.__missAdblockClean = clean;
                let cleanTimer = null;
                function scheduleClean() {
                  if (cleanTimer) return;
                  cleanTimer = setTimeout(function() {
                    cleanTimer = null;
                    clean();
                  }, 180);
                }

                clean();
                setTimeout(clean, 800);
                setTimeout(clean, 2000);
                setTimeout(clean, 4000);
                setTimeout(clean, 7000);

                if (!window.__missAdblockInstalled) {
                  window.__missAdblockInstalled = true;
                  const obs = new MutationObserver(function(mutations) {
                    if (mutations.some(m => m.addedNodes && m.addedNodes.length > 0)) {
                      scheduleClean();
                    }
                  });
                  obs.observe(document.documentElement || document.body, { childList: true, subtree: true });
                }
              } catch (e) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun injectPlayerEnhancements(webView: WebView) {
        val js = """
            (function() {
              try {
                if (window.__missPlayerEnhancerInstalled) {
                  if (window.__missBindPlayers) window.__missBindPlayers();
                  return;
                }
                window.__missPlayerEnhancerInstalled = true;

                const styleId = '__miss_player_style__';
                if (!document.getElementById(styleId) && document.documentElement) {
                  const style = document.createElement('style');
                  style.id = styleId;
                  style.textContent = `
                    .plyr, .plyr__video-wrapper, .plyr video, .plyr__poster {
                      -webkit-user-select: none !important;
                      user-select: none !important;
                      -webkit-touch-callout: none !important;
                      touch-action: pan-y !important;
                    }
                    .plyr.__miss_controls_hidden .plyr__controls,
                    .plyr.__miss_controls_hidden .plyr__control--overlaid {
                      opacity: 0 !important;
                      pointer-events: none !important;
                      visibility: hidden !important;
                      transform: translateY(100%) !important;
                      transition: opacity 0.2s ease, transform 0.2s ease, visibility 0.2s ease !important;
                    }
                    .plyr.__miss_controls_shown .plyr__controls {
                      opacity: 1 !important;
                      pointer-events: auto !important;
                      visibility: visible !important;
                      transform: none !important;
                      transition: opacity 0.18s ease, transform 0.18s ease !important;
                    }
                    .__miss_hud_seek {
                      position: absolute;
                      left: 50%;
                      top: 50%;
                      transform: translate(-50%, -50%);
                      z-index: 60;
                      pointer-events: none;
                      background: rgba(16, 16, 20, 0.72);
                      border: 1px solid rgba(255, 255, 255, 0.14);
                      border-radius: 12px;
                      padding: 10px 16px;
                      display: flex;
                      flex-direction: column;
                      align-items: center;
                      opacity: 0;
                      transition: opacity 0.16s ease;
                    }
                    .__miss_hud_seek.show { opacity: 1; }
                    .__miss_hud_time {
                      font-size: 15px;
                      font-weight: 700;
                      color: #ffffff;
                      font-variant-numeric: tabular-nums;
                      letter-spacing: 0.2px;
                      white-space: nowrap;
                    }
                    .__miss_hud_time span {
                      font-size: 12.5px;
                      font-weight: 500;
                      color: rgba(255, 255, 255, 0.56);
                    }
                    .__miss_hud_bar {
                      width: 118px;
                      height: 3px;
                      border-radius: 2px;
                      background: rgba(255, 255, 255, 0.24);
                      margin-top: 8px;
                      overflow: hidden;
                    }
                    .__miss_hud_bar_fill {
                      height: 100%;
                      width: 0%;
                      border-radius: 2px;
                      background: rgba(255, 255, 255, 0.92);
                    }
                    .__miss_hud_speed {
                      position: absolute;
                      left: 50%;
                      top: 12px;
                      transform: translateX(-50%);
                      z-index: 60;
                      pointer-events: none;
                      background: rgba(16, 16, 20, 0.68);
                      border: 1px solid rgba(255, 255, 255, 0.13);
                      border-radius: 999px;
                      padding: 5px 12px;
                      display: flex;
                      align-items: center;
                      gap: 5px;
                      font-size: 12px;
                      font-weight: 600;
                      color: rgba(255, 255, 255, 0.94);
                      white-space: nowrap;
                      opacity: 0;
                      transition: opacity 0.15s ease;
                    }
                    .__miss_hud_speed.show { opacity: 1; }
                    .__miss_hud_chevrons {
                      display: inline-flex;
                      align-items: center;
                      width: 20px;
                      height: 11px;
                    }
                    .__miss_hud_chevrons path {
                      fill: none;
                      stroke: #ffffff;
                      stroke-width: 1.9;
                      stroke-linecap: round;
                      stroke-linejoin: round;
                      animation: __missChevronWave 0.9s linear infinite;
                    }
                    .__miss_hud_chevrons path:nth-child(2) { animation-delay: 0.18s; }
                    .__miss_hud_chevrons path:nth-child(3) { animation-delay: 0.36s; }
                    @keyframes __missChevronWave {
                      0%, 100% { opacity: 0.24; }
                      45% { opacity: 0.95; }
                    }
                  `;
                  document.documentElement.appendChild(style);
                }

                window.__missIntentionalPause = false;
                window.__missLastPlayingAt = 0;
                window.__missShouldResumeAfterExit = false;

                function isFullscreenNow() {
                  return !!(document.fullscreenElement || document.webkitFullscreenElement);
                }

                function findActiveVideo() {
                  const fsEl = document.fullscreenElement || document.webkitFullscreenElement;
                  if (fsEl) {
                    if (fsEl.tagName === 'VIDEO') return fsEl;
                    const fsVideo = fsEl.querySelector('video');
                    if (fsVideo) return fsVideo;
                  }
                  const preferred = document.querySelector('.plyr video, .video-js video, [data-plyr] video, #player video');
                  if (preferred) return preferred;
                  const videos = Array.from(document.querySelectorAll('video')).filter(v => {
                    const id = (v.id || '').toLowerCase();
                    return !id.startsWith('preview');
                  });
                  if (videos.length === 0) return null;
                  videos.sort((a, b) => ((b.offsetWidth || 0) * (b.offsetHeight || 0)) - ((a.offsetWidth || 0) * (a.offsetHeight || 0)));
                  return videos[0];
                }

                function findPlayerRoot(video) {
                  if (!video) return null;
                  return video.closest('.plyr') || video.closest('.video-js') || video.closest('[data-plyr]') || video.parentElement;
                }

                function isPlayerMenuOpen() {
                  const menus = Array.from(document.querySelectorAll('.plyr__menu__container'));
                  return menus.some(m => {
                    if (m.hidden || m.getAttribute('hidden') !== null) return false;
                    const s = window.getComputedStyle(m);
                    return s && s.display !== 'none' && s.visibility !== 'hidden' && parseFloat(s.opacity || '1') > 0.1 && m.offsetHeight > 0;
                  });
                }

                function isControlsVisible(root) {
                  if (!root) return false;
                  if (root.classList.contains('__miss_controls_hidden')) return false;
                  if (root.classList.contains('__miss_controls_shown')) return true;
                  const ctrl = root.querySelector('.plyr__controls');
                  if (!ctrl) return false;
                  const s = window.getComputedStyle(ctrl);
                  return !root.classList.contains('plyr--hide-controls') &&
                    s.visibility !== 'hidden' &&
                    s.display !== 'none' &&
                    parseFloat(s.opacity || '0') > 0.2;
                }

                function cancelAutoHide(root) {
                  if (root && root.__missHideTimer) {
                    clearTimeout(root.__missHideTimer);
                    root.__missHideTimer = null;
                  }
                }

                function scheduleAutoHide(root, video, delayMs) {
                  if (!root) return;
                  cancelAutoHide(root);
                  root.__missHideTimer = setTimeout(function() {
                    root.__missHideTimer = null;
                    const v = video || findActiveVideo();
                    if (!v || v.paused || isPlayerMenuOpen()) return;
                    setControlsVisible(root, false, v);
                  }, delayMs || 3500);
                }

                function setControlsVisible(root, visible, video) {
                  if (!root) return;
                  const v = video || findActiveVideo();
                  if (visible) {
                    root.classList.remove('__miss_controls_hidden', 'plyr--hide-controls');
                    root.classList.add('__miss_controls_shown');
                    if (v && !v.paused) {
                      scheduleAutoHide(root, v, 3500);
                    } else {
                      cancelAutoHide(root);
                    }
                  } else {
                    cancelAutoHide(root);
                    root.classList.remove('__miss_controls_shown');
                    root.classList.add('__miss_controls_hidden', 'plyr--hide-controls');
                    try {
                      if (document.activeElement && root.contains(document.activeElement) && document.activeElement.blur) {
                        document.activeElement.blur();
                      }
                    } catch (e) {}
                  }
                }

                function resumeVideoGently(video) {
                  if (!video || !video.paused || video.ended) return;
                  if (window.__missIntentionalPause) return;
                  try {
                    const p = video.play();
                    if (p && typeof p.catch === 'function') p.catch(function() {});
                  } catch (e) {}
                }

                function formatSec(sec) {
                  const total = Math.max(0, Math.round(sec || 0));
                  const h = Math.floor(total / 3600);
                  const m = Math.floor((total % 3600) / 60);
                  const s = total % 60;
                  const pad = n => (n < 10 ? '0' + n : '' + n);
                  return h > 0 ? (h + ':' + pad(m) + ':' + pad(s)) : (pad(m) + ':' + pad(s));
                }

                function ensureSmallScreenHud(plyr) {
                  if (plyr.__missHud) return plyr.__missHud;
                  const seekEl = document.createElement('div');
                  seekEl.className = '__miss_hud_seek';
                  const timeEl = document.createElement('div');
                  timeEl.className = '__miss_hud_time';
                  const barEl = document.createElement('div');
                  barEl.className = '__miss_hud_bar';
                  const fillEl = document.createElement('div');
                  fillEl.className = '__miss_hud_bar_fill';
                  barEl.appendChild(fillEl);
                  seekEl.appendChild(timeEl);
                  seekEl.appendChild(barEl);

                  const speedEl = document.createElement('div');
                  speedEl.className = '__miss_hud_speed';
                  speedEl.innerHTML =
                    '<svg class="__miss_hud_chevrons" viewBox="0 0 24 14">' +
                    '<path d="M3 3l4 4-4 4"/>' +
                    '<path d="M10 3l4 4-4 4"/>' +
                    '<path d="M17 3l4 4-4 4"/>' +
                    '</svg><span>2.0× 倍速播放中</span>';

                  plyr.appendChild(seekEl);
                  plyr.appendChild(speedEl);

                  let seekHideTimer = null;
                  const hud = {
                    showSeek(target, dur) {
                      if (seekHideTimer) { clearTimeout(seekHideTimer); seekHideTimer = null; }
                      if (dur > 0) {
                        timeEl.innerHTML = formatSec(target) + '<span> / ' + formatSec(dur) + '</span>';
                        const pct = Math.max(0, Math.min(100, (target / dur) * 100));
                        fillEl.style.width = pct.toFixed(2) + '%';
                        barEl.style.display = 'block';
                      } else {
                        timeEl.textContent = formatSec(target);
                        barEl.style.display = 'none';
                      }
                      seekEl.classList.add('show');
                    },
                    hideSeek(delayMs) {
                      if (seekHideTimer) clearTimeout(seekHideTimer);
                      seekHideTimer = setTimeout(function() {
                        seekHideTimer = null;
                        seekEl.classList.remove('show');
                      }, delayMs || 0);
                    },
                    showSpeed(show) {
                      if (show) speedEl.classList.add('show');
                      else speedEl.classList.remove('show');
                    }
                  };
                  plyr.__missHud = hud;
                  return hud;
                }

                function bindPlayer(plyr) {
                  if (!plyr || plyr.__missEnhanced) return;
                  plyr.__missEnhanced = true;

                  // Prevent long-press browser context menu on player surface
                  plyr.addEventListener('contextmenu', function(e) {
                    if (e.target && e.target.closest('.plyr__controls, .plyr__menu__container')) return;
                    e.preventDefault();
                  }, true);

                  // Block Plyr dblclick -> fullscreen exit/enter in all modes
                  plyr.addEventListener('dblclick', function(e) {
                    if (e.target && e.target.closest('.plyr__controls, .plyr__menu__container')) return;
                    e.preventDefault();
                    e.stopImmediatePropagation();
                  }, true);

                  // Track intentional pause/play clicks inside native Plyr control bar & keep auto-hide alive
                  plyr.addEventListener('touchstart', function(e) {
                    if (e.target && e.target.closest('.plyr__controls, .plyr__menu__container')) {
                      const v = plyr.querySelector('video') || findActiveVideo();
                      if (v && !v.paused) scheduleAutoHide(plyr, v, 3800);
                    }
                  }, { passive: true, capture: true });

                  plyr.addEventListener('click', function(e) {
                    const target = e.target;
                    const video = plyr.querySelector('video') || findActiveVideo();
                    if (target && target.closest('.plyr__controls, .plyr__menu__container')) {
                      const playBtn = target.closest('[data-plyr="play"]');
                      if (playBtn && video) {
                        window.__missIntentionalPause = !video.paused;
                      }
                      if (video && !video.paused) {
                        scheduleAutoHide(plyr, video, 3800);
                      }
                      return;
                    }
                    // Allow initial big play button before playback has started
                    if (target && target.closest('.plyr__control--overlaid') && video && video.paused && video.currentTime < 0.25 && !video.__missHasStarted) {
                      window.__missIntentionalPause = false;
                      return;
                    }
                    // Intercept video-surface clicks so Plyr doesn't fight our tap-to-toggle or lock :hover
                    if (!isFullscreenNow()) {
                      e.preventDefault();
                      e.stopImmediatePropagation();
                    }
                  }, true);

                  // Small-screen unified gestures:
                  // - Horizontal swipe: fast Bilibili-style scrub seek + time/bar HUD
                  // - Long-press (320ms): 2.0x speed fast-forward + animated chevrons pill
                  // - Double-tap: play/pause + clean state pill
                  // - Single-tap: toggle controls on/off
                  let touchStartX = 0;
                  let touchStartY = 0;
                  let touchMoved = false;
                  let touchOnSurface = false;
                  let verticalScrolling = false;
                  let horizontalSeeking = false;
                  let longPressBoosting = false;
                  let startVideoTime = 0;
                  let startVideoDur = 0;
                  let targetSeekSec = 0;
                  let lastTapAt = 0;
                  let singleTapTimer = null;
                  let longPressTimer = null;

                  function clearLongPress() {
                    if (longPressTimer) {
                      clearTimeout(longPressTimer);
                      longPressTimer = null;
                    }
                  }

                  plyr.addEventListener('touchstart', function(e) {
                    clearLongPress();
                    if (isFullscreenNow() || !e.touches || e.touches.length !== 1) {
                      touchOnSurface = false;
                      return;
                    }
                    const target = e.target;
                    if (!target || target.closest('.plyr__controls, .plyr__menu__container, a, input, select')) {
                      touchOnSurface = false;
                      return;
                    }
                    const video = plyr.querySelector('video') || findActiveVideo();
                    if (target.closest('.plyr__control--overlaid') && video && video.paused && video.currentTime < 0.25 && !video.__missHasStarted) {
                      touchOnSurface = false;
                      return;
                    }
                    touchOnSurface = true;
                    touchMoved = false;
                    verticalScrolling = false;
                    horizontalSeeking = false;
                    longPressBoosting = false;
                    touchStartX = e.touches[0].clientX;
                    touchStartY = e.touches[0].clientY;
                    startVideoTime = video && isFinite(video.currentTime) ? video.currentTime : 0;
                    startVideoDur = video && isFinite(video.duration) ? video.duration : 0;
                    targetSeekSec = startVideoTime;

                    longPressTimer = setTimeout(function() {
                      longPressTimer = null;
                      if (!touchOnSurface || touchMoved || verticalScrolling || horizontalSeeking || isFullscreenNow()) return;
                      longPressBoosting = true;
                      if (singleTapTimer) { clearTimeout(singleTapTimer); singleTapTimer = null; }
                      window.__missStartSpeedBoost(2.0);
                      ensureSmallScreenHud(plyr).showSpeed(true);
                    }, 320);
                  }, { passive: true, capture: true });

                  plyr.addEventListener('touchmove', function(e) {
                    if (!touchOnSurface || !e.touches || e.touches.length !== 1 || isFullscreenNow()) return;
                    if (longPressBoosting) {
                      if (e.cancelable) e.preventDefault();
                      return;
                    }
                    if (verticalScrolling) return;

                    const dx = e.touches[0].clientX - touchStartX;
                    const dy = e.touches[0].clientY - touchStartY;
                    const absX = Math.abs(dx);
                    const absY = Math.abs(dy);

                    if (!horizontalSeeking) {
                      if (absX > 7 || absY > 7) {
                        touchMoved = true;
                        clearLongPress();
                      }
                      // Forgiving horizontal lock so natural thumb arc on small portrait player triggers immediately
                      if (absX >= 8 && absX >= absY * 0.85) {
                        horizontalSeeking = true;
                      } else if (absY >= 14 && absY > absX * 1.35) {
                        verticalScrolling = true;
                        return;
                      }
                    }

                    if (horizontalSeeking) {
                      if (e.cancelable) e.preventDefault();
                      const width = Math.max(1, plyr.offsetWidth || window.innerWidth || 360);
                      const dur = startVideoDur;
                      let span = 240;
                      if (dur > 0 && dur <= 300) span = Math.max(45, dur * 0.65);
                      else if (dur > 300 && dur <= 1800) span = Math.max(180, Math.min(480, dur * 0.35));
                      else if (dur > 1800) span = Math.max(360, Math.min(780, dur * 0.13));
                      const delta = (dx / width) * span;
                      targetSeekSec = dur > 0
                        ? Math.max(0, Math.min(dur, startVideoTime + delta))
                        : Math.max(0, startVideoTime + delta);
                      ensureSmallScreenHud(plyr).showSeek(targetSeekSec, dur);
                    }
                  }, { passive: false, capture: true });

                  function finishSmallTouch(commit) {
                    clearLongPress();
                    if (!touchOnSurface) return;
                    touchOnSurface = false;

                    if (longPressBoosting) {
                      longPressBoosting = false;
                      window.__missStopSpeedBoost();
                      ensureSmallScreenHud(plyr).showSpeed(false);
                      return;
                    }

                    if (horizontalSeeking) {
                      horizontalSeeking = false;
                      const hud = ensureSmallScreenHud(plyr);
                      if (commit) {
                        window.__missSeekTo(targetSeekSec);
                        hud.hideSeek(360);
                      } else {
                        hud.hideSeek(0);
                      }
                      return;
                    }

                    if (!commit || touchMoved || verticalScrolling || isFullscreenNow()) return;

                    const now = Date.now();
                    if (singleTapTimer && (now - lastTapAt) < 250) {
                      clearTimeout(singleTapTimer);
                      singleTapTimer = null;
                      lastTapAt = 0;
                      window.__missTogglePlayPause();
                      return;
                    }
                    lastTapAt = now;
                    singleTapTimer = setTimeout(function() {
                      singleTapTimer = null;
                      const video = plyr.querySelector('video') || findActiveVideo();
                      const currentlyVisible = isControlsVisible(plyr);
                      setControlsVisible(plyr, !currentlyVisible, video);
                    }, 230);
                  }

                  plyr.addEventListener('touchend', function() { finishSmallTouch(true); }, { passive: true, capture: true });
                  plyr.addEventListener('touchcancel', function() { finishSmallTouch(false); }, { passive: true, capture: true });
                }

                function bindVideo(video) {
                  if (!video || video.__missVideoBound) return;
                  video.__missVideoBound = true;
                  video.addEventListener('dblclick', function(e) {
                    e.preventDefault();
                    e.stopImmediatePropagation();
                  }, true);
                  video.addEventListener('playing', function() {
                    video.__missHasStarted = true;
                    window.__missIntentionalPause = false;
                    window.__missLastPlayingAt = Date.now();
                    const root = findPlayerRoot(video);
                    if (root && root.classList.contains('plyr') && isControlsVisible(root)) {
                      scheduleAutoHide(root, video, 3200);
                    }
                  });
                  video.addEventListener('timeupdate', function() {
                    if (!video.paused && !video.ended) {
                      video.__missHasStarted = true;
                      window.__missLastPlayingAt = Date.now();
                    }
                  });
                }

                function bindAllPlayers() {
                  document.querySelectorAll('.plyr').forEach(bindPlayer);
                  document.querySelectorAll('video').forEach(function(v) {
                    const id = (v.id || '').toLowerCase();
                    if (!id.startsWith('preview')) bindVideo(v);
                  });
                }
                window.__missBindPlayers = bindAllPlayers;

                function handleFullscreenChange() {
                  const video = findActiveVideo();
                  const root = findPlayerRoot(video);
                  if (!isFullscreenNow()) {
                    if (video && video.__missSpeedBoostActive) {
                      window.__missStopSpeedBoost();
                    }
                    const shouldResume = window.__missShouldResumeAfterExit ||
                      (!window.__missIntentionalPause && (Date.now() - (window.__missLastPlayingAt || 0) < 4000));
                    if (shouldResume && video) {
                      resumeVideoGently(video);
                      setTimeout(function() { resumeVideoGently(video); }, 110);
                      setTimeout(function() { resumeVideoGently(video); }, 280);
                      setTimeout(function() { resumeVideoGently(video); }, 550);
                    }
                  } else if (root && root.classList.contains('plyr') && video && !video.paused) {
                    scheduleAutoHide(root, video, 3000);
                  }
                }
                document.addEventListener('fullscreenchange', handleFullscreenChange, true);
                document.addEventListener('webkitfullscreenchange', handleFullscreenChange, true);

                window.__missGetVideoSnapshot = function() {
                  const video = findActiveVideo();
                  const cur = video && isFinite(video.currentTime) ? video.currentTime : 0;
                  const dur = video && isFinite(video.duration) ? video.duration : 0;
                  const paused = video ? !!video.paused : true;
                  return JSON.stringify({ t: cur, d: dur, p: paused, m: isPlayerMenuOpen() });
                };

                window.__missIsPlayerMenuOpen = function() {
                  return isPlayerMenuOpen();
                };

                window.__missToggleControls = function() {
                  const video = findActiveVideo();
                  const root = findPlayerRoot(video);
                  if (!root || !root.classList.contains('plyr')) return false;
                  const next = !isControlsVisible(root);
                  setControlsVisible(root, next, video);
                  return next;
                };

                window.__missTogglePlayPause = function() {
                  const video = findActiveVideo();
                  if (!video) return 'none';
                  const root = findPlayerRoot(video);
                  if (video.paused || video.ended) {
                    window.__missIntentionalPause = false;
                    window.__missLastPlayingAt = Date.now();
                    try {
                      const p = video.play();
                      if (p && typeof p.catch === 'function') p.catch(function() {});
                    } catch (e) {}
                    if (root && root.classList.contains('plyr') && isControlsVisible(root)) {
                      scheduleAutoHide(root, video, 1800);
                    }
                    return 'playing';
                  } else {
                    window.__missIntentionalPause = true;
                    video.pause();
                    // Show Plyr's native pause/play overlay icon & control bar cleanly
                    if (root && root.classList.contains('plyr')) {
                      setControlsVisible(root, true, video);
                    }
                    return 'paused';
                  }
                };

                window.__missSeekTo = function(sec) {
                  const video = findActiveVideo();
                  if (!video || !isFinite(sec)) return;
                  const dur = isFinite(video.duration) && video.duration > 0 ? video.duration : sec;
                  video.currentTime = Math.max(0, Math.min(dur, sec));
                };

                window.__missStartSpeedBoost = function(rate) {
                  const video = findActiveVideo();
                  if (!video) return;
                  if (!video.__missSpeedBoostActive) {
                    video.__missPrevRate = video.playbackRate || 1.0;
                    video.__missWasPausedBeforeBoost = !!video.paused;
                    video.__missSpeedBoostActive = true;
                  }
                  video.playbackRate = rate || 2.0;
                  if (video.paused) {
                    try {
                      const p = video.play();
                      if (p && typeof p.catch === 'function') p.catch(function() {});
                    } catch (e) {}
                  }
                };

                window.__missStopSpeedBoost = function() {
                  const video = findActiveVideo();
                  if (!video || !video.__missSpeedBoostActive) return;
                  video.__missSpeedBoostActive = false;
                  video.playbackRate = video.__missPrevRate || 1.0;
                  if (video.__missWasPausedBeforeBoost) {
                    video.pause();
                  }
                };

                window.__missPrepareExitFullscreen = function() {
                  const video = findActiveVideo();
                  if (video && video.__missSpeedBoostActive) {
                    window.__missStopSpeedBoost();
                  }
                  window.__missShouldResumeAfterExit = !!(
                    video && !video.paused && !video.ended && !window.__missIntentionalPause
                  );
                  if (window.__missShouldResumeAfterExit) {
                    window.__missLastPlayingAt = Date.now();
                  }
                };

                window.__missResumeAfterExitFullscreen = function() {
                  const video = findActiveVideo();
                  if (!video) return;
                  const shouldResume = window.__missShouldResumeAfterExit ||
                    (!window.__missIntentionalPause && (Date.now() - (window.__missLastPlayingAt || 0) < 4000));
                  if (shouldResume) {
                    resumeVideoGently(video);
                    if (!video.paused) {
                      window.__missShouldResumeAfterExit = false;
                    }
                  }
                };

                bindAllPlayers();
                setTimeout(bindAllPlayers, 800);
                setTimeout(bindAllPlayers, 2200);
                const obs = new MutationObserver(function(mutations) {
                  if (mutations.some(m => m.addedNodes && m.addedNodes.length > 0)) {
                    bindAllPlayers();
                  }
                });
                obs.observe(document.documentElement || document.body, { childList: true, subtree: true });
              } catch (e) {}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun openExternal(uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(intent)
            true
        } catch (_: Exception) {
            Toast.makeText(this, "无法打开链接", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun handleDownload(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
    ) {
        try {
            val request = DownloadManager.Request(url.toUri()).apply {
                setMimeType(mimeType)
                addRequestHeader("User-Agent", userAgent)
                val cookies = CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookies)
                }
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                setTitle(fileName)
                setDescription("正在下载文件")
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(this, "开始下载…", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            } catch (_: Exception) {
                Toast.makeText(this, "下载失败：${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun enterFullscreen() {
        val controller = WindowInsetsControllerCompat(window, fullscreenContainer)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun exitFullscreen() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        if (isMineTabActive && mineDetailContainer.isVisible) {
            minePane.webView.onResume()
        } else if (!isMineTabActive) {
            browsePane.webView.onResume()
        }
        browsePane.webView.resumeTimers()
    }

    override fun onPause() {
        browsePane.webView.onPause()
        minePane.webView.onPause()
        browsePane.webView.pauseTimers()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        browsePane.webView.saveState(outState)
    }

    override fun onDestroy() {
        stopLoginCompletionWatcher()
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        hideCustomView()
        CookieManager.getInstance().flush()
        destroyWebView(browsePane.webView)
        destroyWebView(minePane.webView)
        super.onDestroy()
    }

    private fun destroyWebView(webView: WebView) {
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.apply {
            stopLoading()
            webChromeClient = null
            destroy()
        }
    }
}
