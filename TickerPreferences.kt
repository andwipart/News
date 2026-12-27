package com.example.ihsgnewsticker

import android.content.Context
import android.graphics.Color
import java.net.URI

enum class TickerPosition(val key: String) {
    TOP_CENTER("top_center"),
    BOTTOM("bottom"),
    EDGE_RIGHT("edge_right"),
    EDGE_LEFT("edge_left");

    companion object {
        fun fromKey(key: String?): TickerPosition =
            values().firstOrNull { it.key == key } ?: TOP_CENTER
    }
}

data class TickerConfig(
    val position: TickerPosition = TickerPosition.TOP_CENTER,
    val edgeOffsetDp: Int = 6,
    val includeIhsg: Boolean = true,
    val rssGoogleNews: Boolean = true,
    val rssCnbc: Boolean = true,
    val rssCnn: Boolean = true,
    val rssDetikNews: Boolean = true,
    val rssAntara: Boolean = false,
    val rssTempo: Boolean = false,
    val rssRepublika: Boolean = false,
    val newsPerSource: Int = 5,
    val customRssUrl: String = "",
    val bgColorHex: String = "#000000",
    val bgAlphaPercent: Int = 65,
    val textColorHex: String = "#FFFFFF",
    val fontSizeSp: Int = 13,
    val speedPxPerSec: Int = 90,
    val intervalMode: Boolean = false,
    val showDurationSec: Int = 30,
    val hideIntervalMin: Int = 5,
    val refreshIntervalMin: Int = 2
) {
    fun resolvedBgColor(): Int {
        val base = safeParseColor(bgColorHex, Color.BLACK)
        val alpha = ((bgAlphaPercent.coerceIn(0, 100) / 100f) * 255f).toInt()
        return Color.argb(alpha, Color.red(base), Color.green(base), Color.blue(base))
    }

    fun resolvedTextColor(): Int = safeParseColor(textColorHex, Color.WHITE)

    fun activeRssUrls(): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        if (rssGoogleNews) list.add("TRENDING" to "https://news.google.com/rss?hl=id&gl=ID&ceid=ID:id")
        if (rssCnbc) list.add("CNBC" to "https://www.cnbcindonesia.com/news/rss")
        if (rssCnn) list.add("CNN" to "https://www.cnnindonesia.com/nasional/rss")
        if (rssDetikNews) list.add("Detik" to "https://news.detik.com/rss")
        if (rssAntara) list.add("Antara" to "https://www.antaranews.com/rss/terkini.xml")
        if (rssTempo) list.add("Tempo" to "https://rss.tempo.co/nasional")
        if (rssRepublika) list.add("Republika" to "https://www.republika.co.id/rss")

        val customUrls = customRssUrl.split(",", "\n", ";")
            .map { it.trim() }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
        for (url in customUrls) {
            val hostLabel = try {
                val host = URI(url).host?.removePrefix("www.") ?: "Berita"
                host.substringBefore(".").uppercase()
            } catch (_: Exception) {
                "BERITA"
            }
            list.add(hostLabel to url)
        }
        return list
    }

    companion object {
        fun safeParseColor(hex: String, fallback: Int): Int {
            return try {
                val normalized = if (hex.startsWith("#")) hex else "#$hex"
                Color.parseColor(normalized)
            } catch (_: Exception) {
                fallback
            }
        }
    }
}

class TickerPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("ihsg_ticker_prefs", Context.MODE_PRIVATE)

    fun load(): TickerConfig {
        return TickerConfig(
            position = TickerPosition.fromKey(prefs.getString("position", TickerPosition.TOP_CENTER.key)),
            edgeOffsetDp = prefs.getInt("edgeOffsetDp", 6),
            includeIhsg = prefs.getBoolean("includeIhsg", true),
            rssGoogleNews = prefs.getBoolean("rssGoogleNews", true),
            rssCnbc = prefs.getBoolean("rssCnbc", true),
            rssCnn = prefs.getBoolean("rssCnn", true),
            rssDetikNews = prefs.getBoolean("rssDetikNews", true),
            rssAntara = prefs.getBoolean("rssAntara", false),
            rssTempo = prefs.getBoolean("rssTempo", false),
            rssRepublika = prefs.getBoolean("rssRepublika", false),
            newsPerSource = prefs.getInt("newsPerSource", 5),
            customRssUrl = prefs.getString("customRssUrl", "") ?: "",
            bgColorHex = prefs.getString("bgColorHex", "#000000") ?: "#000000",
            bgAlphaPercent = prefs.getInt("bgAlphaPercent", 65),
            textColorHex = prefs.getString("textColorHex", "#FFFFFF") ?: "#FFFFFF",
            fontSizeSp = prefs.getInt("fontSizeSp", 13),
            speedPxPerSec = prefs.getInt("speedPxPerSec", 90),
            intervalMode = prefs.getBoolean("intervalMode", false),
            showDurationSec = prefs.getInt("showDurationSec", 30),
            hideIntervalMin = prefs.getInt("hideIntervalMin", 5),
            refreshIntervalMin = prefs.getInt("refreshIntervalMin", 2)
        )
    }

    fun save(config: TickerConfig) {
        prefs.edit()
            .putString("position", config.position.key)
            .putInt("edgeOffsetDp", config.edgeOffsetDp)
            .putBoolean("includeIhsg", config.includeIhsg)
            .putBoolean("rssGoogleNews", config.rssGoogleNews)
            .putBoolean("rssCnbc", config.rssCnbc)
            .putBoolean("rssCnn", config.rssCnn)
            .putBoolean("rssDetikNews", config.rssDetikNews)
            .putBoolean("rssAntara", config.rssAntara)
            .putBoolean("rssTempo", config.rssTempo)
            .putBoolean("rssRepublika", config.rssRepublika)
            .putInt("newsPerSource", config.newsPerSource)
            .putString("customRssUrl", config.customRssUrl)
            .putString("bgColorHex", config.bgColorHex)
            .putInt("bgAlphaPercent", config.bgAlphaPercent)
            .putString("textColorHex", config.textColorHex)
            .putInt("fontSizeSp", config.fontSizeSp)
            .putInt("speedPxPerSec", config.speedPxPerSec)
            .putBoolean("intervalMode", config.intervalMode)
            .putInt("showDurationSec", config.showDurationSec)
            .putInt("hideIntervalMin", config.hideIntervalMin)
            .putInt("refreshIntervalMin", config.refreshIntervalMin)
            .apply()
    }
}
