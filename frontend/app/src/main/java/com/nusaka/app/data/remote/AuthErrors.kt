package com.nusaka.app.data.remote

import com.nusaka.app.domain.AuthException
import com.nusaka.app.domain.AuthField

internal fun <T> Result<T>.mapAuthError(): Result<T> = recoverCatching { throw it.toAuthException() }

private fun Throwable.toAuthException(): Throwable {
    val m = message.orEmpty()
    val l = m.lowercase()
    return when {
        l.contains("invalid credentials") -> AuthException("Email atau kata sandi salah. Coba lagi.")
        l.contains("username already taken") -> AuthException("Nama pengguna ini sudah dipakai", AuthField.USERNAME)
        l.contains("email already registered") -> AuthException("Email ini sudah terdaftar. Coba masuk.", AuthField.EMAIL)
        l.contains("username or email already taken") -> AuthException("Nama pengguna atau email sudah dipakai")
        l.contains("reset token") -> AuthException("Tautan ini sudah kedaluwarsa atau sudah dipakai. Minta tautan baru.", AuthField.TOKEN)
        l.contains("too many requests") || l.contains("throttler") -> AuthException("Terlalu banyak percobaan. Tunggu 1 menit lalu coba lagi.")
        l.contains("refresh token") -> AuthException("Sesi berakhir. Silakan masuk lagi.")
        l.startsWith("username") -> AuthException("Nama pengguna 3–30 karakter: huruf, angka, atau _", AuthField.USERNAME)
        l.startsWith("email") -> AuthException("Format email belum benar", AuthField.EMAIL)
        l.startsWith("password") -> AuthException("Kata sandi minimal 8 karakter", AuthField.PASSWORD)
        l.startsWith("nickname") -> AuthException("Nama panggilan maksimal 50 karakter")
        else -> this
    }
}
