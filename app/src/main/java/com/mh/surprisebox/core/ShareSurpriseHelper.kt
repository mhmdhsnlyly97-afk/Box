package com.mh.surprisebox.core

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.mh.surprisebox.R
import com.mh.surprisebox.domain.model.SurpriseItem

object ShareSurpriseHelper {

    fun buildShareText(
        surprise: SurpriseItem,
        appSignature: String,
    ): String = buildString {
        appendLine(surprise.title.trim())
        appendLine()
        appendLine(surprise.content.trim())
        appendLine()
        append("✨ ")
        append(appSignature)
    }

    fun createSendIntent(
        surprise: SurpriseItem,
        appSignature: String,
    ): Intent {
        val shareText = buildShareText(surprise = surprise, appSignature = appSignature)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, surprise.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    }

    fun shareSurprise(
        context: Context,
        surprise: SurpriseItem,
    ): Boolean {
        val appSignature = context.getString(R.string.surprise_share_signature)
        val sendIntent = createSendIntent(surprise = surprise, appSignature = appSignature)

        val resolved = sendIntent.resolveActivity(context.packageManager) ?: return false
        if (resolved.packageName.isBlank()) return false

        val chooserTitle = context.getString(R.string.surprise_share_chooser_title)
        val chooserIntent = Intent.createChooser(sendIntent, chooserTitle).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        return try {
            context.startActivity(chooserIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
