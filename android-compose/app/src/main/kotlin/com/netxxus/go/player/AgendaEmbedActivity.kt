package com.netxxus.go.player

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

class AgendaEmbedActivity : ComponentActivity() {
    private var webView: WebView? = null
    private var rootContainer: FrameLayout? = null
    private var topBar: LinearLayout? = null
    private var progressBar: ProgressBar? = null
    private var errorPanel: LinearLayout? = null
    private var retryButton: Button? = null
    private var customViewContainer: FrameLayout? = null
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var hasMainFrameError = false
    private var currentUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val url = intent.getStringExtra(EXTRA_URL).orEmpty().trim()
        val title = intent.getStringExtra(Intent.EXTRA_TITLE).orEmpty().ifBlank { "Reproductor" }
        val uri = runCatching { Uri.parse(url) }.getOrNull()
        if (uri == null || uri.scheme !in setOf("https", "http") || uri.host.isNullOrBlank()) {
            finish()
            return
        }
        currentUrl = url

        val view = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.userAgentString = WebSettings.getDefaultUserAgent(this@AgendaEmbedActivity)
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            @Suppress("DEPRECATION")
            settings.allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            settings.allowUniversalAccessFromFileURLs = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                settings.safeBrowsingEnabled = true
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progressBar?.apply {
                        progress = newProgress
                        visibility = if (newProgress in 1..99 && !hasMainFrameError) View.VISIBLE else View.GONE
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
                    webView?.visibility = View.GONE
                    topBar?.visibility = View.GONE
                    customViewContainer?.apply {
                        removeAllViews()
                        addView(
                            view,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                        visibility = View.VISIBLE
                    }
                    hideSystemBars()
                }

                override fun onHideCustomView() {
                    exitCustomFullscreen()
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    return scheme != "https" && scheme != "http"
                }

                override fun onPageStarted(view: WebView, startedUrl: String, favicon: android.graphics.Bitmap?) {
                    super.onPageStarted(view, startedUrl, favicon)
                    if (startedUrl == currentUrl || hasMainFrameError) {
                        hasMainFrameError = false
                        errorPanel?.visibility = View.GONE
                        progressBar?.visibility = View.VISIBLE
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView,
                    request: WebResourceRequest,
                    errorResponse: WebResourceResponse,
                ) {
                    if (request.isForMainFrame && errorResponse.statusCode >= 400) {
                        showUnavailable()
                    }
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    if (request.isForMainFrame) {
                        showUnavailable()
                    }
                }

                override fun onPageFinished(view: WebView, finishedUrl: String) {
                    super.onPageFinished(view, finishedUrl)
                    progressBar?.visibility = View.GONE
                    if (!hasMainFrameError) {
                        view.evaluateJavascript(AUTOPLAY_JS, null)
                    }
                }
            }
        }
        webView = view

        val topOverlay = buildTopBar(title) { reloadCurrent() }
        topBar = topOverlay

