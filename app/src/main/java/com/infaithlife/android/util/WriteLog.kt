package com.infaithlife.android.util

import android.util.Log

private const val DEFAULT_TAG = "InFaith"

/** Skip frames from this file so the logged site is your call site, not the logger. */
private const val LOGGER_FILE = "WriteLog.kt"

private fun locateCaller(): String {
    for (element in Throwable().stackTrace) {
        if (element.fileName == LOGGER_FILE) continue
        if (element.className.startsWith("java.lang.Thread")) continue
        if (element.className.startsWith("dalvik.system")) continue
        if (element.className.startsWith("com.android.internal")) continue
        val file = element.fileName ?: "?"
        return "$file:${element.lineNumber}#${element.methodName}"
    }
    return "unknown"
}

private fun format(message: String): String = "[${locateCaller()}] $message"

/**
 * Error-level log with automatic **file:line#method** prefix. Type `writeLog` in the IDE to jump here.
 */
fun writeLog(
    message: String,
    throwable: Throwable? = null,
    tag: String = DEFAULT_TAG,
) {
    Log.e(tag, format(message), throwable)
}

/** Same as [writeLog] — explicit `E` suffix. */
fun writeLogE(
    message: String,
    throwable: Throwable? = null,
    tag: String = DEFAULT_TAG,
) {
    writeLog(message, throwable, tag)
}

fun writeLogW(
    message: String,
    throwable: Throwable? = null,
    tag: String = DEFAULT_TAG,
) {
    Log.w(tag, format(message), throwable)
}

fun writeLogI(
    message: String,
    throwable: Throwable? = null,
    tag: String = DEFAULT_TAG,
) {
    Log.i(tag, format(message), throwable)
}

fun writeLogD(
    message: String,
    throwable: Throwable? = null,
    tag: String = DEFAULT_TAG,
) {
    Log.d(tag, format(message), throwable)
}
