package com.note.fehrist

import android.content.Context
import android.content.Intent

/** Sends a link to the app's Google Play page through any messenger or other app. */
object AppSharer {
    fun playUrl(context: Context) = "https://play.google.com/store/apps/details?id=${context.packageName}"

    fun share(context: Context, chooserTitle: String, message: String): Boolean {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "$message\n${playUrl(context)}")
        val chooser = Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(chooser) }.isSuccess
    }
}
