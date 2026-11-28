package com.veyra.vpn.data.vpn

import android.content.Context
import com.veyra.vpn.domain.model.SecretRedactor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * App-private persistent log for VPN failures: `filesDir/logs/errors.log`.
 * Exists so a failure can be diagnosed after the fact even when the UI was closed.
 * Every line is redacted (no links, credentials or UUIDs). The file is capped.
 */
object ErrorFileLog {

    private const val MAX_BYTES = 64_000
    private const val KEEP_BYTES = 32_000
    private const val TAG = "VeyraVPN"

    fun append(context: Context, message: String) {
        runCatching {
            val file = file(context)
            file.parentFile?.mkdirs()
            trimIfNeeded(file)
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            file.appendText("$timestamp | ${SecretRedactor.redact(message)}\n")
        }
    }

    /** Reads the current log (used by diagnostics; callers must treat it as sensitive). */
    fun read(context: Context): String = runCatching {
        file(context).takeIf { it.exists() }?.readText() ?: ""
    }.getOrDefault("")

    private fun trimIfNeeded(file: File) {
        if (file.length() <= MAX_BYTES) return
        val text = file.readText()
        file.writeText(text.substring(text.length - KEEP_BYTES))
    }

    private fun file(context: Context): File =
        File(context.applicationContext.filesDir, "logs/errors.log")

    /** Redacted single-line form for logcat so raw secrets never reach the system log. */
    fun logcat(message: String, error: Throwable? = null) {
        android.util.Log.e(TAG, SecretRedactor.redact(message))
        if (error != null) {
            val stack = android.util.Log.getStackTraceString(error)
            android.util.Log.e(TAG, SecretRedactor.redact(stack))
        }
    }
}
