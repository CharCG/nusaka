package com.nusaka.app.core.model

object AuthRules {
    private val username = Regex("^[a-zA-Z0-9_]{3,30}$")
    private val email = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")
    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 128
    const val OTP_LENGTH = 6

    fun usernameError(v: String): String? = when {
        v.isBlank() -> "Isi nama pengguna"
        v.trim().length < 3 -> "Minimal 3 karakter"
        v.trim().length > 30 -> "Maksimal 30 karakter"
        !username.matches(v.trim()) -> "Hanya huruf, angka, atau _ (tanpa spasi)"
        else -> null
    }

    fun emailError(v: String): String? = when {
        v.isBlank() -> "Isi email"
        !email.matches(v.trim()) -> "Format email belum benar, contoh: nama@email.com"
        else -> null
    }

    fun loginPasswordError(v: String): String? = if (v.isEmpty()) "Isi kata sandi" else null

    fun newPasswordError(v: String): String? = when {
        v.isEmpty() -> "Isi kata sandi"
        v.length < PASSWORD_MIN -> "Minimal $PASSWORD_MIN karakter"
        v.length > PASSWORD_MAX -> "Maksimal $PASSWORD_MAX karakter"
        else -> null
    }

    fun otpError(v: String): String? = when {
        v.isBlank() -> "Masukkan kode OTP 6 digit"
        v.length != OTP_LENGTH || !v.all(Char::isDigit) -> "Kode OTP harus 6 angka"
        else -> null
    }
}

enum class AuthField { USERNAME, EMAIL, PASSWORD, OTP, TOKEN }

class AuthException(message: String, val field: AuthField? = null) : Exception(message)
