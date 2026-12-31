package id.thuhri.tido

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

class DiscordLoginActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_USER = "discord_user"
        private const val LOGIN_URL = "https://discord.com/login"

        private val HOOK_JS = """
            (function() {
              if (window.__tidoDrpcHooked) {
                if (typeof window.__tidoDrpcCheck === 'function') window.__tidoDrpcCheck();
                return;
              }
              window.__tidoDrpcHooked = true;

              function cleanTok(tok) {
                if (!tok || typeof tok !== 'string') return '';
                tok = tok.trim();
                if (tok.length >= 2 && tok.charAt(0) === '"' && tok.charAt(tok.length - 1) === '"') {
                  tok = tok.slice(1, -1).trim();
                }
                if (tok.length < 30 || /\s/.test(tok)) return '';
                if (/^(Bot|Bearer|Basic)\s/i.test(tok)) return '';
                if (tok.indexOf('mfa.') === 0 || tok.split('.').length === 3) return tok;
                return '';
              }

              function report(tok) {
                var clean = cleanTok(tok);
                if (!clean) return;
                try {
                  if (window.DiscordLoginBridge && typeof window.DiscordLoginBridge.onTokenFound === 'function') {
                    window.DiscordLoginBridge.onTokenFound(clean);
                  }
                } catch (e) {}
              }

              function isAuthUrl(u) {
                return typeof u === 'string' && /\/api\/v\d+\/(users\/@me|guilds|channels|affinities|relationships|settings|science)/i.test(u);
              }

              function tryFromStorage() {
                var p = String(location.pathname || '');
                if (p.indexOf('/channels') !== 0 && p.indexOf('/app') !== 0) return;
                try {
                  var direct = window.localStorage && window.localStorage.getItem('token');
                  if (direct) { report(direct); return; }
                } catch (e) {}
                try {
                  var f = document.createElement('iframe');
                  f.style.display = 'none';
                  document.documentElement.appendChild(f);
                  var tok = f.contentWindow && f.contentWindow.localStorage && f.contentWindow.localStorage.getItem('token');
                  f.remove();
                  if (tok) report(tok);
                } catch (e) {}
              }

              window.__tidoDrpcCheck = tryFromStorage;

              try {
                var origOpen = XMLHttpRequest.prototype.open;
                var origSet = XMLHttpRequest.prototype.setRequestHeader;
                var origSend = XMLHttpRequest.prototype.send;
                XMLHttpRequest.prototype.open = function(m, url) {
                  this.__tidoUrl = String(url || '');
                  this.__tidoAuth = '';
                  return origOpen.apply(this, arguments);
                };
                XMLHttpRequest.prototype.setRequestHeader = function(k, v) {
                  if (String(k || '').toLowerCase() === 'authorization') {
                    this.__tidoAuth = String(v || '');
                  }
                  return origSet.apply(this, arguments);
                };
                XMLHttpRequest.prototype.send = function() {
                  var self = this;
                  self.addEventListener('load', function() {
                    if (self.status >= 200 && self.status < 300 && isAuthUrl(self.__tidoUrl) && self.__tidoAuth) {
                      report(self.__tidoAuth);
                    }
                  });
                  return origSend.apply(this, arguments);
                };
              } catch (e) {}

              try {
                if (typeof window.fetch === 'function') {
                  var origFetch = window.fetch;
                  window.fetch = function(input, init) {
                    var url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
                    var auth = '';
                    try {
                      if (init && init.headers) {
                        if (typeof init.headers.get === 'function') {
                          auth = init.headers.get('authorization') || init.headers.get('Authorization') || '';
                        } else if (Array.isArray(init.headers)) {
                          for (var i = 0; i < init.headers.length; i++) {
                            if (String(init.headers[i][0]).toLowerCase() === 'authorization') {
                              auth = String(init.headers[i][1] || '');
                              break;
                            }
                          }
                        } else {
                          for (var key in init.headers) {
                            if (String(key).toLowerCase() === 'authorization') {
                              auth = String(init.headers[key] || '');
                              break;
                            }
                          }
                        }
                      }
                      if (!auth && input && input.headers && typeof input.headers.get === 'function') {
                        auth = input.headers.get('authorization') || input.headers.get('Authorization') || '';
                      }
                    } catch (e) {}
                    return origFetch.apply(this, arguments).then(function(res) {
                      if (res && res.ok && isAuthUrl(url) && auth) {
                        report(auth);
                      }
                      return res;
                    });
                  };
                }
              } catch (e) {}

              tryFromStorage();
              setInterval(tryFromStorage, 1500);
            })();
        """.trimIndent()
    }

    private lateinit var webView: WebView
    private lateinit var statusTv: TextView
    private val capturing = AtomicBoolean(false)
    private val finished = AtomicBoolean(false)
    @Volatile private var lastCheckedToken: String = ""

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DiscordRpcClient.init(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(Color.parseColor("#0F172A"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#111827"))
            setPadding(dp(14), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val titleTv = TextView(this).apply {
            text = "Login Discord"
            textSize = 15f
            setTextColor(Color.parseColor("#F8FAFC"))
        }
        statusTv = TextView(this).apply {
            text = "Login normal di bawah — token diambil otomatis"
            textSize = 11f
            setTextColor(Color.parseColor("#94A3B8"))
        }
        titleCol.addView(titleTv)
        titleCol.addView(statusTv)

        val closeBtn = Button(this).apply {
            text = "Tutup"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor("#F1F5F9"))
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { cancelAndFinish() }
        }

        header.addView(titleCol)
        header.addView(closeBtn)

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            setBackgroundColor(Color.parseColor("#1E1F22"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = false
            settings.userAgentString = settings.userAgentString.replace("; wv", "")
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.addJavascriptInterface(LoginBridge(), "DiscordLoginBridge")
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress >= 15 && view != null) injectHook(view)
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (view != null) injectHook(view)
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                if (view != null) injectHook(view)
            }
            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                if (view != null) injectHook(view)
            }
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }
        }

        root.addView(header)
        root.addView(webView)
        setContentView(root)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (::webView.isInitialized && webView.canGoBack()) {
                    webView.goBack()
                } else {
                    cancelAndFinish()
                }
            }
        })

        // Bersihkan storage lokal khusus origin discord.com saja (cookie tido tidak tersentuh)
        try { WebStorage.getInstance().deleteOrigin("https://discord.com") } catch (_: Exception) {}
        webView.loadUrl(LOGIN_URL)
    }

    private fun injectHook(view: WebView) {
        if (finished.get()) return
        try { view.evaluateJavascript(HOOK_JS, null) } catch (_: Exception) {}
    }

    private fun cancelAndFinish() {
        finished.set(true)
        setResult(Activity.RESULT_CANCELED)
        finish()
    }

    private inner class LoginBridge {
        @JavascriptInterface
        fun onTokenFound(rawToken: String) {
            handleCandidateToken(rawToken)
        }
    }

    private fun handleCandidateToken(rawToken: String) {
        val tok = rawToken.trim().removeSurrounding("\"").trim()
        if (tok.length < 30 || tok.any { it.isWhitespace() }) return
        if (tok.startsWith("Bot ", ignoreCase = true) ||
            tok.startsWith("Bearer ", ignoreCase = true) ||
            tok.startsWith("Basic ", ignoreCase = true)
        ) return
        if (!tok.startsWith("mfa.") && tok.count { it == '.' } != 2) return
        if (finished.get() || tok == lastCheckedToken) return
        if (!capturing.compareAndSet(false, true)) return

        lastCheckedToken = tok
        runOnUiThread { statusTv.text = "Memverifikasi token Discord..." }

        Thread({
            var conn: HttpURLConnection? = null
            try {
                conn = (URL("https://discord.com/api/v9/users/@me").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("Authorization", tok)
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val userObj = JSONObject(body)
                    val displayName = userObj.optString("global_name").orEmpty()
                        .ifBlank { userObj.optString("username").orEmpty() }
                        .ifBlank { "Discord" }

                    if (finished.compareAndSet(false, true)) {
                        val payload = JSONObject()
                            .put("token", tok)
                            .put("enabled", true)
                            .toString()
                        DiscordRpcClient.saveConfigJson(this@DiscordLoginActivity, payload)
                        runOnUiThread {
                            Toast.makeText(
                                this@DiscordLoginActivity,
                                "Login Discord berhasil: $displayName",
                                Toast.LENGTH_SHORT
                            ).show()
                            setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_USER, displayName))
                            finish()
                        }
                    }
                } else {
                    runOnUiThread {
                        if (!finished.get()) statusTv.text = "Token ditolak ($code), lanjutkan login..."
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (!finished.get()) statusTv.text = "Gagal verifikasi (${e.javaClass.simpleName}), mencoba ulang..."
                }
            } finally {
                try { conn?.disconnect() } catch (_: Exception) {}
                capturing.set(false)
            }
        }, "drpc-verify").start()
    }

    override fun onDestroy() {
        finished.set(true)
        try {
            if (::webView.isInitialized) {
                webView.stopLoading()
                (webView.parent as? ViewGroup)?.removeView(webView)
                webView.destroy()
            }
        } catch (_: Exception) {}
        super.onDestroy()
    }
}
