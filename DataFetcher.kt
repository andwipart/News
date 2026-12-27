package com.example.ihsgnewsticker

import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object DataFetcher {

    private const val IHSG_URL =
        "https://query1.finance.yahoo.com/v8/finance/chart/%5EJKSE?interval=1m&range=1d"

    fun buildTickerLine(config: TickerConfig): String {
        val segments = mutableListOf<String>()

        if (config.includeIhsg) {
            val ihsg = fetchIhsgQuote()
            segments.add(ihsg ?: "IHSG: memuat data...")
        }

        // Ambil berita terbaru dari setiap kanal aktif
        val rssSources = config.activeRssUrls()
        val maxPerSource = config.newsPerSource.coerceIn(1, 10)
        val perSourceLists = mutableListOf<List<String>>()
        val seenNormalized = mutableSetOf<String>()

        for ((label, url) in rssSources) {
            val rawTitles = fetchRssTitles(url, maxItems = maxPerSource)
            val tagged = mutableListOf<String>()
            for (title in rawTitles) {
                val normalized = title.lowercase(Locale.ROOT)
                    .replace("[^a-z0-9 ]".toRegex(), "")
                    .trim()
                if (normalized.isNotEmpty() && seenNormalized.add(normalized)) {
                    tagged.add("[$label] $title")
                }
            }
            if (tagged.isNotEmpty()) {
                perSourceLists.add(tagged)
            }
        }

        // Campur bergantian (round-robin) agar kanal berita selalu bervariasi & up-to-date
        var index = 0
        var added = true
        while (added) {
            added = false
            for (list in perSourceLists) {
                if (index < list.size) {
                    segments.add(list[index])
                    added = true
                }
            }
            index++
        }

        if (segments.isEmpty()) {
            return "Pilih minimal 1 kanal berita trending atau aktifkan IHSG."
        }
        return segments.joinToString(separator = "   •   ") + "   •   "
    }

    private fun fetchIhsgQuote(): String? {
        return try {
            val body = httpGet(IHSG_URL) ?: return null
            val root = JSONObject(body)
            val result = root.getJSONObject("chart")
                .getJSONArray("result")
                .getJSONObject(0)
            val meta = result.getJSONObject("meta")
            val price = meta.optDouble("regularMarketPrice", Double.NaN)
            val prevClose = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", Double.NaN))
            if (price.isNaN()) return null

            val symbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
                groupingSeparator = '.'
                decimalSeparator = ','
            }
            val dfPrice = DecimalFormat("#,##0.00", symbols)
            val dfPct = DecimalFormat("0.00", symbols)

            if (!prevClose.isNaN() && prevClose > 0.0) {
                val diff = price - prevClose
                val pct = (diff / prevClose) * 100.0
                val arrow = if (diff >= 0) "▲" else "▼"
                val sign = if (diff >= 0) "+" else ""
                "IHSG ${dfPrice.format(price)} ($sign${dfPct.format(pct)}% $arrow)"
            } else {
                "IHSG ${dfPrice.format(price)}"
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchRssTitles(urlString: String, maxItems: Int): List<String> {
        val titles = mutableListOf<String>()
        return try {
            val xml = httpGet(urlString) ?: return emptyList()
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var insideItem = false
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && titles.size < maxItems) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        if (tag == "item" || tag == "entry") {
                            insideItem = true
                        } else if (insideItem && tag == "title") {
                            val text = parser.nextText().trim()
                                .replace("\s+".toRegex(), " ")
                            if (text.isNotEmpty()) {
                                titles.add(text)
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        if (tag == "item" || tag == "entry") {
                            insideItem = false
                        }
                    }
                }
                eventType = parser.next()
            }
            titles
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android) IHSGNewsTicker/1.1")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
