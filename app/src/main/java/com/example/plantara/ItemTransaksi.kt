package com.example.plantara

data class ItemTransaksi(

    val produk: Produk,

    val qty: Int

) {

    val subtotal: Int

        get() =
            produk.harga * qty
}