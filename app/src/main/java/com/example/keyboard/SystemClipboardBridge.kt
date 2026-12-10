package com.example.keyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build

/**
 * Zero-permission bridge to Android's system ClipboardManager.
 * Automatically ignores sensitive/password clips on Android 13+ (API 33+).
 */
object SystemClipboardBridge {

    fun readCurrentPlainText(context: Context): String? {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
        return runCatching {
            if (!manager.hasPrimaryClip()) return null
            val description = manager.primaryClipDescription
            if (isSensitiveClip(description)) return null
            val clip = manager.primaryClip ?: return null
            if (clip.itemCount <= 0) return null
            val text = clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
            if (text.isNullOrEmpty()) null else text
        }.getOrNull()
    }

    fun writePlainText(context: Context, text: String) {
        if (text.isEmpty()) return
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
        runCatching {
            manager.setPrimaryClip(ClipData.newPlainText("Kboard", text))
        }
    }

    fun registerListener(
        context: Context,
        onClipChanged: (String) -> Unit
    ): (() -> Unit)? {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return null
        val listener = ClipboardManager.OnPrimaryClipChangedListener {
            val text = readCurrentPlainText(context)
            if (!text.isNullOrBlank()) {
                onClipChanged(text)
            }
        }
        return runCatching {
            manager.addPrimaryClipChangedListener(listener)
            val unregister: () -> Unit = {
                runCatching { manager.removePrimaryClipChangedListener(listener) }
            }
            unregister
        }.getOrNull()
    }

    private fun isSensitiveClip(description: ClipDescription?): Boolean {
        if (description == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val extras = description.extras
            if (extras != null && extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)) {
                return true
            }
        }
        return false
    }
}
