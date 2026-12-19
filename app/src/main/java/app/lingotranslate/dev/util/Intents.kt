package app.lingotranslate.dev.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Small, exception-safe Intent helpers. All return false instead of crashing on unusual ROMs. */
object Intents {

    fun shareText(context: Context, text: String, chooserTitle: String): Boolean = runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }.isSuccess

    fun openUrl(context: Context, url: String): Boolean = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.isSuccess

    fun openAppSettings(context: Context): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess
}
