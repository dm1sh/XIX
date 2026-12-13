package ru.dm1sh.xix.web

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi
import androidx.appcompat.widget.TooltipCompat
import androidx.core.view.updatePadding
import ru.dm1sh.xix.R
import ru.dm1sh.xix.base.BaseActivity
import ru.dm1sh.xix.databinding.ActivityVideoPlayerBinding
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.uikit.extensions.doOnApplyWindowInsets
import ru.dm1sh.xix.uikit.extensions.hide
import ru.dm1sh.xix.uikit.extensions.show
import ru.dm1sh.xix.utils.BrowsingUtils

/**
 * plays vk's embedded player.
 * the page of the video can be opened right here too: vk shows some videos only to signed in users,
 * and the session of this web view is kept for the next videos
 */
class VideoPlayerActivity : BaseActivity() {

    private val binding by lazy { ActivityVideoPlayerBinding.inflate(layoutInflater) }
    private val playerUrl by lazy { intent?.getStringExtra(ARG_URL) }
    private val pageUrl by lazy { intent?.getStringExtra(ARG_PAGE_URL) ?: playerUrl }

    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var systemUiVisibility = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding.root.doOnApplyWindowInsets { view, insets, padding, _ ->
            view.updatePadding(
                    left = padding.left + insets.systemWindowInsetLeft,
                    top = padding.top + insets.systemWindowInsetTop,
                    right = padding.right + insets.systemWindowInsetRight,
                    bottom = padding.bottom + insets.systemWindowInsetBottom
            )
            insets
        }
        binding.ivBack.setOnClickListener { finish() }
        binding.ivPage.setOnClickListener { openPage() }
        binding.tvHint.setOnClickListener { openPage() }
        binding.ivBrowser.setOnClickListener {
            openOutside(pageUrl ?: return@setOnClickListener)
        }
        TooltipCompat.setTooltipText(binding.ivPage, getString(R.string.video_page))
        TooltipCompat.setTooltipText(binding.ivBrowser, getString(R.string.open_in_browser))

