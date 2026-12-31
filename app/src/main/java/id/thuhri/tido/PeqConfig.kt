package id.thuhri.tido

import org.json.JSONArray
import org.json.JSONObject

data class PeqBand(
    val on: Boolean,
    val type: String,
    val freq: Double,
    val gain: Double,
    val q: Double
)

data class PeqConfig(
    val enabled: Boolean = false,
    val preampDb: Double = 0.0,
    val limiter: Boolean = true,
    val bitPerfectUsb: Boolean = false,
    val aaudioMmap: Boolean = false,
    val aaudioMode: Int = 0,
    val bands: List<PeqBand> = emptyList()
) {
    companion object {
        private val VALID_TYPES = setOf("PK", "LS", "HS", "HP", "LP")

        fun defaultConfig() = PeqConfig(
            enabled = false,
            preampDb = 0.0,
            limiter = true,
            bitPerfectUsb = false,
            aaudioMmap = false,
            aaudioMode = 0,
            bands = listOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
                .mapIndexed { i, f ->
                    val tp = if (i == 0) "LS" else if (i == 9) "HS" else "PK"
                    PeqBand(true, tp, f, 0.0, if (i == 0 || i == 9) 0.71 else 1.41)
                }
        )

        fun fromJson(raw: String?): PeqConfig {
            if (raw.isNullOrBlank()) return defaultConfig()
            return try {
                val o = JSONObject(raw)
                val arr = o.optJSONArray("bands") ?: JSONArray()
                val list = ArrayList<PeqBand>(arr.length())
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i) ?: continue
                    val tp = b.optString("type", "PK").uppercase().take(2)
                    list.add(
                        PeqBand(
                            on = b.optBoolean("on", true),
                            type = if (tp in VALID_TYPES) tp else "PK",
                            freq = b.optDouble("freq", 1000.0).coerceIn(10.0, 24000.0),
                            gain = b.optDouble("gain", 0.0).coerceIn(-24.0, 24.0),
                            q = b.optDouble("q", 1.0).coerceIn(0.1, 24.0)
                        )
                    )
                }
                val aaMode = if (o.has("aaudioMode")) {
                    o.optInt("aaudioMode", 0).coerceIn(0, 2)
                } else if (o.optBoolean("aaudioMmap", false)) {
                    2
                } else {
                    0
                }
                PeqConfig(
                    enabled = o.optBoolean("enabled", false),
                    preampDb = o.optDouble("preampDb", 0.0).coerceIn(-24.0, 12.0),
                    limiter = o.optBoolean("limiter", true),
                    bitPerfectUsb = o.optBoolean("bitPerfectUsb", false),
                    aaudioMmap = aaMode != 0,
                    aaudioMode = aaMode,
                    bands = if (list.isEmpty()) defaultConfig().bands else list
                )
            } catch (_: Exception) {
                defaultConfig()
            }
        }
    }

    fun toJson(): String {
        val arr = JSONArray()
        for (b in bands) {
            arr.put(
                JSONObject()
                    .put("on", b.on).put("type", b.type)
                    .put("freq", b.freq).put("gain", b.gain).put("q", b.q)
            )
        }
        return JSONObject()
            .put("enabled", enabled).put("preampDb", preampDb)
            .put("limiter", limiter).put("bitPerfectUsb", bitPerfectUsb).put("aaudioMmap", aaudioMode != 0).put("aaudioMode", aaudioMode)
            .put("bands", arr).toString()
    }
}
