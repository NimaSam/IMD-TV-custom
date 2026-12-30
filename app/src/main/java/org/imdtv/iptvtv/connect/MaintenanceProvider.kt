package org.imdtv.iptvtv.connect

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.imdtv.iptvtv.IptvApp
import org.imdtv.iptvtv.data.backup.*
import org.imdtv.iptvtv.data.security.m3uBackupUrl
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

/** Same-signature maintenance only. Never reads the original IMD TV application's storage. */
class MaintenanceProvider : ContentProvider() {
    private val restoring = AtomicBoolean(false)
    override fun onCreate() = true
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        context!!.enforceCallingPermission("org.imdtv.iptvtv.fireframe.MAINTENANCE", "FireFrame maintenance permission required")
        val app = context!!.applicationContext as IptvApp
        return try { runBlocking(Dispatchers.IO) { withTimeout(120_000L) {
            app.containerReady.await()
            val c = app.container
            when (method) {
                "status" -> Bundle().apply {
                    putBoolean("ok", true)
                    putInt("playlists", c.db.providerDao().all().size)
                    putInt("channels", c.db.providerDao().all().sumOf { c.db.channelDao().count(it.id) })
                    putBoolean("restoring", restoring.get())
                }
                "export" -> {
                    check(!restoring.get()) { "A restore is already running" }
                    val json = encodeBackup(c.backup.create(withLogins = false))
                    require(json.length <= 200_000) { "Use IMD TV Connect's native export for this large backup" }
                    Bundle().apply { putBoolean("ok", true); putString("json", json) }
                }
                "validate", "restore" -> {
                    val json = extras?.getString("json") ?: error("Missing Connect backup")
                    require(json.length <= 200_000) { "Connect backup is too large" }
                    val backup = decodeBackup(json)
                    require(backup.version == BACKUP_VERSION && backup.playlists.size <= 30) { "Unsupported Connect backup" }
                    val providers = c.db.providerDao().all()
                    for (p in backup.playlists) {
                        require(p.url.length <= 8192) { "Invalid playlist address" }
                        if (needsLogin(p)) require(providers.any { it.type.name == p.type && (it.url == p.url || m3uBackupUrl(it.url) == p.url) }) {
                            "Restore playlist logins first in IMD TV Connect"
                        }
                    }
                    if (method == "validate") Bundle().apply { putBoolean("ok", true); putInt("playlists", backup.playlists.size) }
                    else {
                        check(restoring.compareAndSet(false, true)) { "A restore is already running" }
                        try {
                            // Public local catalogues remain available while FireFrame performs this call.
                            val result = c.backup.restore(backup, emptyMap(), { true }, { it.javaClass.simpleName })
                            Bundle().apply {
                                putBoolean("ok", result.failed.isEmpty())
                                putInt("applied", result.applied); putInt("skipped", result.skipped)
                                if (result.failed.isNotEmpty()) putString("error", "Some playlists could not be restored: " + result.failed.joinToString(", "))
                            }
                        } finally { restoring.set(false) }
                    }
                }
                else -> error("Unknown maintenance action")
            }
        } } } catch (e: Exception) {
            Bundle().apply { putBoolean("ok", false); putString("error", e.message ?: "Maintenance failed") }
        }
    }
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
