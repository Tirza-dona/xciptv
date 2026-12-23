package com.bobtv.player

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Session(val server: String, val user: String, val pass: String)

enum class Kind { LIVE, MOVIE, SERIES }

data class Category(val id: String, val name: String)

data class Item(
    val id: String,
    val name: String,
    val icon: String,
    val sub: String,
    val kind: Kind,
    val container: String = ""
)

data class Episode(
    val id: String,
    val title: String,
    val season: String,
    val number: String,
    val container: String
)

class XtreamException(message: String) : Exception(message)

object SessionStore {
    private const val PREFS = "bobtv_session"

    fun save(ctx: Context, s: Session) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("server", s.server)
            .putString("user", s.user)
            .putString("pass", s.pass)
            .apply()
    }

    fun load(ctx: Context): Session? {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val server = p.getString("server", null) ?: return null
        val user = p.getString("user", null) ?: return null
        val pass = p.getString("pass", null) ?: return null
        if (server.isBlank() || user.isBlank()) return null
        return Session(server, user, pass)
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

fun normalizeServer(raw: String): String {
    var s = raw.trim()
    if (s.isEmpty()) return s
    if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
        s = "http://$s"
    }
    val cut = s.indexOf("/player_api.php")
    if (cut >= 0) s = s.substring(0, cut)
    val cutLive = s.indexOf("/live/")
    if (cutLive >= 0) s = s.substring(0, cutLive)
    while (s.endsWith("/")) s = s.dropLast(1)
    return s
}

object Xtream {
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    fun apiUrl(s: Session, action: String?, params: Map<String, String> = emptyMap()): String {
        val sb = StringBuilder()
        sb.append(s.server).append("/player_api.php?username=").append(enc(s.user))
            .append("&password=").append(enc(s.pass))
        if (action != null) sb.append("&action=").append(enc(action))
        for ((k, v) in params) {
            sb.append("&").append(enc(k)).append("=").append(enc(v))
        }
        return sb.toString()
    }

    fun getText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 60000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV) BOB-TV/1.0")
            setRequestProperty("Accept", "application/json, text/plain, */*")
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        if (stream == null) throw XtreamException("Servidor respondeu HTTP $code")
        val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()
        if (code !in 200..299) throw XtreamException("Servidor respondeu HTTP $code")
        return text
    }

    fun validate(s: Session): Boolean {
        val text = getText(apiUrl(s, null))
        val trimmed = text.trim()
        if (!trimmed.startsWith("{")) throw XtreamException("Resposta inesperada do servidor")
        val obj = JSONObject(trimmed)
        val info = obj.optJSONObject("user_info")
            ?: throw XtreamException("Login recusado pelo servidor")
        val auth = info.optInt("auth", -1)
        if (auth == 1) return true
        val msg = info.optString("message", "")
        throw XtreamException(if (msg.isNotBlank()) msg else "Usuário ou senha não conferem")
    }

    fun categories(s: Session, kind: Kind): List<Category> {
        val action = when (kind) {
            Kind.LIVE -> "get_live_categories"
            Kind.MOVIE -> "get_vod_categories"
            Kind.SERIES -> "get_series_categories"
        }
        val arr = JSONArray(getText(apiUrl(s, action)))
        val out = ArrayList<Category>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("category_id")
            val name = o.optString("category_name")
            if (id.isNotBlank() && name.isNotBlank()) out.add(Category(id, name))
        }
        return out
    }

    fun items(s: Session, kind: Kind, categoryId: String): List<Item> {
        val action = when (kind) {
            Kind.LIVE -> "get_live_streams"
            Kind.MOVIE -> "get_vod_streams"
            Kind.SERIES -> "get_series"
        }
        val params = if (categoryId.isNotBlank()) mapOf("category_id" to categoryId) else emptyMap()
        val arr = JSONArray(getText(apiUrl(s, action, params)))
        val out = ArrayList<Item>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").ifBlank { o.optString("title") }
            if (name.isBlank()) continue
            when (kind) {
                Kind.LIVE -> {
                    val id = o.optString("stream_id")
                    if (id.isBlank() || id == "0") continue
                    out.add(Item(id, name, o.optString("stream_icon"), "", kind))
                }
                Kind.MOVIE -> {
                    val id = o.optString("stream_id")
                    if (id.isBlank() || id == "0") continue
                    val rating = o.optString("rating", o.optString("ratingKey", ""))
                    val year = o.optString("year", o.optString("releasedate", "")).take(4)
                    val sub = listOf(year, if (rating.isNotBlank()) "★ $rating" else "").filter { it.isNotBlank() }.joinToString(" • ")
                    out.add(Item(id, name, o.optString("stream_icon").ifBlank { o.optString("cover") }, sub, kind, o.optString("container_extension", "mp4")))
                }
                Kind.SERIES -> {
                    val id = o.optString("series_id").ifBlank { o.optString("stream_id") }
                    if (id.isBlank() || id == "0") continue
                    val rating = o.optString("rating", "")
                    val sub = listOf(o.optString("genre", ""), if (rating.isNotBlank()) "★ $rating" else "").filter { it.isNotBlank() }.joinToString(" • ")
                    out.add(Item(id, name, o.optString("cover").ifBlank { o.optString("stream_icon") }, sub, kind))
                }
            }
        }
        return out
    }

    fun episodes(s: Session, seriesId: String): List<Episode> {
        val obj = JSONObject(getText(apiUrl(s, "get_series_info", mapOf("series_id" to seriesId))))
        val epsObj = obj.optJSONObject("episodes") ?: return emptyList()
        val out = ArrayList<Episode>()
        val seasonKeys = epsObj.keys().asSequence().toList()
            .sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
        for (season in seasonKeys) {
            val arr: JSONArray = epsObj.optJSONArray(season) ?: continue
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isBlank() || id == "0") continue
                val num = o.optString("episode_num", (i + 1).toString())
                val title = o.optString("title").ifBlank { "Episódio $num" }
                out.add(Episode(id, title, season, num, o.optString("container_extension", "mp4")))
            }
        }
        return out
    }

    private fun safeExt(ext: String): String {
        val e = ext.lowercase().filter { it.isLetterOrDigit() }
        return if (e.isBlank()) "mp4" else e.take(4)
    }

    fun liveUrl(s: Session, item: Item): String =
        "${s.server}/live/${enc(s.user)}/${enc(s.pass)}/${item.id}.m3u8"

    fun movieUrl(s: Session, item: Item): String =
        "${s.server}/movie/${enc(s.user)}/${enc(s.pass)}/${item.id}.${safeExt(item.container)}"

    fun seriesEpisodeUrl(s: Session, ep: Episode): String =
        "${s.server}/series/${enc(s.user)}/${enc(s.pass)}/${ep.id}.${safeExt(ep.container)}"
}