        initWebView(binding.webView)
        val url = playerUrl
        if (url == null) {
            finish()
        } else if (savedInstanceState == null || binding.webView.restoreState(savedInstanceState) == null) {
            binding.webView.loadUrl(url)
        }
    }

    override fun getStatusBarColor() = Color.BLACK
    override fun getNavigationBarColor() = Color.BLACK
    override fun shouldUpdateStatusBarTheme() = false
    override fun shouldUpdateNavBarTheme() = false

    override fun onResume() {
        super.onResume()
        binding.webView.onResume()
    }

    override fun onPause() {
        binding.webView.onPause()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.webView.saveState(outState)
    }

    override fun onBackPressed() {
        when {
            fullscreenView != null -> hideFullscreen()
            binding.webView.canGoBack() -> binding.webView.goBack()
            else -> super.onBackPressed()
        }
    }

    override fun onDestroy() {
        hideFullscreen()
        with(binding.webView) {
            stopLoading()
            (parent as? ViewGroup)?.removeView(this)
            destroy()
        }
        super.onDestroy()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initWebView(webView: WebView) {
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
        }
        webView.setBackgroundColor(Color.BLACK)
        webView.webViewClient = PlayerClient()
        webView.webChromeClient = PlayerChromeClient()
        try {
            // the player takes vk session from another vk domain
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        } catch (e: Exception) {
            L.tag(TAG).throwable(e).log("unable to accept cookies")
        }
    }

    /**
     * opens the page of the video instead of the player.
     * the page lets user sign in to vk
     */
    private fun openPage() {
        val url = pageUrl ?: return

        binding.tvHint.hide()
        binding.progressBar.show()
        binding.webView.loadUrl(url)
    }

    /**
     * the player shows nothing but "video unavailable" when vk does not let it play the video.
     * suggests to open the page then
     */
    private fun checkPlayerAvailable(delay: Long) {
        binding.webView.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed

            val webView = binding.webView
            if (!VideoPlayer.isVkPlayer(webView.url ?: "")) return@postDelayed

            webView.evaluateJavascript(PAGE_TEXT_SCRIPT) { text ->
                if (isFinishing || isDestroyed || !VideoPlayer.isVkPlayer(webView.url ?: "")) {
                    return@evaluateJavascript
                }
                if (UNAVAILABLE_MARKERS.any { text?.contains(it, ignoreCase = true) == true }) {
                    L.tag(TAG).log("player says video is unavailable")
                    binding.tvHint.show()
                }
            }
        }, delay)
    }

    private fun showFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (fullscreenView != null) {
            callback.onCustomViewHidden()
            return
        }
        fullscreenView = view
        fullscreenCallback = callback

        view.setBackgroundColor(Color.BLACK)
        (window.decorView as ViewGroup).addView(view, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        systemUiVisibility = window.decorView.systemUiVisibility
        window.decorView.systemUiVisibility = FULLSCREEN_FLAGS
        // let the video be rotated even if auto-rotate is off
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
    }

    private fun hideFullscreen() {
        val view = fullscreenView ?: return
        val callback = fullscreenCallback
        fullscreenView = null
        fullscreenCallback = null

        (window.decorView as ViewGroup).removeView(view)
        window.decorView.systemUiVisibility = systemUiVisibility
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        callback?.onCustomViewHidden()
    }

    private fun openOutside(url: String) {
        BrowsingUtils.openUrl(this, url)
    }

    private inner class PlayerClient : WebViewClient() {

        @RequiresApi(Build.VERSION_CODES.N)
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url.toString()
            return when {
                !request.isForMainFrame -> false
                // vk pages stay here to keep the session, other links do not
                VideoPlayer.isVkUrl(url) -> false
                else -> {
                    openOutside(url)
                    true
                }
            }
        }

        @Suppress("OverridingDeprecatedMember")
        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
            if (VideoPlayer.isVkUrl(url)) return false

            openOutside(url)
            return true
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            L.tag(TAG).log("loading ${VideoPlayer.describeUrl(url)}")
            binding.tvHint.hide()
        }

        override fun onPageFinished(view: WebView, url: String) {
            binding.progressBar.hide()
            if (VideoPlayer.isVkPlayer(url)) {
                CHECK_DELAYS.forEach { checkPlayerAvailable(it) }
            }
        }

        override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse
        ) {
            if (request.isForMainFrame) {
                L.tag(TAG).warn().log("http ${errorResponse.statusCode} for ${VideoPlayer.describeUrl(request.url.toString())}")
            }
        }
    }

    private inner class PlayerChromeClient : WebChromeClient() {

        override fun onConsoleMessage(message: ConsoleMessage): Boolean {
            if (message.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                // may contain ids and tokens
                val text = message.message()
                        .take(CONSOLE_MESSAGE_LENGTH)
                        .replace(longTokenRegex, "*")
                L.tag(TAG).warn().log("console: $text")
            }
            return true
        }

        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            showFullscreen(view, callback)
        }

        override fun onHideCustomView() {
            hideFullscreen()
        }
    }

    companion object {

        private const val TAG = "video"

        private const val ARG_URL = "url"
        private const val ARG_PAGE_URL = "pageUrl"

        private const val PAGE_TEXT_SCRIPT = "(function(){return document.body?document.body.innerText:''})()"

        /**
         * what vk writes instead of the video in russian and in other languages
         */
        private val UNAVAILABLE_MARKERS = listOf("недоступно", "unavailable")

        /**
         * the player needs some time to find out that the video is unavailable
         */
        private val CHECK_DELAYS = listOf(3000L, 8000L)

        private const val CONSOLE_MESSAGE_LENGTH = 300
        private val longTokenRegex = Regex("[\\w.%-]{24,}")

        private const val FULLSCREEN_FLAGS = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

        /**
         * @param pageUrl page of the video that is opened in browser
         */
        fun launch(context: Context, playerUrl: String, pageUrl: String) {
            val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(ARG_URL, playerUrl)
                putExtra(ARG_PAGE_URL, pageUrl)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        }
    }
}
