package ninja.doskey.app.levana.update

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

private const val GITHUB_OWNER = "dbrodie"
private const val GITHUB_REPO = "levana"
private const val GITHUB_RELEASES_URL =
    "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
const val GITHUB_RELEASES_PAGE =
    "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"

@Serializable
private data class GitHubRelease(@SerialName("tag_name") val tagName: String)

/** The outcome of one GitHub release check. */
sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val version: String) : UpdateCheckResult
    /** No answer from GitHub: offline, a server error or an unreadable reply. */
    data object Failed : UpdateCheckResult
}

/** The on-demand update check About runs; a fake stands in for it in tests. */
interface UpdateLookup {
    /** Whether this install checks GitHub for updates at all (see [UpdateChecker.appliesToThisInstall]). */
    fun appliesToThisInstall(): Boolean

    suspend fun check(): UpdateCheckResult
}

class UpdateChecker(private val context: Context) : UpdateLookup {

    private val json = Json { ignoreUnknownKeys = true }

    /** The package that installed this app, or null if none (e.g. `adb install`). */
    fun installerPackageName(): String? =
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName

    fun detectUpdateSource(): UpdateSource = UpdateSource.fromInstaller(installerPackageName())

    fun currentVersionName(): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
            ?: "0.0.0-dev"

    fun isDevBuild(): Boolean = currentVersionName().contains("-dev", ignoreCase = true)

    /**
     * Only a release build installed by hand checks GitHub: a store or other installer
     * updates the app itself, and a dev build has no release to compare with. The daily
     * background check and About's "Check for updates" share this rule.
     */
    override fun appliesToThisInstall(): Boolean =
        !isDevBuild() && detectUpdateSource() == UpdateSource.GitHubRelease

    override suspend fun check(): UpdateCheckResult {
        val latest = fetchLatestVersion() ?: return UpdateCheckResult.Failed
        return if (isNewerVersion(currentVersionName(), latest)) {
            UpdateCheckResult.Available(latest)
        } else {
            UpdateCheckResult.UpToDate
        }
    }

    /**
     * Fetches the latest release tag from GitHub, returning the version string with
     * any leading "v" stripped (e.g. "0.1.1"), or null on any network/parse error.
     */
    suspend fun fetchLatestVersion(): String? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(GITHUB_RELEASES_URL).openConnection() as HttpURLConnection
            conn.apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                val body = conn.inputStream.bufferedReader().readText()
                json.decodeFromString<GitHubRelease>(body).tagName.trimStart('v')
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    /**
     * Returns true if [candidate] is strictly newer than [current] by semver ordering.
     * Non-conforming version strings return false.
     */
    fun isNewerVersion(current: String, candidate: String): Boolean {
        val c = parseSemver(current) ?: return false
        val n = parseSemver(candidate) ?: return false
        if (n.first != c.first) return n.first > c.first
        if (n.second != c.second) return n.second > c.second
        return n.third > c.third
    }

    private fun parseSemver(version: String): Triple<Int, Int, Int>? {
        val parts = version.substringBefore('-').split('.')
        if (parts.size != 3) return null
        val (maj, min, pat) = parts.map { it.toIntOrNull() ?: return null }
        return Triple(maj, min, pat)
    }
}
