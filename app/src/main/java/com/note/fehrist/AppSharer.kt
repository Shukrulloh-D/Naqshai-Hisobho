package com.note.fehrist

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Sends the installed APK to another phone without internet (Bluetooth, Quick Share, messengers).
 *
 * The release bundle is built without splits (see `bundle {}` in app/build.gradle.kts), so the
 * installed base APK is complete: it carries resources for every screen density and language and
 * works the same on the receiving phone or tablet.
 */
object AppSharer {
    private const val APK_MIME = "application/vnd.android.package-archive"

    suspend fun share(context: Context, chooserTitle: String): Boolean {
        val uri = runCatching {
            withContext(Dispatchers.IO) {
                val source = File(context.applicationInfo.sourceDir)
                val dir = File(context.cacheDir, "share").apply {
                    mkdirs()
                    listFiles()?.forEach { it.delete() }
                }
                val target = File(dir, "Naqshai-Hisobho-${BuildConfig.VERSION_NAME}.apk")
                source.copyTo(target, overwrite = true)
                FileProvider.getUriForFile(context, "${context.packageName}.share", target)
            }
        }.getOrNull() ?: return false

        val send = Intent(Intent.ACTION_SEND)
            .setType(APK_MIME)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        val chooser = Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(chooser) }.isSuccess
    }
}
