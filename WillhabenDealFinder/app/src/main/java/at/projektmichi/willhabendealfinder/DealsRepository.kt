package at.projektmichi.willhabendealfinder

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class DealsRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    // Worker root currently answers "willhabenbot ready". Try likely API routes;
    // change this list once the real route is confirmed by the Worker implementation.
    private val candidatePaths = listOf("/deals", "/api/deals", "/v1/deals")

    fun fetchDeals(): List<Deal> {
        var lastProblem = "Der Worker hat keine Deal-API geliefert."
        for (path in candidatePaths) {
            val requestBuilder = Request.Builder()
                .url(BuildConfig.API_BASE_URL.trimEnd('/') + path)
                .header("Accept", "application/json")
                .get()
            if (BuildConfig.API_KEY.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer ${BuildConfig.API_KEY}")
                requestBuilder.header("X-API-Key", BuildConfig.API_KEY)
            }
            try {
                client.newCall(requestBuilder.build()).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        lastProblem = "$path antwortet mit HTTP ${response.code}."
                        return@use
                    }
                    val parsed = parseDeals(body)
                    if (parsed != null) return parsed
                    lastProblem = "$path liefert kein unterstütztes JSON-Format."
                }
            } catch (e: Exception) {
                lastProblem = when (e) {
                    is IOException -> "Verbindungsfehler bei $path: ${e.message ?: "Netzwerk nicht erreichbar"}"
                    else -> "Fehler bei $path: ${e.message ?: "unbekannter Fehler"}"
                }
            }
        }
        throw IOException("Keine Deal-Liste gefunden. $lastProblem Prüfe Worker-Route und gegebenenfalls API-Key.")
    }

    private fun parseDeals(raw: String): List<Deal>? {
        val json = try { org.json.JSONTokener(raw).nextValue() } catch (_: Exception) { return null }
        val array = when (json) {
            is JSONArray -> json
            is JSONObject -> {
                val keys = listOf("deals", "items", "results", "data")
                keys.firstNotNullOfOrNull { key ->
                    when (val value = json.opt(key)) {
                        is JSONArray -> value
                        is JSONObject -> value.optJSONArray("deals") ?: value.optJSONArray("items")
                        else -> null
                    }
                }
            }
            else -> null
        } ?: return null

        val result = mutableListOf<Deal>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val title = item.firstString("title", "name", "headline") ?: continue
            val price = item.firstString("price", "displayPrice", "amount") ?: "Preis unbekannt"
            val date = item.firstString("date", "createdAt", "publishedAt", "timestamp") ?: "Datum unbekannt"
            val source = item.firstString("source", "platform") ?: "Willhaben"
            val url = item.firstString("url", "link", "href") ?: ""
            val id = item.firstString("id", "listingId") ?: url.ifBlank { "$i-$title" }
            val description = item.firstString("description", "text", "subtitle") ?: ""
            result += Deal(id, title, price, date, source, url, description)
        }
        return result
    }

    private fun JSONObject.firstString(vararg keys: String): String? {
        for (key in keys) {
            val value = opt(key)
            if (value != null && value != JSONObject.NULL) {
                val text = value.toString().trim()
                if (text.isNotEmpty() && text != "null") return text
            }
        }
        return null
    }
}
