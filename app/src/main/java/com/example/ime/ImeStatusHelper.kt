package com.example.ime

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class ImeStatus(
    val isEnabled: Boolean,
    val isSelected: Boolean
)

object ImeStatusHelper {

    fun checkStatus(context: Context): ImeStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return ImeStatus(isEnabled = false, isSelected = false)

        val packageName = context.packageName
        val isEnabled = runCatching {
            imm.enabledInputMethodList.any { it.packageName == packageName }
        }.getOrDefault(false)

        val isSelectedByApi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                imm.currentInputMethodInfo?.packageName == packageName
            }.getOrNull()
        } else {
            null
        }

        val isSelected = isSelectedByApi ?: run {
            val currentDefault = try {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            } catch (_: SecurityException) {
                null
            }
            currentDefault?.startsWith("$packageName/") == true
        }

        return ImeStatus(isEnabled = isEnabled, isSelected = isSelected)
    }

    fun openInputMethodSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    fun showInputMethodPicker(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        runCatching {
            imm?.showInputMethodPicker()
        }
    }
}
