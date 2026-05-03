package com.infaithlife.android.util

import android.content.Context
import com.google.gson.JsonParser
import com.infaithlife.android.R
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

private data class ParsedApiError(val code: String?, val message: String?)

/**
 * Parses common API JSON error shapes, e.g.
 * `{"success":false,"error":{"code":"ALREADY_EXISTS","message":"…"}}`
 * or a top-level `message` string.
 */
private fun parseJsonApiError(raw: String): ParsedApiError? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
        val obj = JsonParser.parseString(trimmed).asJsonObject
        var code: String? = null
        var message: String? = null
        val errEl = obj.get("error")
        when {
            errEl?.isJsonObject == true -> {
                val o = errEl.asJsonObject
                code = o.get("code")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
                    ?.takeIf { it.isNotEmpty() }
                message = o.get("message")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: o.get("detail")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
                        ?.takeIf { it.isNotEmpty() }
            }
            errEl?.isJsonPrimitive == true && errEl.asJsonPrimitive.isString -> {
                message = errEl.asString.trim().takeIf { it.isNotEmpty() }
            }
        }
        if (message == null) {
            message = obj.get("message")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
                ?.takeIf { it.isNotEmpty() }
        }
        if (code == null) {
            val c = obj.get("code")?.takeIf { it.isJsonPrimitive && !it.isJsonNull }?.asString?.trim()
            if (!c.isNullOrEmpty()) code = c
        }
        ParsedApiError(code, message)
    }.getOrNull()
}

private fun HttpException.parsedErrorBody(): ParsedApiError? {
    val raw = response()?.errorBody()?.use { it.string() }.orEmpty()
    if (raw.isBlank()) return null
    return parseJsonApiError(raw)
}

private fun mapApiErrorCodeToMessage(context: Context, code: String): String? {
    return when (code.uppercase(Locale.US)) {
        "ALREADY_EXISTS" -> context.getString(R.string.api_error_already_exists)
        "DUPLICATE_NAME",
        "NAME_ALREADY_EXISTS",
        "COLLECTION_NAME_TAKEN",
        -> context.getString(R.string.profile_collection_name_duplicate)
        "NOT_FOUND", "NOT_FOUND_ERROR" -> context.getString(R.string.api_error_not_found)
        "UNAUTHORIZED", "NOT_AUTHENTICATED", "INVALID_TOKEN", "TOKEN_EXPIRED" ->
            context.getString(R.string.api_error_auth)
        "FORBIDDEN", "PERMISSION_DENIED" -> context.getString(R.string.api_error_forbidden)
        "VALIDATION_ERROR", "INVALID_ARGUMENT", "BAD_REQUEST" ->
            context.getString(R.string.api_error_validation)
        "CONFLICT" -> context.getString(R.string.api_error_conflict)
        else -> null
    }
}

private fun httpStatusUserMessage(context: Context, code: Int): String = when (code) {
    401 -> context.getString(R.string.api_error_auth)
    403 -> context.getString(R.string.api_error_forbidden)
    404 -> context.getString(R.string.api_error_not_found)
    408, 504 -> context.getString(R.string.api_error_timeout)
    429 -> context.getString(R.string.api_error_rate_limited)
    in 500..599 -> context.getString(R.string.api_error_server)
    else -> context.getString(R.string.api_error_generic)
}

private fun Throwable.findHttpException(): HttpException? {
    var t: Throwable? = this
    while (t != null) {
        if (t is HttpException) return t
        t = t.cause
    }
    return null
}

private fun looksLikeRawHttpLine(message: String): Boolean {
    val m = message.trim()
    if (!m.startsWith("HTTP", ignoreCase = true)) return false
    return m.length < 64 && m.contains(Regex("\\b\\d{3}\\b"))
}

/**
 * Backend often appends "contact support" without actionable contact; keep UX to one clear line.
 */
private fun userFacingParsedErrorMessage(context: Context, raw: String): String =
    if (raw.contains("deactiv", ignoreCase = true)) {
        context.getString(R.string.profile_delete_account_deactivated_message)
    } else {
        raw
    }

/**
 * Human-readable message for API/network failures shown in toasts and inline errors.
 * Prefers server `error.message` from JSON, then known `error.code` strings, then HTTP status.
 */
fun Throwable.userMessage(context: Context): String {
    findHttpException()?.let { http ->
        val parsed = http.parsedErrorBody()
        parsed?.message?.takeIf { it.isNotBlank() }?.let {
            return userFacingParsedErrorMessage(context, it)
        }
        parsed?.code?.let { mapApiErrorCodeToMessage(context, it) }?.let { return it }
        return httpStatusUserMessage(context, http.code())
    }

    if (this is UnknownHostException || this is SocketTimeoutException) {
        return context.getString(R.string.network_connectivity_warning_body)
    }
    if (this is IOException) {
        return context.getString(R.string.network_connectivity_warning_body)
    }

    val m = message?.takeIf { it.isNotBlank() } ?: localizedMessage?.takeIf { it.isNotBlank() }
    if (m.isNullOrBlank()) {
        return context.getString(R.string.api_error_generic)
    }
    if (looksLikeRawHttpLine(m)) {
        return context.getString(R.string.api_error_generic)
    }
    return m
}
