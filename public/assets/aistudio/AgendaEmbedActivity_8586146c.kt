package com.netxxus.go.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.view.Gravity
import android.graphics.Color
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

class AgendaEmbedActivity : ComponentActivity() {
    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        val uri = Uri.parse(url)
        if (uri.scheme !in setOf("https", "http") || uri.host.isNullOrBlank()) {
            finish()
            return
        }

        val view = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.userAgentString = android.webkit.WebSettings.getDefaultUserAgent(this@AgendaEmbedActivity)
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val scheme = request.url.scheme
                    return scheme != "https" && scheme != "http"
                }

                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: android.webkit.WebResourceResponse) {
                    if (request.isForMainFrame && errorResponse.statusCode >= 400) showUnavailable()
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                    if (request.isForMainFrame) showUnavailable()
                }

                override fun onPageFinished(view: WebView, finishedUrl: String) {
                    super.onPageFinished(view, finishedUrl)
                    view.evaluateJavascript(AUTOPLAY_JS, null)
                }
            }
        }
        webView = view
        val errorPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(11, 18, 32))
            visibility = View.GONE
            addView(TextView(context).apply {
                text = intent.getStringExtra(Intent.EXTRA_TITLE).orEmpty()
                textSize = 22f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = "No se pudo abrir este reproductor. El servidor puede estar temporalmente fuera de servicio."
                textSize = 16f
                setTextColor(Color.LTGRAY)
                gravity = Gravity.CENTER
                setPadding(0, 16, 0, 16)
            })
            addView(Button(context).apply {
                text = "Reintentar"
                setOnClickListener {
                    (parent as? LinearLayout)?.visibility = View.GONE
                    view.loadUrl(url)
                }
            })
        }
        val container = FrameLayout(this).apply {
            addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(errorPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        setContentView(container)
        hideSystemBars()
        view.loadUrl(url)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (view.canGoBack()) view.goBack() else finish()
            }
        })
    }

    private fun showUnavailable() {
        (webView?.parent as? FrameLayout)?.getChildAt(1)?.visibility = View.VISIBLE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onDestroy() {
        webView?.apply {
            stopLoading()
            webChromeClient = null
            webViewClient = WebViewClient()
            destroy()
        }
        webView = null
        super.onDestroy()
    }

    private fun hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.hide(android.view.WindowInsets.Type.systemBars())
            window.insetsController?.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                    or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
        }
    }

    companion object {
        private const val EXTRA_URL = "agenda_embed_url"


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
  setTimeout(function () { clearInterval(window.__nxAutoplayTimer); }, 25000);
  tryPlay();
})();
""".trimIndent()

        fun intent(context: Context, title: String, url: String): Intent =
            Intent(context, AgendaEmbedActivity::class.java)
                .putExtra(Intent.EXTRA_TITLE, title)
                .putExtra(EXTRA_URL, url)
    }
}
