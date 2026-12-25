package org.imdtv.iptvtv.player

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.DrmInitData
import androidx.media3.common.Format
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.drm.DrmSession
import androidx.media3.exoplayer.drm.DrmSessionEventListener
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.extractor.mp4.PsshAtomUtil
import org.imdtv.iptvtv.data.source.clearKeysJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ClearKeySessionsTest {
    @Test fun aManifestNamingOnlyWidevineIsAskedWithThePlaylistsKeyIds() {
        var asked: Format? = null
        val inner = object : DrmSessionManager {
            override fun setPlayer(looper: Looper, id: PlayerId) = Unit
            override fun acquireSession(e: DrmSessionEventListener.EventDispatcher?, f: Format): DrmSession? = null.also { asked = f }
            override fun getCryptoType(f: Format) = C.CRYPTO_TYPE_FRAMEWORK
        }
        val kid = "00112233-4455-6677-8899-aabbccddeeff"
        val m = ClearKeySessions(inner, clearKeysJson("${kid.replace("-", "")}:ffeeddccbbaa99887766554433221100"))
        m.acquireSession(null, Format.Builder().setDrmInitData(DrmInitData("cenc", DrmInitData.SchemeData(C.WIDEVINE_UUID, "video/mp4", byteArrayOf(1)))).build())
        val d = asked!!.drmInitData!!
        assertEquals("cenc", d.schemeType); assertEquals(1, d.schemeDataCount); assertEquals(C.CLEARKEY_UUID, d[0].uuid)
        assertEquals(listOf(kid), PsshAtomUtil.parsePsshAtom(d[0].data!!)!!.keyIds!!.map { it.toString() })
        m.acquireSession(null, Format.Builder().build()) // a clear track stays clear
        assertNull(asked!!.drmInitData)
    }
}
