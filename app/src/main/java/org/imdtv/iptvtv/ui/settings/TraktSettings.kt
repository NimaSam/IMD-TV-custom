package org.imdtv.iptvtv.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.imdtv.iptvtv.IptvApp
import org.imdtv.iptvtv.R
import org.imdtv.iptvtv.data.addons.TraktCode

/** Settings › Movies & Series › Trakt: sign in with a code on a phone, then update now or disconnect. */
@Composable
fun TraktRows(first: FocusRequester) {
    val c = (LocalContext.current.applicationContext as IptvApp).container
    val scope = rememberCoroutineScope()
    val account by c.trakt.account.collectAsState()
    val syncedAt by c.trakt.syncedAt.collectAsState()
    var code by remember { mutableStateOf<TraktCode?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var failed by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    val busy = job != null && code == null
    fun run(block: suspend () -> Boolean) { failed = false; sure = false; job = scope.launch { try { failed = !block() } catch (e: CancellationException) { throw e } catch (e: Exception) { failed = true } finally { code = null; job = null } } }
    val problem = stringResource(R.string.trakt_failed)
    // One row that changes, so the focus stays on it from signing in to signed in.
    val a = account
    val shown = code
    when {
        a != null -> SettingRow(stringResource(R.string.trakt_update), if (failed) problem else stringResource(R.string.trakt_connected, a),
            if (syncedAt > 0) updatedLabel(syncedAt) else null, Modifier.focusRequester(first), busy = busy) { if (job == null) run { c.trakt.sync(force = true) } }
        shown != null -> SettingRow(stringResource(R.string.set_b_plex_code, shown.code), stringResource(R.string.trakt_code_expl, shown.url.removePrefix("https://")), stringResource(R.string.live_cancel), Modifier.focusRequester(first)) { job?.cancel() }
        else -> SettingRow(stringResource(R.string.trakt_connect), if (failed) problem else stringResource(R.string.trakt_expl), null, Modifier.focusRequester(first), busy = busy) {
            // The first update belongs to the app: it goes on if this page is closed.
            if (job == null) run { c.trakt.connect { code = it }.also { ok -> if (ok) c.background.launch { c.trakt.sync(force = true) } } }
        }
    }
    if (shown != null) Image(qrImage(shown.url), contentDescription = shown.url, filterQuality = FilterQuality.None,
        modifier = Modifier.padding(start = 16.dp, top = 4.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(10.dp).size(150.dp))
    if (a != null) SettingRow(stringResource(R.string.trakt_disconnect), stringResource(if (sure) R.string.trakt_disconnect_sure else R.string.trakt_disconnect_expl), null) {
        if (!sure) sure = true else { runCatching { first.requestFocus() }; sure = false; c.background.launch { c.trakt.disconnect() } }
    }
    SettingRow(stringResource(R.string.trakt), stringResource(R.string.trakt_notice), null, info = true) {}
}
