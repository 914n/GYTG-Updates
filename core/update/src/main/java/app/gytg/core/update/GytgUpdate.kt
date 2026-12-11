package app.gytg.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * Prüft, ob es in github.com/914n/GYTG-Updates eine neuere Version der App gibt.
 * Beim App-Start höchstens einmal am Tag; über [checkNow] jederzeit auf Knopfdruck.
 */
object GytgUpdate {

    const val RELEASES_URL = "https://api.github.com/repos/914n/GYTG-Updates/releases?per_page=100"

    private const val PREFS = "gytg_update"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_VERSION = "version"
    private const val KEY_URL = "url"
    private const val KEY_DISMISSED_VERSION = "dismissed_version"
    private const val KEY_DISMISSED_AT = "dismissed_at"
    private const val CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
    private const val SNOOZE_MS = 3L * 24 * 60 * 60 * 1000

    /** Ergebnis einer Update-Suche. */
    sealed interface CheckResult {
        data class Available(val info: UpdateInfo) : CheckResult
        data object UpToDate : CheckResult
        data object DebugBuild : CheckResult
        data object Failed : CheckResult
    }

    /**
     * [app] ist der Name aus dem Tag, z. B. "vault", "mind", "move" oder "home".
     * Gibt null zurück, wenn es nichts Neueres gibt, die App ein Debug-Build ist oder kein Netz da ist.
     */
    suspend fun check(context: Context, app: String, force: Boolean = false): UpdateInfo? =
        (checkDetailed(context, app, force) as? CheckResult.Available)?.info

    /** Sucht sofort nach einem Update (ohne Tages-Pause), z. B. für den Knopf in den Einstellungen. */
    suspend fun checkNow(context: Context, app: String): CheckResult = checkDetailed(context, app, force = true)

    private suspend fun checkDetailed(context: Context, app: String, force: Boolean): CheckResult =
        withContext(Dispatchers.IO) {
            val current = currentVersion(context) ?: return@withContext CheckResult.Failed
            if (current.contains("-debug")) return@withContext CheckResult.DebugBuild

            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()

            if (!force && now - prefs.getLong(KEY_LAST_CHECK, 0) < CHECK_INTERVAL_MS) {
                val v = prefs.getString(KEY_VERSION, null)
                val url = prefs.getString(KEY_URL, null)
                return@withContext if (v != null && url != null && UpdateLogic.isNewer(v, current)) {
                    CheckResult.Available(UpdateInfo(v, url))
                } else CheckResult.UpToDate
            }

            val releases = try {
                parseReleases(download(RELEASES_URL))
            } catch (e: Exception) {
                return@withContext CheckResult.Failed
            }
            val info = UpdateLogic.newestFor(app, releases, current)
            prefs.edit()
                .putLong(KEY_LAST_CHECK, now)
                .putString(KEY_VERSION, info?.version)
                .putString(KEY_URL, info?.downloadUrl)
                .apply()
            if (info != null) CheckResult.Available(info) else CheckResult.UpToDate
        }

    /** "Später": blendet den Hinweis für diese Version drei Tage lang aus. */
    fun snooze(context: Context, version: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_DISMISSED_VERSION, version)
            .putLong(KEY_DISMISSED_AT, System.currentTimeMillis())
            .apply()
    }

    fun isSnoozed(context: Context, version: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DISMISSED_VERSION, null) == version &&
            System.currentTimeMillis() - prefs.getLong(KEY_DISMISSED_AT, 0) < SNOOZE_MS
    }

    /** Öffnet den Download im Browser; danach fragt Android, ob die APK installiert werden soll. */
    fun open(context: Context, info: UpdateInfo) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Installierte Version, z. B. "0.1.4". */
    fun currentVersion(context: Context): String? = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    } catch (e: Exception) {
        null
    }

    private fun download(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "GYTG-App")
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseReleases(json: String): List<Release> {
        val array = JSONArray(json)
        return (0 until array.length()).mapNotNull { i ->
            val r = array.getJSONObject(i)
            if (r.optBoolean("draft")) return@mapNotNull null
            val assets = r.optJSONArray("assets")
            val apk = assets?.let { a ->
                (0 until a.length()).map { a.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk") }
                    ?.optString("browser_download_url")
            }
            Release(r.getString("tag_name"), apk, r.optString("html_url"))
        }
    }
}
