package org.imdtv.iptvtv.connect

import org.junit.Assert.*
import org.junit.Test

class ConnectRequestTest {
    @Test fun channelIdentityIsNormalized() {
        assertEquals("irib3.ir", ConnectRequest.parse("IRIB3.ir@SD", false)?.channelId)
        assertEquals("varzeshtv.ir", ConnectRequest.parse("VarzeshTV.ir", false)?.channelId)
    }
    @Test fun navigationAcceptsOnlyAnIdentityOrSportsHub() {
        assertNull(ConnectRequest.parse(null, false))
        assertNull(ConnectRequest.parse("", false))
        assertNull(ConnectRequest.parse("https://example.com/live.m3u8", false))
        assertNull(ConnectRequest.parse("../../private", false))
        assertNull(ConnectRequest.parse("a".repeat(121), false))
        assertTrue(ConnectRequest.parse(null, true)!!.sports)
    }
    @Test fun repeatedClicksRemainDistinctRequests() {
        assertNotEquals(ConnectRequest.parse("IRIB3.ir", false)?.nonce, ConnectRequest.parse("IRIB3.ir", false)?.nonce)
    }
}
