package com.example.plantara

data class OutputBarang(
    val id: Int,
    val tanggal: String,
    val pembeli: String,
    val nomorTelepon: String,
    val statusPembayaran: String,
    val barangId: Int,
    val namaBarang: String,
    val jumlah: Int,
    val satuan: String,
    val harga: Long,
    val total: Long
)