        val loader = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressDrawable?.setTint(NETXXUS_EMERALD)
            visibility = View.VISIBLE
        }
        progressBar = loader

        val errorOverlay = buildErrorPanel(
            title = title,
            onRetry = { reloadCurrent() },
            onClose = { finish() },
        )
        errorPanel = errorOverlay

        val fullscreenLayer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }
        customViewContainer = fullscreenLayer

        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(view, matchParent())
            addView(
                topOverlay,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP,
                ),
            )
            addView(
                loader,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(3),
                    Gravity.TOP,
                ),
            )
            addView(errorOverlay, matchParent())
            addView(fullscreenLayer, matchParent())
        }
        rootContainer = container
        setContentView(container)

        container.setOnApplyWindowInsetsListener { _, insets ->
            val topInset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
                cutout.top
            } else 0
            val sideInset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
                maxOf(cutout.left, cutout.right)
            } else 0
            topOverlay.setPadding(dp(12) + sideInset, dp(10) + topInset, dp(12) + sideInset, dp(10))
            insets
        }

        hideSystemBars()
        view.loadUrl(currentUrl)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    customView != null -> exitCustomFullscreen()
                    view.canGoBack() -> view.goBack()
                    else -> finish()
                }
            }
        })
    }

    private fun buildTopBar(title: String, onReload: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.argb(180, 0, 0, 0), Color.TRANSPARENT),
            )

            addView(buildActionChip("←") { finish() }.apply {
                contentDescription = "Volver"
            })

            addView(TextView(context).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(10), 0, dp(10), 0)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            addView(buildActionChip("↻") { onReload() }.apply {
                contentDescription = "Recargar"
            })
        }

    private fun buildActionChip(label: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            isFocusable = true
            isClickable = true
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(110, 20, 28, 36))
                setStroke(dp(1), Color.argb(60, 255, 255, 255))
            }
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setOnFocusChangeListener { v, hasFocus ->
                (v.background as? GradientDrawable)?.setStroke(
                    if (hasFocus) dp(2) else dp(1),
                    if (hasFocus) NETXXUS_EMERALD else Color.argb(60, 255, 255, 255),
                )
            }
            setOnClickListener { onClick() }
        }

    private fun buildErrorPanel(
        title: String,
        onRetry: () -> Unit,
        onClose: () -> Unit,
    ): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(Color.rgb(10, 14, 18))
            visibility = View.GONE

            addView(TextView(context).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            })
            addView(TextView(context).apply {
                text = "No se pudo abrir este reproductor. El servidor puede estar temporalmente fuera de servicio."
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(Color.rgb(180, 192, 202))
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(22))
            })

            val actions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            val retry = Button(context).apply {
                text = "Reintentar"
                isAllCaps = false
                setTextColor(Color.rgb(6, 20, 15))
                setTypeface(typeface, Typeface.BOLD)
                background = GradientDrawable().apply {
                    cornerRadius = dp(24).toFloat()
                    setColor(NETXXUS_EMERALD)
                }
                setPadding(dp(24), dp(10), dp(24), dp(10))
                setOnClickListener { onRetry() }
            }
            retryButton = retry

            val close = Button(context).apply {
                text = "Volver"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = dp(24).toFloat()
                    setColor(Color.argb(40, 255, 255, 255))
                    setStroke(dp(1), Color.argb(80, 255, 255, 255))
                }
                setPadding(dp(22), dp(10), dp(22), dp(10))
                setOnClickListener { onClose() }
            }

            actions.addView(retry, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(12)
            })
            actions.addView(close)
            addView(actions)
        }

    private fun reloadCurrent() {
        hasMainFrameError = false
        errorPanel?.visibility = View.GONE
        progressBar?.visibility = View.VISIBLE
        webView?.apply {
            stopLoading()
            loadUrl(currentUrl)
        }
    }

    private fun showUnavailable() {
        hasMainFrameError = true
        progressBar?.visibility = View.GONE
        errorPanel?.visibility = View.VISIBLE
        retryButton?.requestFocus()
    }

    private fun exitCustomFullscreen() {
        customViewContainer?.apply {
            removeAllViews()
            visibility = View.GONE
        }
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        webView?.visibility = View.VISIBLE
        topBar?.visibility = View.VISIBLE
        hideSystemBars()
    }

    override fun onPause() {
        super.onPause()
        webView?.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onDestroy() {
        if (customView != null) {
            runCatching { customViewCallback?.onCustomViewHidden() }
        }
        customView = null
        customViewCallback = null
        webView?.apply {
            evaluateJavascript("if (window.__nxAutoplayTimer) { clearInterval(window.__nxAutoplayTimer); window.__nxAutoplayTimer = null; }", null)
            stopLoading()
            webChromeClient = null
            webViewClient = WebViewClient()
            destroy()
        }
        webView = null
        rootContainer = null
        super.onDestroy()
    }

    private fun hideSystemBars() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.hide(WindowInsets.Type.systemBars())
                window.insetsController?.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    )
            }
        }
    }

    private fun matchParent() = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics,
    ).toInt()

    companion object {
        private const val EXTRA_URL = "agenda_embed_url"
        private val NETXXUS_EMERALD = Color.rgb(23, 212, 150)

        private val AUTOPLAY_JS = """
(function () {
  function collectDocs(rootDoc, acc, depth) {
    if (!rootDoc || depth > 3) return;
    acc.push(rootDoc);
    try {
      var frames = rootDoc.querySelectorAll('iframe');
      for (var i = 0; i < frames.length; i++) {
        try { if (frames[i].contentDocument) collectDocs(frames[i].contentDocument, acc, depth + 1); } catch (e) {}
      }
    } catch (e) {}
  }
  function tryPlay() {
    var docs = [];
    collectDocs(document, docs, 0);
    for (var d = 0; d < docs.length; d++) {
      var doc = docs[d];
      try {
        var player = null;
        try { player = doc.defaultView && doc.defaultView.player; } catch (e) {}
        var vids = doc.querySelectorAll('video');
        var paused = false;
        for (var j = 0; j < vids.length; j++) { if (vids[j].paused && !vids[j].ended) paused = true; }
        if (paused && player && typeof player.play === 'function') {
          try { player.play(); } catch (e) {}
        }
        for (var k = 0; k < vids.length; k++) {
          var v = vids[k];
          if (v.paused && !v.ended && v.readyState >= 1) {
            try {
              var pr = v.play();
              if (pr && pr.catch) pr.catch(function (video) {
                return function () {
                  try { video.muted = true; video.play(); setTimeout(function () { video.muted = false; }, 600); } catch (e) {}
                };
              }(v));
            } catch (e) {}
          }
        }
        if (paused) {
          var big = doc.querySelectorAll('.media-control-big-play-button');
          for (var b = 0; b < big.length; b++) {
            if (big[b].offsetParent !== null) { try { big[b].click(); } catch (e) {} }
          }
        }
      } catch (e) {}
    }
  }
  if (window.__nxAutoplayTimer) clearInterval(window.__nxAutoplayTimer);
  window.__nxAutoplayTimer = setInterval(tryPlay, 700);
  setTimeout(function () {
    if (window.__nxAutoplayTimer) {
      clearInterval(window.__nxAutoplayTimer);
      window.__nxAutoplayTimer = null;
    }
  }, 25000);
  tryPlay();
})();
""".trimIndent()

        fun intent(context: Context, title: String, url: String): Intent =
            Intent(context, AgendaEmbedActivity::class.java)
                .putExtra(Intent.EXTRA_TITLE, title)
                .putExtra(EXTRA_URL, url)
    }
}
