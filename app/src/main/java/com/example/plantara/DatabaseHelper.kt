
package com.example.plantara

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Database Plantara versi 5.
 *
 * Perubahan utama:
 * - Upgrade database tidak menghapus data.
 * - Barang yang mempunyai riwayat penjualan tidak dapat dihapus.
 * - Simpan, edit, dan hapus transaksi menggunakan transaksi SQLite.
 * - Mendukung pembayaran LUNAS dan HUTANG.
 */
class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    companion object {
        private const val DATABASE_NAME = "plantara.db"
        private const val DATABASE_VERSION = 5
        private const val TAG = "PlantaraDatabase"

        private const val TABEL_BARANG = "barang"
        private const val TABEL_OUTPUT = "output_barang"

        private const val STATUS_LUNAS = "LUNAS"
        private const val STATUS_HUTANG = "HUTANG"
    }

    // =====================================================
    // MEMBUAT DATABASE BARU
    // =====================================================

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS barang (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                tanggal TEXT NOT NULL,
                nama_barang TEXT NOT NULL,
                stok INTEGER NOT NULL,
                satuan TEXT NOT NULL,
                harga_jual INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS output_barang (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                tanggal TEXT NOT NULL,
                pembeli TEXT NOT NULL,
                nomor_telepon TEXT NOT NULL DEFAULT '',
                status_pembayaran TEXT NOT NULL DEFAULT 'LUNAS',
                barang_id INTEGER NOT NULL,
                nama_barang TEXT NOT NULL,
                jumlah INTEGER NOT NULL,
                satuan TEXT NOT NULL,
                harga INTEGER NOT NULL,
                total INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    // =====================================================
    // MIGRASI DATABASE TANPA MENGHAPUS DATA
    // =====================================================

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

        // Jangan gunakan DROP TABLE ketika upgrade.

        if (
            !tabelAda(db, TABEL_BARANG) ||
            !tabelAda(db, TABEL_OUTPUT)
        ) {

            throw SQLiteException(
                "Database versi $oldVersion memakai skema lama " +
                        "yang belum didukung migrasi otomatis. " +
                        "Data tidak dihapus."
            )
        }

        if (
            !kolomAda(
                db,
                TABEL_OUTPUT,
                "nomor_telepon"
            )
        ) {

            db.execSQL(
                "ALTER TABLE output_barang " +
                        "ADD COLUMN nomor_telepon " +
                        "TEXT NOT NULL DEFAULT ''"
            )
        }

        if (
            !kolomAda(
                db,
                TABEL_OUTPUT,
                "status_pembayaran"
            )
        ) {

            db.execSQL(
                "ALTER TABLE output_barang " +
                        "ADD COLUMN status_pembayaran " +
                        "TEXT NOT NULL DEFAULT 'LUNAS'"
            )
        }

        Log.i(
            TAG,
            "Migrasi database $oldVersion -> $newVersion berhasil"
        )
    }

    // =====================================================
    // CEK TABEL DAN KOLOM
    // =====================================================

    private fun tabelAda(
        db: SQLiteDatabase,
        nama: String
    ): Boolean {

        db.rawQuery(
            "SELECT name FROM sqlite_master " +
                    "WHERE type = 'table' AND name = ?",
            arrayOf(nama)
        ).use { cursor ->

            return cursor.moveToFirst()
        }
    }

    private fun kolomAda(
        db: SQLiteDatabase,
        tabel: String,
        kolom: String
    ): Boolean {

        db.rawQuery(
            "PRAGMA table_info($tabel)",
            null
        ).use { cursor ->

            val namaIndex =
                cursor.getColumnIndexOrThrow("name")

            while (cursor.moveToNext()) {

                if (
                    cursor.getString(namaIndex) == kolom
                ) {
                    return true
                }
            }
        }

        return false
    }

    // =====================================================
    // HELPER TRANSAKSI SQLITE
    // =====================================================

    private fun jalankanTransaksi(
        db: SQLiteDatabase,
        pekerjaan: () -> Boolean
    ): Boolean {

        db.beginTransaction()

        return try {

            val berhasil = pekerjaan()

            if (berhasil) {
                db.setTransactionSuccessful()
            }

            berhasil

        } catch (e: Exception) {

            Log.e(
                TAG,
                "Operasi database dibatalkan",
                e
            )

            false

        } finally {

            db.endTransaction()
        }
    }

    // =====================================================
    // INPUT BARANG
    // =====================================================

    fun tambahAtauUpdateBarang(
        tanggal: String,
        nama: String,
        jumlah: Int,
        satuan: String,
        hargaJual: Long
    ): Boolean {

        if (
            tanggal.isBlank() ||
            nama.isBlank() ||
            jumlah <= 0 ||
            satuan.isBlank() ||
            hargaJual < 0
        ) {
            return false
        }

        val db = writableDatabase

        return jalankanTransaksi(db) {

            val barangLama = db.rawQuery(
                """
                SELECT id, stok
                FROM barang
                WHERE LOWER(nama_barang) = LOWER(?)
                LIMIT 1
                """.trimIndent(),
                arrayOf(nama)
            ).use { cursor ->

                if (cursor.moveToFirst()) {

                    Pair(
                        cursor.getInt(0),
                        cursor.getInt(1)
                    )

                } else {
                    null
                }
            }

            if (barangLama == null) {

                val values = ContentValues().apply {

                    put("tanggal", tanggal)
                    put("nama_barang", nama)
                    put("stok", jumlah)
                    put("satuan", satuan)
                    put("harga_jual", hargaJual)
                }

                db.insert(
                    TABEL_BARANG,
                    null,
                    values
                ) != -1L

            } else {

                val stokBaru =
                    barangLama.second.toLong() + jumlah

                if (
                    stokBaru > Int.MAX_VALUE ||
                    stokBaru < 0
                ) {

                    false

                } else {

                    val values = ContentValues().apply {

                        put("tanggal", tanggal)
                        put("stok", stokBaru.toInt())
                        put("satuan", satuan)
                        put("harga_jual", hargaJual)
                    }

                    db.update(
                        TABEL_BARANG,
                        values,
                        "id = ?",
                        arrayOf(
                            barangLama.first.toString()
                        )
                    ) == 1
                }
            }
        }
    }

    // =====================================================
    // AMBIL SEMUA BARANG
    // =====================================================

    fun getSemuaBarang(): MutableList<Barang> {

        val daftar = mutableListOf<Barang>()

        readableDatabase.rawQuery(
            "SELECT * FROM barang ORDER BY nama_barang ASC",
            null
        ).use { cursor ->

            while (cursor.moveToNext()) {

                daftar.add(
                    bacaBarang(cursor)
                )
            }
        }

        return daftar
    }

    // =====================================================
    // AMBIL BARANG BERDASARKAN ID
    // =====================================================

    fun getBarangById(id: Int): Barang? {

        return getBarangByIdInternal(
            readableDatabase,
            id
        )
    }

    // =====================================================
    // EDIT BARANG
    // =====================================================

    fun updateBarang(
        id: Int,
        tanggal: String,
        nama: String,
        stok: Int,
        satuan: String,
        hargaJual: Long
    ): Boolean {

        if (
            id <= 0 ||
            tanggal.isBlank() ||
            nama.isBlank() ||
            stok < 0 ||
            satuan.isBlank() ||
            hargaJual < 0
        ) {
            return false
        }

        val values = ContentValues().apply {

            put("tanggal", tanggal)
            put("nama_barang", nama)
            put("stok", stok)
            put("satuan", satuan)
            put("harga_jual", hargaJual)
        }

        return writableDatabase.update(
            TABEL_BARANG,
            values,
            "id = ?",
            arrayOf(id.toString())
        ) == 1
    }

    // =====================================================
    // HAPUS BARANG
    // =====================================================

    fun hapusBarang(id: Int): Boolean {

        if (id <= 0) {
            return false
        }

        // Barang dengan riwayat transaksi
        // tidak boleh dihapus.

        return writableDatabase.delete(
            TABEL_BARANG,
            """
            id = ? AND NOT EXISTS (
                SELECT 1
                FROM output_barang
                WHERE output_barang.barang_id = barang.id
            )
            """.trimIndent(),
            arrayOf(id.toString())
        ) == 1
    }

    // =====================================================
    // SIMPAN OUTPUT / PENJUALAN
    // =====================================================

    fun simpanOutput(
        tanggal: String,
        pembeli: String,
        nomorTelepon: String,
        statusPembayaran: String,
        barangId: Int,
        jumlah: Int
    ): Boolean {

        if (
            tanggal.isBlank() ||
            pembeli.isBlank() ||
            jumlah <= 0 ||
            barangId <= 0 ||
            statusPembayaran !in listOf(
                STATUS_LUNAS,
                STATUS_HUTANG
            ) ||
            (
                    statusPembayaran == STATUS_HUTANG &&
                            nomorTelepon.isBlank()
                    )
        ) {
            return false
        }

        val db = writableDatabase

        return jalankanTransaksi(db) {

            val barang =
                getBarangByIdInternal(db, barangId)
                    ?: return@jalankanTransaksi false

            if (
                barang.stok < jumlah ||
                barang.hargaJual < 0
            ) {
                return@jalankanTransaksi false
            }

            val total = try {

                Math.multiplyExact(
                    barang.hargaJual,
                    jumlah.toLong()
                )

            } catch (_: ArithmeticException) {

                return@jalankanTransaksi false
            }

            val output = ContentValues().apply {

                put("tanggal", tanggal)
                put("pembeli", pembeli)
                put("nomor_telepon", nomorTelepon)
                put("status_pembayaran", statusPembayaran)
                put("barang_id", barang.id)
                put("nama_barang", barang.nama)
                put("jumlah", jumlah)
                put("satuan", barang.satuan)
                put("harga", barang.hargaJual)
                put("total", total)
            }

            if (
                db.insert(
                    TABEL_OUTPUT,
                    null,
                    output
                ) == -1L
            ) {
                return@jalankanTransaksi false
            }

            val stok = ContentValues().apply {

                put(
                    "stok",
                    barang.stok - jumlah
                )
            }

            db.update(
                TABEL_BARANG,
                stok,
                "id = ?",
                arrayOf(
                    barang.id.toString()
                )
            ) == 1
        }
    }

    // =====================================================
    // AMBIL SEMUA OUTPUT
    // =====================================================

    fun getSemuaOutput(): MutableList<OutputBarang> {

        val daftar = mutableListOf<OutputBarang>()

        readableDatabase.rawQuery(
            "SELECT * FROM output_barang ORDER BY id DESC",
            null
        ).use { cursor ->

            while (cursor.moveToNext()) {

                daftar.add(
                    bacaOutput(cursor)
                )
            }
        }

        return daftar
    }

    // =====================================================
    // AMBIL OUTPUT BERDASARKAN ID
    // =====================================================

    fun getOutputById(id: Int): OutputBarang? {

        return getOutputByIdInternal(
            readableDatabase,
            id
        )
    }

    // =====================================================
    // EDIT OUTPUT / PENJUALAN
    // =====================================================

    fun updateOutput(
        outputId: Int,
        tanggal: String,
        pembeli: String,
        nomorTelepon: String,
        statusPembayaran: String,
        barangBaruId: Int,
        jumlahBaru: Int
    ): Boolean {

        if (
            outputId <= 0 ||
            tanggal.isBlank() ||
            pembeli.isBlank() ||
            barangBaruId <= 0 ||
            jumlahBaru <= 0 ||
            statusPembayaran !in listOf(
                STATUS_LUNAS,
                STATUS_HUTANG
            ) ||
            (
                    statusPembayaran == STATUS_HUTANG &&
                            nomorTelepon.isBlank()
                    )
        ) {
            return false
        }

        val db = writableDatabase

        return jalankanTransaksi(db) {

            val outputLama =
                getOutputByIdInternal(
                    db,
                    outputId
                ) ?: return@jalankanTransaksi false

            val barangLama =
                getBarangByIdInternal(
                    db,
                    outputLama.barangId
                ) ?: return@jalankanTransaksi false

            // Kembalikan stok transaksi lama.

            val stokDipulihkan =
                barangLama.stok.toLong() +
                        outputLama.jumlah.toLong()

            if (
                stokDipulihkan > Int.MAX_VALUE ||
                stokDipulihkan < 0
            ) {
                return@jalankanTransaksi false
            }

            val valuesStokLama =
                ContentValues().apply {

                    put(
                        "stok",
                        stokDipulihkan.toInt()
                    )
                }

            if (
                db.update(
                    TABEL_BARANG,
                    valuesStokLama,
                    "id = ?",
                    arrayOf(
                        barangLama.id.toString()
                    )
                ) != 1
            ) {
                return@jalankanTransaksi false
            }

            // Ambil ulang barang baru.
            // Barang baru dapat sama dengan barang lama.

            val barangBaru =
                getBarangByIdInternal(
                    db,
                    barangBaruId
                ) ?: return@jalankanTransaksi false

            if (
                barangBaru.stok < jumlahBaru ||
                barangBaru.hargaJual < 0
            ) {
                return@jalankanTransaksi false
            }

            val total = try {

                Math.multiplyExact(
                    barangBaru.hargaJual,
                    jumlahBaru.toLong()
                )

            } catch (_: ArithmeticException) {

                return@jalankanTransaksi false
            }

            // Kurangi stok sesuai transaksi baru.

            val valuesStokBaru =
                ContentValues().apply {

                    put(
                        "stok",
                        barangBaru.stok - jumlahBaru
                    )
                }

            if (
                db.update(
                    TABEL_BARANG,
                    valuesStokBaru,
                    "id = ?",
                    arrayOf(
                        barangBaru.id.toString()
                    )
                ) != 1
            ) {
                return@jalankanTransaksi false
            }

            // Perbarui data penjualan.

            val values = ContentValues().apply {

                put("tanggal", tanggal)
                put("pembeli", pembeli)
                put("nomor_telepon", nomorTelepon)
                put("status_pembayaran", statusPembayaran)
                put("barang_id", barangBaru.id)
                put("nama_barang", barangBaru.nama)
                put("jumlah", jumlahBaru)
                put("satuan", barangBaru.satuan)
                put("harga", barangBaru.hargaJual)
                put("total", total)
            }

            db.update(
                TABEL_OUTPUT,
                values,
                "id = ?",
                arrayOf(
                    outputId.toString()
                )
            ) == 1
        }
    }

    // =====================================================
    // LUNASI HUTANG
    // =====================================================

    fun lunasiOutput(id: Int): Boolean {

        if (id <= 0) {
            return false
        }

        val values = ContentValues().apply {

            put(
                "status_pembayaran",
                STATUS_LUNAS
            )
        }

        return writableDatabase.update(
            TABEL_OUTPUT,
            values,
            "id = ? AND status_pembayaran = ?",
            arrayOf(
                id.toString(),
                STATUS_HUTANG
            )
        ) == 1
    }

    // =====================================================
    // HAPUS OUTPUT
    // =====================================================

    fun hapusOutput(outputId: Int): Boolean {

        if (outputId <= 0) {
            return false
        }

        val db = writableDatabase

        return jalankanTransaksi(db) {

            val output =
                getOutputByIdInternal(
                    db,
                    outputId
                ) ?: return@jalankanTransaksi false

            val barang =
                getBarangByIdInternal(
                    db,
                    output.barangId
                ) ?: return@jalankanTransaksi false

            val stokDipulihkan =
                barang.stok.toLong() +
                        output.jumlah.toLong()

            if (
                stokDipulihkan > Int.MAX_VALUE ||
                stokDipulihkan < 0
            ) {
                return@jalankanTransaksi false
            }

            val values = ContentValues().apply {

                put(
                    "stok",
                    stokDipulihkan.toInt()
                )
            }

            if (
                db.update(
                    TABEL_BARANG,
                    values,
                    "id = ?",
                    arrayOf(
                        barang.id.toString()
                    )
                ) != 1
            ) {
                return@jalankanTransaksi false
            }

            db.delete(
                TABEL_OUTPUT,
                "id = ?",
                arrayOf(
                    outputId.toString()
                )
            ) == 1
        }
    }

    // =====================================================
    // STATISTIK BARANG
    // =====================================================

    fun getTotalJenisBarang(): Int {

        return getIntQuery(
            "SELECT COUNT(*) FROM barang"
        )
    }

    fun getTotalStok(): Int {

        return getIntQuery(
            "SELECT COALESCE(SUM(stok), 0) FROM barang"
        )
    }

    fun getTotalNilaiStok(): Long {

        return getLongQuery(
            """
            SELECT COALESCE(
                SUM(stok * harga_jual),
                0
            )
            FROM barang
            """.trimIndent()
        )
    }

    // =====================================================
    // STATISTIK OUTPUT
    // =====================================================

    fun getTotalOutput(): Int {

        return getIntQuery(
            "SELECT COUNT(*) FROM output_barang"
        )
    }

    fun getTotalBarangKeluar(): Int {

        return getIntQuery(
            """
            SELECT COALESCE(
                SUM(jumlah),
                0
            )
            FROM output_barang
            """.trimIndent()
        )
    }

    // Semua transaksi termasuk hutang.

    fun getTotalPenjualan(): Long {

        return getLongQuery(
            """
            SELECT COALESCE(
                SUM(total),
                0
            )
            FROM output_barang
            """.trimIndent()
        )
    }

    // =====================================================
    // STATISTIK HUTANG
    // =====================================================

    fun getTotalHutang(): Long {

        return getLongQuery(
            """
            SELECT COALESCE(
                SUM(total),
                0
            )
            FROM output_barang
            WHERE status_pembayaran = 'HUTANG'
            """.trimIndent()
        )
    }

    fun getJumlahHutang(): Int {

        return getIntQuery(
            """
            SELECT COUNT(*)
            FROM output_barang
            WHERE status_pembayaran = 'HUTANG'
            """.trimIndent()
        )
    }

    // Total transaksi berstatus LUNAS.

    fun getTotalTerbayar(): Long {

        return getLongQuery(
            """
            SELECT COALESCE(
                SUM(total),
                0
            )
            FROM output_barang
            WHERE status_pembayaran = 'LUNAS'
            """.trimIndent()
        )
    }

    // =====================================================
    // STATISTIK HOME
    // =====================================================

    fun getJumlahTransaksiHariIni(): Int {

        val hariIni =
            SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.getDefault()
            ).format(Date())

        readableDatabase.rawQuery(
            """
            SELECT COUNT(*)
            FROM output_barang
            WHERE tanggal = ?
            """.trimIndent(),
            arrayOf(hariIni)
        ).use { cursor ->

            return if (cursor.moveToFirst()) {
                cursor.getInt(0)
            } else {
                0
            }
        }
    }

    // =====================================================
    // BACA BARANG DARI DATABASE
    // =====================================================

    private fun getBarangByIdInternal(
        db: SQLiteDatabase,
        id: Int
    ): Barang? {

        db.rawQuery(
            """
            SELECT *
            FROM barang
            WHERE id = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString())
        ).use { cursor ->

            return if (cursor.moveToFirst()) {

                bacaBarang(cursor)

            } else {

                null
            }
        }
    }

    private fun bacaBarang(
        cursor: Cursor
    ): Barang {

        return Barang(
            id = cursor.getInt(
                cursor.getColumnIndexOrThrow("id")
            ),

            tanggal = cursor.getString(
                cursor.getColumnIndexOrThrow("tanggal")
            ),

            nama = cursor.getString(
                cursor.getColumnIndexOrThrow("nama_barang")
            ),

            stok = cursor.getInt(
                cursor.getColumnIndexOrThrow("stok")
            ),

            satuan = cursor.getString(
                cursor.getColumnIndexOrThrow("satuan")
            ),

            hargaJual = cursor.getLong(
                cursor.getColumnIndexOrThrow("harga_jual")
            )
        )
    }

    // =====================================================
    // BACA OUTPUT DARI DATABASE
    // =====================================================

    private fun getOutputByIdInternal(
        db: SQLiteDatabase,
        id: Int
    ): OutputBarang? {

        db.rawQuery(
            """
            SELECT *
            FROM output_barang
            WHERE id = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id.toString())
        ).use { cursor ->

            return if (cursor.moveToFirst()) {

                bacaOutput(cursor)

            } else {

                null
            }
        }
    }

    private fun bacaOutput(
        cursor: Cursor
    ): OutputBarang {

        return OutputBarang(
            id = cursor.getInt(
                cursor.getColumnIndexOrThrow("id")
            ),

            tanggal = cursor.getString(
                cursor.getColumnIndexOrThrow("tanggal")
            ),

            pembeli = cursor.getString(
                cursor.getColumnIndexOrThrow("pembeli")
            ),

            nomorTelepon = cursor.getString(
                cursor.getColumnIndexOrThrow("nomor_telepon")
            ),

            statusPembayaran = cursor.getString(
                cursor.getColumnIndexOrThrow("status_pembayaran")
            ),

            barangId = cursor.getInt(
                cursor.getColumnIndexOrThrow("barang_id")
            ),

            namaBarang = cursor.getString(
                cursor.getColumnIndexOrThrow("nama_barang")
            ),

            jumlah = cursor.getInt(
                cursor.getColumnIndexOrThrow("jumlah")
            ),

            satuan = cursor.getString(
                cursor.getColumnIndexOrThrow("satuan")
            ),

            harga = cursor.getLong(
                cursor.getColumnIndexOrThrow("harga")
            ),

            total = cursor.getLong(
                cursor.getColumnIndexOrThrow("total")
            )
        )
    }

    // =====================================================
    // HELPER QUERY INTEGER
    // =====================================================

    private fun getIntQuery(
        sql: String
    ): Int {

        readableDatabase.rawQuery(
            sql,
            null
        ).use { cursor ->

            return if (cursor.moveToFirst()) {

                cursor.getInt(0)

            } else {

                0
            }
        }
    }

    // =====================================================
    // HELPER QUERY LONG
    // =====================================================

    private fun getLongQuery(
        sql: String
    ): Long {

        readableDatabase.rawQuery(
            sql,
            null
        ).use { cursor ->

            return if (cursor.moveToFirst()) {

                cursor.getLong(0)

            } else {

                0L
            }
        }
    }
}
