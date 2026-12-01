package iecxiv.meshfabric.update

import android.content.Context
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest

data class ReleaseInfo(
    val tag: String,
    val versionCode: Int,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val sha256: String?
)

/** Optional, opt-in update checker. Never runs unless the user enables it or taps "Check now". */
object UpdateChecker {
    private const val API = "https://api.github.com/repos/iecxiv/meshfabric/releases/latest"
    private const val DOWNLOAD_PREFIX = "https://github.com/iecxiv/meshfabric/releases/download/"
    private val client = OkHttpClient()

    /** 1.5.1 -> 10501 (same scheme as versionCode in build.gradle.kts). */
    fun versionCodeOf(tag: String): Int? {
        val m = Regex("""^v?(\d+)\.(\d+)\.(\d+)""").find(tag) ?: return null
        val (a, b, c) = m.destructured
        return a.toInt() * 10000 + b.toInt() * 100 + c.toInt()
    }

    private fun get(url: String, json: Boolean = true): String {
        val builder = Request.Builder().url(url)
        if (json) builder.header("Accept", "application/vnd.github+json")
        return client.newCall(builder.build()).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            r.body?.string() ?: throw IOException("Empty body")
        }
    }

    /** Blocking: call from Dispatchers.IO. Returns the latest stable release, or null. */
    fun fetchLatest(): ReleaseInfo? {
        val o = JsonParser.parseString(get(API)).asJsonObject
        if (o["draft"].asBoolean || o["prerelease"].asBoolean) return null
        val tag = o["tag_name"].asString
        val code = versionCodeOf(tag) ?: return null
        val assets = o["assets"].asJsonArray.map { it.asJsonObject }
        val apk = assets.firstOrNull { it["name"].asString.endsWith(".apk") } ?: return null
        val apkName = apk["name"].asString
        val url = apk["browser_download_url"].asString
        if (!url.startsWith(DOWNLOAD_PREFIX)) return null
        val fromSums = assets.firstOrNull { it["name"].asString.startsWith("SHA256SUMS") }?.let { s ->
            runCatching { get(s["browser_download_url"].asString, json = false) }.getOrNull()
                ?.lineSequence()?.firstOrNull { it.contains(apkName) }
                ?.trim()?.substringBefore(' ')?.lowercase()
        }
        val fromDigest = apk["digest"]?.takeIf { !it.isJsonNull }?.asString?.removePrefix("sha256:")?.lowercase()
        val notes = o["body"]?.takeIf { !it.isJsonNull }?.asString.orEmpty()
        return ReleaseInfo(tag, code, notes, apkName, url, fromSums ?: fromDigest)
    }

    fun isNewer(release: ReleaseInfo, currentVersionCode: Int): Boolean = release.versionCode > currentVersionCode

    /** Downloads into cacheDir and verifies SHA-256. Deletes the file and throws on mismatch. */
    fun download(ctx: Context, release: ReleaseInfo, onProgress: (Float) -> Unit = {}): File {
        val expected = release.sha256 ?: throw IOException("Release does not publish a SHA-256")
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val out = File(dir, release.apkName)
        client.newCall(Request.Builder().url(release.apkUrl).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body ?: throw IOException("Empty body")
            val total = body.contentLength().coerceAtLeast(1)
            val md = MessageDigest.getInstance("SHA-256")
            var done = 0L
            body.byteStream().use { input ->
                out.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        md.update(buf, 0, n)
                        done += n
                        onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            val got = md.digest().joinToString("") { "%02x".format(it) }
            if (got != expected) {
                out.delete()
                throw IOException("SHA-256 mismatch")
            }
        }
        return out
    }
}
