package com.nusaka.app.feature.auth

import com.nusaka.app.core.model.AuthException
import com.nusaka.app.core.model.AuthField

data class FormErrors(
    val fields: Map<AuthField, String> = emptyMap(),
    val form: String? = null,
    val attempt: Int = 0,
) {
    operator fun get(field: AuthField) = fields[field]
    fun clear(field: AuthField) = copy(fields = fields - field, form = null)
    fun set(field: AuthField, message: String?) = copy(fields = if (message == null) fields - field else fields + (field to message))
    val hasAny get() = fields.isNotEmpty()

    fun withServerError(t: Throwable): FormErrors {
        val field = (t as? AuthException)?.field
        val message = t.message ?: "Terjadi kesalahan"
        return if (field != null && field != AuthField.TOKEN) copy(fields = fields + (field to message), attempt = attempt + 1)
        else copy(form = message, attempt = attempt + 1)
    }
}
