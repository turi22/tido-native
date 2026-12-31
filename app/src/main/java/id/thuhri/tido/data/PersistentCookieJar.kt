package id.thuhri.tido.data

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject

class PersistentCookieJar(context: Context) : CookieJar {
    private val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val lock = Any()
    private val store = LinkedHashMap<String, StoredEntry>()

    private data class StoredEntry(val originUrl: String, val rawCookie: String, val cookie: Cookie)

    init {
        loadFromPrefs()
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val origin = url.newBuilder().encodedPath("/").query(null).fragment(null).build().toString()
        val now = System.currentTimeMillis()
        synchronized(lock) {
            var changed = false
            for (c in cookies) {
                val key = "${c.domain}|${c.path}|${c.name}"
                if (c.expiresAt <= now) {
                    if (store.remove(key) != null) changed = true
                } else {
                    store[key] = StoredEntry(origin, c.toString(), c)
                    changed = true
                }
            }
            if (changed) persistLocked()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val out = ArrayList<Cookie>(store.size)
            val iter = store.entries.iterator()
            var removed = false
            while (iter.hasNext()) {
                val entry = iter.next().value
                if (entry.cookie.expiresAt <= now) {
                    iter.remove()
                    removed = true
                } else if (entry.cookie.matches(url)) {
                    out.add(entry.cookie)
                }
            }
            if (removed) persistLocked()
            return out
        }
    }

    fun cookieHeaderFor(url: HttpUrl): String {
        val cookies = loadForRequest(url)
        return cookies.joinToString("; ") { "${it.name}=${it.value}" }
    }

    fun hasAnyCookieFor(host: String): Boolean {
        val url = "https://$host/".toHttpUrlOrNull() ?: return false
        return loadForRequest(url).isNotEmpty()
    }

    fun clearAll() {
        synchronized(lock) {
            store.clear()
            prefs.edit().remove(KEY_COOKIES).apply()
        }
    }

    private fun loadFromPrefs() {
        val raw = prefs.getString(KEY_COOKIES, null) ?: return
        val now = System.currentTimeMillis()
        synchronized(lock) {
            runCatching {
                val root = JSONObject(raw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val origin = obj.optString("o", "")
                    val cStr = obj.optString("c", "")
                    val baseUrl = origin.toHttpUrlOrNull() ?: continue
                    val cookie = Cookie.parse(baseUrl, cStr) ?: continue
                    if (cookie.expiresAt > now) {
                        store[key] = StoredEntry(origin, cStr, cookie)
                    }
                }
            }
        }
    }

    private fun persistLocked() {
        val root = JSONObject()
        for ((k, v) in store) {
            root.put(k, JSONObject().put("o", v.originUrl).put("c", v.rawCookie))
        }
        prefs.edit().putString(KEY_COOKIES, root.toString()).apply()
    }

    companion object {
        private const val PREF_NAME = "tido_native_cookies"
        private const val KEY_COOKIES = "cookies_json"
    }
}
