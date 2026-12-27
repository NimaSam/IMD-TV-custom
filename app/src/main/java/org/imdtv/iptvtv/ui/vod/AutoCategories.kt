package org.imdtv.iptvtv.ui.vod

import org.imdtv.iptvtv.data.addons.TmdbTitleEntity
import org.imdtv.iptvtv.data.addons.tmdbKey
import org.imdtv.iptvtv.data.catalogue.detectCountry
import org.imdtv.iptvtv.data.catalogue.languageOf
import org.imdtv.iptvtv.data.catalogue.tvLanguage
import org.imdtv.iptvtv.data.db.TitleRow

/** The cached title for a library [key]; a key with no year ("MOVIE|alien|") takes the most popular of that name. */
private fun resolver(cache: Map<String, TmdbTitleEntity>): (String) -> TmdbTitleEntity? {
    val byName = HashMap<String, TmdbTitleEntity>()
    for (e in cache.values) { val n = e.key.substringBeforeLast('|'); if ((byName[n]?.popularity ?: -1.0) < e.popularity) byName[n] = e }
    return { k -> cache[k] ?: if (k.endsWith('|')) byName[k.dropLast(1)] else null }
}

/** Automatic library: genre id → item ids, most popular first, each title once (the first playlist's), at most [limit]. */
fun genreIndex(titles: List<TitleRow>, cache: Map<String, TmdbTitleEntity>, series: Boolean, limit: Int = VodViewModel.GRID_LIMIT): Map<Int, List<Long>> {
    val find = resolver(cache)
    val seen = HashSet<String>()
    val out = HashMap<Int, MutableList<Pair<Double, Long>>>()
    for (r in titles) {
        val e = tmdbKey(series, r.name, r.year)?.let(find) ?: continue
        if (e.genres.isEmpty() || !seen.add(e.key)) continue
        for (g in e.genres.split(',')) g.toIntOrNull()?.let { out.getOrPut(it) { ArrayList() } += e.popularity to r.id }
    }
    return out.mapValues { (_, l) -> l.sortedByDescending { it.first }.take(limit).map { it.second } }
}

/** Trending: the library's ids for [trending] keys, in that order, each once; a library title with no year matches by name. */
fun trendingIds(titles: List<TitleRow>, trending: List<String>, series: Boolean): List<Long> =
    titleIndex(titles, series).let { byKey -> trending.mapNotNull(byKey::idOf).distinct() }

/** The library's titles by [tmdbKey]: of several copies the one tagged as in [language] ("EN - "), else with no tag, else the first. */
internal fun titleIndex(titles: List<TitleRow>, series: Boolean, language: String = tvLanguage()): Map<String, Long> {
    fun rank(r: TitleRow) = when (languageOf(detectCountry(r.name))) { language -> 0; "Other" -> 1; else -> 2 }
    val best = HashMap<String, TitleRow>()
    for (r in titles) { val k = tmdbKey(series, r.name, r.year) ?: continue; val had = best[k]; if (had == null || rank(r) < rank(had)) best[k] = r }
    return best.mapValues { it.value.id }
}
internal fun Map<String, Long>.idOf(key: String): Long? = this[key] ?: this[key.substringBeforeLast('|') + "|"]
