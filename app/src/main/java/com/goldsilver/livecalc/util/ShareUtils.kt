package com.goldsilver.livecalc.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.goldsilver.livecalc.R

/**
 * Shared, crash-proof Android share & external-Activity launcher helpers.
 *
 * Ensures [Intent.FLAG_ACTIVITY_NEW_TASK] is always added when invoked from a non-Activity context
 * (such as [Context.createConfigurationContext] localized Compose wrappers or Application contexts),
 * and sets [ClipData] + [Intent.FLAG_GRANT_READ_URI_PERMISSION] on both the target [Intent] and
 * the chooser [Intent] for FileProvider URIs on Android 14–16 (API 34–36+).
 */
object ShareUtils {

    fun shareText(
        context: Context,
        text: String,
        title: String,
        subject: String? = null
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (!subject.isNullOrBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
        }
        launchShareChooser(context, sendIntent, title, hasUri = false)
    }

    fun shareImage(
        context: Context,
        imageUri: Uri?,
        text: String,
        title: String,
        mimeType: String = "image/png"
    ) {
        if (imageUri == null) {
            shareText(context, text, title)
            return
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, imageUri)
            if (text.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, text)
            }
            clipData = ClipData.newRawUri("", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchShareChooser(context, sendIntent, title, hasUri = true)
    }

    fun startActivitySafe(context: Context, intent: Intent): Boolean {
        val activity = findActivity(context)
        val launchIntent = if (activity == null && context !is Activity) {
            Intent(intent).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        } else {
            intent
        }
        return try {
            (activity ?: context).startActivity(launchIntent)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun launchShareChooser(
        context: Context,
        sendIntent: Intent,
        title: String,
        hasUri: Boolean
    ) {
        val activity = findActivity(context)
        val chooser = Intent.createChooser(sendIntent, title).apply {
            if (hasUri) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (activity == null && context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            (activity ?: context).startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            val message = runCatching { context.getString(R.string.no_app_available_to_share) }
                .getOrDefault("Unable to open share menu")
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    private tailrec fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }
}
