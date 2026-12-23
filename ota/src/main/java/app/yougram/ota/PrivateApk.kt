package app.yougram.ota

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Private Telegram documents never enter the public OTA state, notification or share link. */
class PrivateApk(context: Context, private val config: OtaConfig) {
    private val app = context.applicationContext
    private val verifier = ApkVerifier(app, config)
    private val installer = ApkInstaller(app, config)

    private fun target(owner: Long, code: Int): File {
        require(owner > 0 && code > config.versionCode)
        return File(app.cacheDir, "updates/private-$owner/beta-$code.apk")
    }

    private fun verify(file: File, code: Int, bytes: Long) {
        require(bytes in 1..300_000_000L)
        verifier.verify(file, UpdateInfo(code.toString(), "", "", bytes, versionCode = code))
        check(app.packageManager.getPackageArchiveInfo(file.path, 0)?.longVersionCode == code.toLong())
    }

    suspend fun stage(owner: Long, source: File, code: Int, bytes: Long) = withContext(Dispatchers.IO) {
        val dest = target(owner, code)
        require(source.length() == bytes && bytes in 1..300_000_000L)
        val dir = requireNotNull(dest.parentFile)
        dir.mkdirs()
        val tmp = File.createTempFile("beta-", ".apk", dir)
        try {
            source.copyTo(tmp, overwrite = true)
            verify(tmp, code, bytes)
            check(tmp.renameTo(dest))
            dir.listFiles()?.filter { it != dest && it.lastModified() < System.currentTimeMillis() - 86_400_000L }?.forEach { it.delete() }
        } finally { tmp.delete() }
    }

    suspend fun install(owner: Long, code: Int, bytes: Long, authorized: suspend () -> Boolean): Boolean {
        val file = target(owner, code)
        withContext(Dispatchers.IO) { verify(file, code, bytes) }
        check(authorized())
        return installer.install(file)
    }
}
