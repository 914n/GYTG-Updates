package app.gytg.core.update

/** Ein Release aus GYTG-Updates, z. B. Tag `vault-v0.1.3`. */
data class Release(val tag: String, val apkUrl: String?, val pageUrl: String)

/** Eine neuere Version, die installiert werden kann. */
data class UpdateInfo(val version: String, val downloadUrl: String)

/** Reine Logik ohne Android, damit sie sich testen lässt. */
object UpdateLogic {

    /** "0.1.2" → [0, 1, 2]; "1.4" → [1, 4, 0]; Zusätze wie "-debug" werden ignoriert. null bei Unsinn. */
    fun parseVersion(version: String): List<Int>? {
        val core = version.trim().removePrefix("v").substringBefore('-')
        val parts = core.split('.')
        if (parts.isEmpty() || parts.size > 3) return null
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return numbers + List(3 - numbers.size) { 0 }
    }

    /** true, wenn [candidate] neuer ist als [current]. */
    fun isNewer(candidate: String, current: String): Boolean {
        val a = parseVersion(candidate) ?: return false
        val b = parseVersion(current) ?: return false
        for (i in 0 until 3) {
            if (a[i] != b[i]) return a[i] > b[i]
        }
        return false
    }

    /** Die neueste Version von [app] unter [releases], wenn sie neuer ist als [currentVersion]. */
    fun newestFor(app: String, releases: List<Release>, currentVersion: String): UpdateInfo? {
        val prefix = "$app-v"
        val best = releases
            .filter { it.tag.startsWith(prefix) }
            .mapNotNull { r ->
                val v = r.tag.removePrefix(prefix)
                parseVersion(v)?.let { Triple(v, it, r) }
            }
            .maxWithOrNull { x, y ->
                (0 until 3).map { x.second[it].compareTo(y.second[it]) }.firstOrNull { it != 0 } ?: 0
            } ?: return null
        if (!isNewer(best.first, currentVersion)) return null
        return UpdateInfo(best.first, best.third.apkUrl ?: best.third.pageUrl)
    }
}
