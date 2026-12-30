package org.imdtv.iptvtv.connect

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import org.imdtv.iptvtv.MainActivity

/** Signature-protected entry; no URL or database ID supplied by the caller is executed. */
class ConnectActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val request = ConnectRequest.parse(intent.getStringExtra("channel_id"), intent.getBooleanExtra("sports", false))
        if (request == null) { finish(); return }
        FireFrameConnect.returnToWidget = true
        FireFrameConnect.pending.value = request
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}
