package com.nusaka.app.core.network

import com.nusaka.app.core.model.AuthException
import com.nusaka.app.core.model.AuthField
import com.nusaka.app.core.model.InsufficientEnergyException

internal fun <T> Result<T>.mapAuthError(): Result<T> = recoverCatching { throw it.toAuthException() }

private fun Throwable.toAuthException(): Throwable {
    val m = message.orEmpty()
    val l = m.lowercase()
    return when {
        l.contains("invalid credentials") -> AuthException("Email atau kata sandi salah. Coba lagi.")
        l.contains("username already taken") -> AuthException("Nama pengguna ini sudah dipakai", AuthField.USERNAME)
        l.contains("email already registered") -> AuthException("Email ini sudah terdaftar. Coba masuk.", AuthField.EMAIL)
        l.contains("username or email already taken") -> AuthException("Nama pengguna atau email sudah dipakai")
        l.contains("invalid or expired otp") || l.contains("otp must be") -> AuthException("Kode OTP salah atau sudah kedaluwarsa. Coba lagi atau minta kode baru.", AuthField.OTP)
        l.contains("reset token") -> AuthException("Sesi atur ulang kata sandi sudah kedaluwarsa. Minta kode OTP baru.", AuthField.TOKEN)
        l.contains("too many requests") || l.contains("throttler") -> AuthException("Terlalu banyak percobaan. Tunggu 1 menit lalu coba lagi.")
        l.contains("refresh token") -> AuthException("Sesi berakhir. Silakan masuk lagi.")
        l.startsWith("username") -> AuthException("Nama pengguna 3–30 karakter: huruf, angka, atau _", AuthField.USERNAME)
        l.startsWith("email") -> AuthException("Format email belum benar", AuthField.EMAIL)
        l.startsWith("password") -> AuthException("Kata sandi minimal 8 karakter", AuthField.PASSWORD)
        l.startsWith("nickname") -> AuthException("Nama panggilan maksimal 50 karakter")
        else -> this
    }
}

internal fun <T> Result<T>.inIndonesian(): Result<T> = recoverCatching { e ->
    val m = e.message.orEmpty().lowercase()
    throw when {
        "insufficient energy" in m -> InsufficientEnergyException()
        "lesson locked" in m -> Exception("Pelajaran ini masih terkunci")
        "lesson not found" in m -> Exception("Pelajaran tidak ditemukan")
        "no exercises" in m -> Exception("Pelajaran ini belum punya latihan")
        "language not found" in m -> Exception("Bahasa ini belum tersedia")
        "daily reward already claimed" in m -> Exception("Hadiah hari ini sudah diambil. Kembali besok, ya!")
        "already ended" in m -> Exception("Pelajaran ini sudah selesai")
        "request conflict" in m -> Exception("Ada permintaan lain yang sedang diproses. Coba lagi, ya.")
        "insufficient gems" in m -> Exception("Permata tidak cukup")
        "story locked" in m -> Exception("Cerita masih terkunci")
        "story not found" in m -> Exception("Cerita tidak ditemukan")
        "no pages" in m -> Exception("Cerita ini belum punya halaman")
        "user stats not found" in m -> Exception("Data akunmu belum siap. Coba masuk lagi.")
        "too many requests" in m || "throttler" in m -> Exception("Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi.")
        "quest not completed" in m -> Exception("Misi ini belum selesai")
        "quest already claimed" in m -> Exception("Hadiah misi ini sudah diklaim")
        "quest not found" in m -> Exception("Misi tidak ditemukan. Tarik untuk memuat ulang.")
        "not purchasable" in m -> Exception("Item ini tidak bisa dibeli")
        "shop item not found" in m -> Exception("Item tidak ditemukan")
        else -> e
    }
}
