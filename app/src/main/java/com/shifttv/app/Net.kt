package com.shifttv.app

import android.net.Uri
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object Http {
    const val UA =
        "Mozilla/5.0 (Linux; Android 12; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun get(url: String): String {
        val request = Request.Builder().url(url.trim()).header("User-Agent", UA).build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("The server replied with code ${response.code}")
            response.body?.string() ?: throw IOException("The server sent an empty reply")
        }
    }
}

object XtreamApi {

    fun base(raw: String): String {
        var s = raw.trim().trimEnd('/')
        if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
            s = "http://$s"
        }
        return s
    }

    private fun api(src: Source, action: String? = null): String {
        val u = Uri.encode(src.username)
        val p = Uri.encode(src.password)
        val tail = if (action != null) "&action=$action" else ""
        return "${base(src.url)}/player_api.php?username=$u&password=$p$tail"
    }

    fun login(src: Source): String {
        val root = JSONObject(Http.get(api(src)))
        val info = root.optJSONObject("user_info")
            ?: throw IOException("This doesn't look like an Xtream server")
        if (info.optString("auth") != "1") {
            throw IOException("Login rejected. Check the username and password")
        }
        val status = info.optString("status").ifBlank { "Active" }
        val exp = info.optString("exp_date").toLongOrNull()
        val expText = if (exp != null) {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(exp * 1000))
        } else {
            "no expiry date"
        }
        return "$status, expires $expText"
    }

    fun liveChannels(src: Source): List<Channel> {
        val categories = HashMap<String, String>()
        try {
            val arr = JSONArray(Http.get(api(src, "get_live_categories")))
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                categories[c.optString("category_id")] = c.optString("category_name")
            }
        } catch (e: Exception) {
            // Categories are optional; channels can still load without them.
        }

        val streams = JSONArray(Http.get(api(src, "get_live_streams")))
        val b = base(src.url)
        val u = Uri.encode(src.username)
        val p = Uri.encode(src.password)
        val out = ArrayList<Channel>(streams.length())
        for (i in 0 until streams.length()) {
            val o = streams.getJSONObject(i)
            val id = o.optString("stream_id")
            if (id.isBlank()) continue
            out.add(
                Channel(
                    id = "x${i}_$id",
                    name = o.optString("name").ifBlank { "Channel $id" },
                    url = "$b/live/$u/$p/$id.${src.ext}",
                    logo = o.optString("stream_icon").takeIf { it.isNotBlank() && it != "null" },
                    group = categories[o.optString("category_id")] ?: "Other",
                ),
            )
        }
        return out
    }
}
