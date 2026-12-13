package com.marzuki.movietv

import com.marzuki.movietv.BuildConfig

/**
 * Semua data profil / branding ada di sini.
 * Ganti nilai di object ini kalau mau dipakai untuk brand lain.
 */
object Brand {
    const val APP_NAME = "Marzuki TV"
    val APP_VERSION: String get() = BuildConfig.VERSION_NAME

    const val OWNER_NAME = "Tri Marzuki"
    const val OWNER_TAGLINE = "Jasa Buat Website, Aplikasi & Digital Branding"
    const val OWNER_PHOTO = "https://trimarzuki.my.id/images/tri-marzuki.webp"
    const val OWNER_SITE = "https://trimarzuki.my.id"
    const val OWNER_SITE_LABEL = "trimarzuki.my.id"

    const val WHATSAPP_NUMBER = "6282213028718"
    const val WHATSAPP_DISPLAY = "0822-1302-8718"

    val services = listOf(
        "Jasa pembuatan website & company profile",
        "Aplikasi Android / Android TV",
        "Toko online & integrasi pembayaran",
        "Digital branding, SEO & maintenance",
    )

    fun whatsappUrl(message: String = "Halo Tri Marzuki, saya pakai aplikasi Marzuki TV."): String {
        val encoded = java.net.URLEncoder.encode(message, "UTF-8")
        return "https://wa.me/$WHATSAPP_NUMBER?text=$encoded"
    }
}
