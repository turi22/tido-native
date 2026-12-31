package id.thuhri.tido

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class YtImportActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var urlInput: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView

    private var importMode: String = "choose"
    private var scriptJs: String = ""
    private var targetOrigin: String = DEFAULT_ORIGIN
    private var targetOriginHost: String = ""
    @Volatile private var delivered: Boolean = false

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_SCRIPT_JS = "extra_script_js"
        const val EXTRA_START_URL = "extra_start_url"
        const val EXTRA_ORIGIN = "extra_origin"
        const val EXTRA_RESULT_URL = "extra_result_url"

        private const val DEFAULT_ORIGIN = "https://tidal.thuhri.my.id"
        private const val DEFAULT_YT_MUSIC_URL = "https://music.youtube.com/"
        private const val DEFAULT_YT_URL = "https://m.youtube.com/"

        private const val SCROLL_BOTTOM_JS = """
            (function(){
              var s = document.scrollingElement || document.documentElement || document.body;
              if (s) s.scrollTop = s.scrollHeight;
              window.scrollTo(0, s ? s.scrollHeight : 999999);
              document.querySelectorAll('ytmusic-section-list-renderer,ytmusic-browse-response').forEach(function(el){
                if (el.scrollHeight > el.clientHeight + 20) el.scrollTop = el.scrollHeight;
              });
              return document.querySelectorAll('ytmusic-responsive-list-item-renderer,ytd-playlist-video-renderer,ytm-playlist-video-renderer,ytm-playlist-panel-video-renderer,ytm-video-with-context-renderer,yt-lockup-view-model,lockup-view-model').length;
            })();
        """
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        importMode = if (intent.getStringExtra(EXTRA_MODE) == "like") "like" else "choose"
        scriptJs = intent.getStringExtra(EXTRA_SCRIPT_JS)?.removePrefix("javascript:")?.trim().orEmpty()
        targetOrigin = intent.getStringExtra(EXTRA_ORIGIN)?.trim().takeUnless { it.isNullOrEmpty() } ?: DEFAULT_ORIGIN
        targetOriginHost = try {
            Uri.parse(targetOrigin).host?.lowercase().orEmpty()
        } catch (_: Exception) {
            ""
        }

        val initialUrl = normalizeUrl(intent.getStringExtra(EXTRA_START_URL).orEmpty()) ?: DEFAULT_YT_MUSIC_URL
        buildLayout()
        configureWebView()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (::webView.isInitialized && webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        urlInput.setText(initialUrl)
        webView.loadUrl(initialUrl)
    }

    private fun dp(v: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            v.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun pillBg(colorHex: String, radiusDp: Int = 8, strokeHex: String? = null): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.parseColor(colorHex))
            if (strokeHex != null) {
                setStroke(dp(1), Color.parseColor(strokeHex))
            }
        }
    }

    private fun makeSmallButton(
        label: String,
        bgHex: String,
        textHex: String = "#E5E7EB",
        strokeHex: String? = "#374151",
        bold: Boolean = false,
        onClick: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setTextColor(Color.parseColor(textHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            background = pillBg(bgHex, 8, strokeHex)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { onClick() }
        }
    }

    private fun buildLayout() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(Color.parseColor("#0D0F14"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Baris 1: Tutup | Input URL | Reload | Impor
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(dp(8), dp(8), dp(8), dp(6))
        }

        val closeBtn = makeSmallButton("✕", "#1F2937", "#E5E7EB", "#374151") { finish() }
        topBar.addView(closeBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(6) })

        urlInput = EditText(this).apply {
            hint = "URL playlist YouTube..."
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setTextColor(Color.parseColor("#F3F4F6"))
            setHintTextColor(Color.parseColor("#6B7280"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            background = pillBg("#0B0F19", 8, "#334155")
            setPadding(dp(10), dp(7), dp(10), dp(7))
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO ||
                    actionId == EditorInfo.IME_ACTION_DONE ||
                    actionId == EditorInfo.IME_ACTION_SEARCH
                ) {
                    navigateFromInput()
                    true
                } else {
                    false
                }
            }
        }
        topBar.addView(urlInput, LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ).apply { marginEnd = dp(6) })

        val reloadBtn = makeSmallButton("↻", "#1F2937", "#E5E7EB", "#374151") {
            webView.reload()
        }
        topBar.addView(reloadBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(6) })

        val importBtn = makeSmallButton("Impor", "#2563EB", "#FFFFFF", "#2563EB", bold = true) {
            runImportScript()
        }
        topBar.addView(importBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        root.addView(topBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        // Baris 2: Back | YT Music | YouTube | Scroll | badge mode
        val chipBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(dp(8), dp(2), dp(8), dp(8))
        }

        val backBtn = makeSmallButton("←", "#1F2937", "#E5E7EB", "#374151") {
            if (webView.canGoBack()) webView.goBack()
        }
        chipBar.addView(backBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(6) })

        val ytmBtn = makeSmallButton("YT Music", "#1F2937", "#E5E7EB", "#374151") {
            loadPage(DEFAULT_YT_MUSIC_URL)
        }
        chipBar.addView(ytmBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(6) })

        val ytBtn = makeSmallButton("YouTube", "#1F2937", "#E5E7EB", "#374151") {
            loadPage(DEFAULT_YT_URL)
        }
        chipBar.addView(ytBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(6) })

        val scrollBtn = makeSmallButton("Scroll ↓", "#1F2937", "#93C5FD", "#334155") {
            webView.evaluateJavascript(SCROLL_BOTTOM_JS) { raw ->
                val count = raw?.trim()?.replace("\"", "")?.toIntOrNull()
                if (count != null) {
                    statusText.text = "$count item terdeteksi di halaman. Ketuk Impor jika sudah semua."
                }
            }
        }
        chipBar.addView(scrollBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        chipBar.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))

        val modeLabel = if (importMode == "like") "→ Disukai" else "→ Playlist"
        val modeBadge = TextView(this).apply {
            text = modeLabel
            setTextColor(Color.parseColor(if (importMode == "like") "#F9A8D4" else "#93C5FD"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, Typeface.BOLD)
            background = pillBg("#1E293B", 99, "#334155")
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        chipBar.addView(modeBadge, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        root.addView(chipBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            progressTintList = ColorStateList.valueOf(Color.parseColor("#3B82F6"))
            progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E293B"))
        }
        root.addView(progressBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(2)
        ))

        statusText = TextView(this).apply {
            text = "Buka playlist Public/Unlisted, scroll jika panjang, lalu ketuk Impor."
            setTextColor(Color.parseColor("#9CA3AF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(dp(10), dp(4), dp(10), dp(4))
            maxLines = 1
        }
        root.addView(statusText, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0D0F14"))
        }
        root.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress in 1..99) {
                    progressBar.visibility = View.VISIBLE
                    progressBar.progress = newProgress
                } else {
                    progressBar.visibility = View.GONE
                }
            }

            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                if (isFinishing || isDestroyed) {
                    result?.confirm()
                    return true
                }
                AlertDialog.Builder(this@YtImportActivity)
                    .setTitle("Impor Playlist")
                    .setMessage(message ?: "")
                    .setPositiveButton("OK") { _, _ -> result?.confirm() }
                    .setOnCancelListener { result?.confirm() }
                    .show()
                return true
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val urlStr = uri.toString()
                if (handlePotentialImportResult(urlStr)) return true

                val scheme = uri.scheme?.lowercase() ?: return true
                if (scheme == "http") {
                    val upgraded = urlStr.replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
                    view?.loadUrl(upgraded)
                    return true
                }
                // Cegah intent:// atau vnd.youtube:// melempar keluar ke aplikasi YouTube
                return scheme != "https"
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                if (handlePotentialImportResult(url)) return
                if (!url.isNullOrBlank()) {
                    if (!urlInput.isFocused) urlInput.setText(url)
                    if (url.contains("/api/web/yt_import_intake")) {
                        statusText.text = "Mengirim daftar lagu ke tido..."
                    }
                }
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                if (!url.isNullOrBlank() && !urlInput.isFocused) {
                    urlInput.setText(url)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar.visibility = View.GONE
                if (!url.isNullOrBlank() && !urlInput.isFocused) {
                    urlInput.setText(url)
                }
            }
        }
    }

    private fun normalizeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val extracted = Regex("""https?://\S+""").find(trimmed)?.value ?: trimmed
        val candidate = when {
            extracted.startsWith("http://", true) || extracted.startsWith("https://", true) ->
                extracted.replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
            extracted.contains(".") -> "https://$extracted"
            else -> return null
        }
        val uri = try {
            Uri.parse(candidate)
        } catch (_: Exception) {
            return null
        }
        return if (uri.scheme.equals("https", true) && !uri.host.isNullOrBlank()) uri.toString() else null
    }

    private fun navigateFromInput() {
        val target = normalizeUrl(urlInput.text?.toString().orEmpty())
        if (target == null) {
            Toast.makeText(this, "URL tidak valid.", Toast.LENGTH_SHORT).show()
            return
        }
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(urlInput.windowToken, 0)
        urlInput.clearFocus()
        loadPage(target)
    }

    private fun loadPage(url: String) {
        urlInput.setText(url)
        webView.loadUrl(url)
    }

    private fun runImportScript() {
        if (scriptJs.isBlank()) {
            Toast.makeText(this, "Script impor tidak tersedia.", Toast.LENGTH_SHORT).show()
            return
        }
        statusText.text = "Membaca lagu dari halaman..."
        webView.evaluateJavascript(scriptJs, null)
    }

    private fun handlePotentialImportResult(urlStr: String?): Boolean {
        if (delivered || urlStr.isNullOrBlank()) return false
        val uri = try {
            Uri.parse(urlStr)
        } catch (_: Exception) {
            return false
        }
        val host = uri.host?.lowercase().orEmpty()
        if (targetOriginHost.isEmpty() || host != targetOriginHost) return false

        val token = uri.getQueryParameter("yt_import")?.trim().orEmpty()
        if (token.isEmpty()) return false

        delivered = true
        val resultUrl = Uri.parse(targetOrigin).buildUpon()
            .path("/")
            .appendQueryParameter("yt_import", token)
            .build()
            .toString()
        setResult(RESULT_OK, Intent().putExtra(EXTRA_RESULT_URL, resultUrl))
        webView.stopLoading()
        finish()
        return true
    }

    override fun onPause() {
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
        super.onDestroy()
    }
}
