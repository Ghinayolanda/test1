package com.ghinachaniago0096.medbox.model

data class Obat(
    val id           : String = "",
    val userId       : String = "",
    val namaObat     : String = "",
    val kotakNo      : Int    = 1,
    val dosis        : String = "",
    val aturanMinum  : String = "",
    val frekuensi    : Int    = 1,
    val waktu1       : String = "07:00",
    val waktu2       : String = "12:00",
    val waktu3       : String = "18:00",
    val tanggal      : String = "",
    val status       : String = "pending",
    // ── TAMBAHAN: status per waktu minum ──
    val statusWaktu1 : String = "pending",
    val statusWaktu2 : String = "pending",
    val statusWaktu3 : String = "pending",
    // ── TAMBAHAN: Konfirmasi Manual User (Double Verification) ──
    val konfirmasi1  : String = "pending",
    val konfirmasi2  : String = "pending",
    val konfirmasi3  : String = "pending",
    val statusKonfirmasi : String = "pending"
) {
    constructor() : this(
        "", "", "", 1, "", "", 1,
        "07:00", "12:00", "18:00",
        "", "pending", "pending", "pending", "pending",
        "pending", "pending", "pending", "pending"
    )

    companion object {
        const val COLLECTION  = "obat"
        const val FIELD_USER  = "userId"
        const val FIELD_KOTAK = "kotakNo"
        const val FIELD_NAMA  = "namaObat"
    }
}