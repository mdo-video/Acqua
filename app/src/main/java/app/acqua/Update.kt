package app.acqua

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Update {
    fun latest(repo: String): Pair<Int, String>? {
        val c = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.connectTimeout = 10000
        c.readTimeout = 15000
        val j = try { JSONObject(c.inputStream.bufferedReader().use { it.readText() }) }
        finally { c.disconnect() }
        val n = j.getString("tag_name").substringAfterLast('.').toIntOrNull() ?: return null
        val a = j.getJSONArray("assets")
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            if (o.getString("name").endsWith(".apk")) return n to o.getString("browser_download_url")
        }
        return null
    }

    fun download(ctx: Context, url: String, onProgress: (Int) -> Unit): File {
        val f = File(ctx.cacheDir, "update.apk")
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        try {
        val total = c.contentLengthLong
        var done = 0L
        var last = -1
        c.inputStream.use { i ->
            f.outputStream().use { o ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = i.read(buf)
                    if (n < 0) break
                    o.write(buf, 0, n)
                    done += n
                    if (total > 0) {
                        val p = (done * 100 / total).toInt().coerceIn(0, 100)
                        if (p != last) { last = p; onProgress(p) }
                    }
                }
            }
        }
        check(done > 0 && (total <= 0 || done == total)) { "Download incompleto. Riprova." }
        return f
        } catch (e: Exception) {
            f.delete()
            throw e
        } finally { c.disconnect() }
    }

    @Suppress("DEPRECATION")
    fun cleanInstalledCache(ctx: Context) {
        val apk = File(ctx.cacheDir, "update.apk")
        if (!apk.isFile) return
        runCatching {
            val archive = ctx.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
            if (archive != null && archive.packageName == ctx.packageName &&
                archive.versionCode <= BuildConfig.VERSION_CODE) apk.delete()
        }
    }

    fun install(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fp", f)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
