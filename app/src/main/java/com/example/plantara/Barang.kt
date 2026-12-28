package com.example.plantara

data class Barang(
    val id: Int,
    val tanggal: String,
    val nama: String,
    val stok: Int,
    val satuan: String,
    val hargaJual: Long
) {
    val totalNilai: Long
        get() = stok.toLong() * hargaJual
}