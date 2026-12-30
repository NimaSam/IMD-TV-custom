package org.imdtv.iptvtv.connect

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.imdtv.iptvtv.AppContainer
import org.imdtv.iptvtv.data.db.ChannelEntity
import org.imdtv.iptvtv.data.db.ProviderEntity
import org.imdtv.iptvtv.data.db.ProviderType
import org.imdtv.iptvtv.data.model.StreamFormat
import org.imdtv.iptvtv.data.settings.GuideKind
import java.util.UUID

internal data class ConnectRequest(val channelId: String?, val sports: Boolean, val nonce: String = UUID.randomUUID().toString()) {
    companion object {
        fun parse(channelId: String?, sports: Boolean): ConnectRequest? {
            if (sports && channelId == null) return ConnectRequest(null, true)
            if (channelId.isNullOrBlank() || !channelId.matches(Regex("[A-Za-z0-9+_.@-]{1,120}"))) return null
            return ConnectRequest(channelId.substringBefore('@').lowercase(), false)
        }
    }
}

/** A small local-catalogue adapter; matching uses stable tvg-id, across both saved playlists. */
internal object FireFrameConnect {
    val pending = MutableStateFlow<ConnectRequest?>(null)
    @Volatile var returnToWidget = false
    private val lock = Mutex()
    private const val BASE = "http://127.0.0.1:8766/"
    private const val DAY = 86_400_000L
    fun complete(request: ConnectRequest) { pending.compareAndSet(request, null) }

    suspend fun resolve(c: AppContainer, request: ConnectRequest): ChannelEntity? = withTimeout(60_000L) {
        withContext(Dispatchers.IO) { lock.withLock {
            val prefs = c.appContext.getSharedPreferences("fireframe_connect", 0)
            if (!prefs.getBoolean("configured", false)) {
                // Avoid bulk automatic guide downloads; FireFrame already maintains the small daily guide.
                c.settings.update { it.copy(lastChannelOnStart = false, spoilerFree = true,
                    epgUpdateOnStart = false, epgUpdateOnPlaylistChange = false, epgUpdateIntervalHours = 24,
                    guideOrder = listOf(GuideKind.PLAYLIST, GuideKind.USER)) }
                prefs.edit().putBoolean("configured", true).apply()
            }
            for ((file, name) in listOf("persian-iran.m3u" to "Persian & Iran - Topics", "sports-worldwide.m3u" to "Sports Worldwide - Topics")) {
                var provider = c.db.providerDao().all().firstOrNull { it.type == ProviderType.M3U && it.url == BASE + file }
                if (provider == null) {
                    val id = c.providerRepository.add(ProviderEntity(name = name, type = ProviderType.M3U, url = BASE + file,
                        username = null, password = null, userAgent = null, streamFormat = StreamFormat.HLS,
                        epgOverrideUrls = if (file == "persian-iran.m3u") listOf(BASE + "iran-guide.xml") else emptyList(), lastSync = null))
                    provider = c.db.providerDao().get(id)!!
                }
                if (provider.lastSync == null || System.currentTimeMillis() - provider.lastSync!! > DAY) {
                    // No logo-catalogue download on the direct-open path.
                    c.catalogueSync.sync(provider.id, c.sourceFor(provider))
                    c.db.providerDao().setLastSync(provider.id, System.currentTimeMillis())
                }
            }
            if (request.sports) return@withLock null
            val matches = c.db.providerDao().all().filter { it.enabled && !it.type.mediaServer }
                .flatMap { c.db.channelDao().shownForGuide(it.id) }
                .filter { !it.parentalLock && it.mergedInto == null && it.tvgId?.substringBefore('@')?.lowercase() == request.channelId }
            if (matches.size != 1) throw IllegalStateException("Requested channel missing or ambiguous")
            val channel = matches.single()
            c.providerRepository.setActive(channel.providerId)
            // A bounded local guide import before opening; no remote EPG source is fetched here.
            for (source in c.db.epgDao().sources(channel.providerId).filter { it.url == BASE + "iran-guide.xml" }) {
                if (source.lastFetched == null || System.currentTimeMillis() - source.lastFetched!! > DAY) {
                    try { c.epgImporter.import(source, 7, 0) }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: Exception) { /* Channel opening remains available without guide data. */ }
                }
            }
            c.epgMatcher.rematch(channel.providerId, c.settings.settings.first().guideOrder)
            android.util.Log.i("FireFrameConnect", "Resolved ${request.channelId} to channel ${channel.id}, provider ${channel.providerId}")
            channel
        } }
    }
}
