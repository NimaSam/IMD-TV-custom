package org.imdtv.iptvtv.player

import androidx.media3.common.C
import androidx.media3.common.DrmInitData
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.drm.DrmSessionEventListener
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.extractor.mp4.PsshAtomUtil
import java.nio.ByteBuffer
import java.util.Base64
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * ClearKey with the playlist's own keys on a stream whose manifest names only Widevine or PlayReady: Media3 refused it, although
 * the keys are all it needs (Kodi and TiviMate play these; Discord, 20 Dec). [inner] is asked with the playlist's key ids instead.
 */
internal class ClearKeySessions(private val inner: DrmSessionManager, keysJson: String) : DrmSessionManager by inner {
    private val init = PsshAtomUtil.buildPsshAtom(C.COMMON_PSSH_UUID, clearKeyIds(keysJson).toTypedArray(), null)
    private fun Format.withKeys(): Format = drmInitData?.let { d ->
        buildUpon().setDrmInitData(DrmInitData(d.schemeType, DrmInitData.SchemeData(C.CLEARKEY_UUID, MimeTypes.VIDEO_MP4, init))).build()
    } ?: this
    // Not left to [inner]: `by` doesn't forward Java's default methods.
    override fun prepare() = inner.prepare()
    override fun release() = inner.release()
    override fun preacquireSession(events: DrmSessionEventListener.EventDispatcher?, format: Format) = inner.preacquireSession(events, format.withKeys())
    override fun acquireSession(events: DrmSessionEventListener.EventDispatcher?, format: Format) = inner.acquireSession(events, format.withKeys())
    override fun getCryptoType(format: Format) = inner.getCryptoType(format.withKeys())
}

/** The key ids of a JWK set (clearKeysJson's). */
internal fun clearKeyIds(keysJson: String): List<UUID> = Json.parseToJsonElement(keysJson).jsonObject.getValue("keys").jsonArray.map { k ->
    ByteBuffer.wrap(Base64.getUrlDecoder().decode(k.jsonObject.getValue("kid").jsonPrimitive.content)).let { UUID(it.long, it.long) }
}
