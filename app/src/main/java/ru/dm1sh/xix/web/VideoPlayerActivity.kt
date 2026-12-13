package ru.dm1sh.xix.web

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.RequiresApi
import androidx.core.view.updatePadding
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import ru.dm1sh.xix.base.BaseActivity
import ru.dm1sh.xix.databinding.ActivityVideoPlayerBinding
import ru.dm1sh.xix.lg.L
import ru.dm1sh.xix.uikit.extensions.doOnApplyWindowInsets
import ru.dm1sh.xix.uikit.extensions.hide
import ru.dm1sh.xix.utils.BrowsingUtils

/**
 * plays vk's embedded player pretending to be a desktop browser
 */
class VideoPlayerActivity : BaseActivity() {

    private val binding by lazy { ActivityVideoPlayerBinding.inflate(layoutInflater) }
    private val playerUrl by lazy { intent?.getStringExtra(ARG_URL) }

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
        binding.ivBrowser.setOnClickListener {
            BrowsingUtils.openUrl(this, VideoPlayer.getPageUrl(playerUrl ?: return@setOnClickListener))
        }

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
        if (fullscreenView != null) {
            hideFullscreen()
        } else {
            super.onBackPressed()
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
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
            pretendToBeDesktop(webView)
        } catch (e: Exception) {
            L.def().throwable(e)
        }
    }

    /**
     * vk's player does not work in mobile browsers when it is opened by the link from api.
     * it detects them by user agent client hints or by user agent string
     */
    private fun pretendToBeDesktop(webView: WebView) {
        val settings = webView.settings
        settings.userAgentString = VideoPlayer.getDesktopUserAgent(settings.userAgentString)
        when {
            WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA) -> {
                val metadata = WebSettingsCompat.getUserAgentMetadata(settings)
                WebSettingsCompat.setUserAgentMetadata(settings, UserAgentMetadata.Builder(metadata)
                        .setMobile(false)
                        .setPlatform(PLATFORM)
                        .setModel("")
                        .build())
            }
            WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT) -> {
                WebViewCompat.addDocumentStartJavaScript(webView, HIDE_CLIENT_HINTS_SCRIPT, setOf("*"))
            }
        }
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
                // redirects of the player stay here, the links user clicks on do not
                VideoPlayer.isVkPlayer(url) -> false
                VideoPlayer.isVkUrl(url) && !request.hasGesture() -> false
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

        override fun onPageFinished(view: WebView, url: String) {
            binding.progressBar.hide()
        }
    }

    private inner class PlayerChromeClient : WebChromeClient() {

        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            showFullscreen(view, callback)
        }

        override fun onHideCustomView() {
            hideFullscreen()
        }
    }

    companion object {

        private const val ARG_URL = "url"

        private const val PLATFORM = "Linux"

        private const val HIDE_CLIENT_HINTS_SCRIPT = "try{Object.defineProperty(Navigator.prototype," +
                "'userAgentData',{get:function(){return undefined}})}catch(e){}"

        private const val FULLSCREEN_FLAGS = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

        fun launch(context: Context, playerUrl: String) {
            val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(ARG_URL, playerUrl)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        }
    }
}
