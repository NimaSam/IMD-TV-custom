package org.imdtv.iptvtv.data.addons

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** A part of an episode the player offers to skip: its intro, or the recap of earlier episodes. */
data class SkipPart(val from: Long, val to: Long, val recap: Boolean = false)

/** introdb.app: where series' intros and recaps are, from its users. No key; a series it doesn't know gives nothing. */
class IntroDb(private val http: OkHttpClient, private val base: HttpUrl = "https://api.introdb.app/".toHttpUrl()) {
    suspend fun parts(imdbId: String, season: Int, episode: Int): List<SkipPart> = withContext(Dispatchers.IO) {
        val url = base.newBuilder().addPathSegment("segments").addQueryParameter("imdb_id", imdbId).addQueryParameter("season", "$season").addQueryParameter("episode", "$episode").build()
        http.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { r ->
            if (!r.isSuccessful) throw java.io.IOException("IntroDB HTTP ${r.code}")
            val o = Json.parseToJsonElement(r.body?.string().orEmpty()).jsonObject
            listOf("recap", "intro").mapNotNull { k ->
                val p = o[k] as? JsonObject ?: return@mapNotNull null
                fun ms(n: String) = p[n]?.jsonPrimitive?.longOrNull
                val to = ms("end_ms") ?: return@mapNotNull null
                SkipPart(ms("start_ms") ?: 0, to, k == "recap").takeIf { it.to - it.from >= 5_000 }
            }
        }
    }
}
