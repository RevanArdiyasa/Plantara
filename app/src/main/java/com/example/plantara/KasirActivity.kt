
package com.example.plantara

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class KasirActivity : AppCompatActivity() {

    private lateinit var database: DatabaseHelper

    // TAB
    private lateinit var tabInputBarang: Button
    private lateinit var tabOutputBarang: Button
    private lateinit var tabDataBarang: Button
    private lateinit var tabDataOutput: Button

    // SECTION
    private lateinit var sectionInputBarang: LinearLayout
    private lateinit var sectionOutputBarang: LinearLayout
    private lateinit var sectionDataBarang: LinearLayout
    private lateinit var sectionDataOutput: LinearLayout

    // STATISTIK
    private lateinit var layoutStatistik: LinearLayout
    private lateinit var tvStatTitle1: TextView
    private lateinit var tvStatTitle2: TextView
    private lateinit var tvStatTitle3: TextView
    private lateinit var tvStatValue1: TextView
    private lateinit var tvStatValue2: TextView
    private lateinit var tvStatValue3: TextView

    // INPUT BARANG
    private lateinit var etTanggalInput: EditText
    private lateinit var etNamaBarang: EditText
    private lateinit var etJumlahStok: EditText
    private lateinit var etSatuan: EditText
    private lateinit var etHargaJual: EditText
    private lateinit var tvTotalNilaiInput: TextView

    // OUTPUT BARANG
    private lateinit var etTanggalOutput: EditText
    private lateinit var etNamaPembeli: EditText
    private lateinit var spStatusPembayaran: Spinner
    private lateinit var layoutNomorTelepon: LinearLayout
    private lateinit var etNomorTelepon: EditText
    private lateinit var spBarang: Spinner
    private lateinit var tvStokTersedia: TextView
    private lateinit var etJumlahKeluar: EditText
    private lateinit var tvTotalBayar: TextView

    // DATA
    private lateinit var containerDataBarang: LinearLayout
    private lateinit var containerDataOutput: LinearLayout

    private var daftarBarang = mutableListOf<Barang>()
    private var barangDipilih: Barang? = null

    // PRINT
    private var printWebView: WebView? = null

    companion object {
        private const val TAB_INPUT = 1
        private const val TAB_OUTPUT = 2
        private const val TAB_BARANG = 3
        private const val TAB_DATA_OUTPUT = 4
    }

    // =====================================================
    // ON CREATE
    // =====================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_kasir)

        database = DatabaseHelper(this)

        initViews()
        setupTanggal()
        setupTab()
        setupInputBarang()
        setupOutputBarang()
        setupStatusPembayaran()

        findViewById<TextView>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        refreshSemua()
        tampilkanTab(TAB_INPUT)
    }

    // =====================================================
    // INISIALISASI VIEW
    // =====================================================

    private fun initViews() {

        tabInputBarang = findViewById(R.id.tabInputBarang)
        tabOutputBarang = findViewById(R.id.tabOutputBarang)
        tabDataBarang = findViewById(R.id.tabDataBarang)
        tabDataOutput = findViewById(R.id.tabDataOutput)

        sectionInputBarang = findViewById(R.id.sectionInputBarang)
        sectionOutputBarang = findViewById(R.id.sectionOutputBarang)
        sectionDataBarang = findViewById(R.id.sectionDataBarang)
        sectionDataOutput = findViewById(R.id.sectionDataOutput)

        layoutStatistik = findViewById(R.id.layoutStatistik)

        tvStatTitle1 = findViewById(R.id.tvStatTitle1)
        tvStatTitle2 = findViewById(R.id.tvStatTitle2)
        tvStatTitle3 = findViewById(R.id.tvStatTitle3)

        tvStatValue1 = findViewById(R.id.tvStatValue1)
        tvStatValue2 = findViewById(R.id.tvStatValue2)
        tvStatValue3 = findViewById(R.id.tvStatValue3)

        etTanggalInput = findViewById(R.id.etTanggalInput)
        etNamaBarang = findViewById(R.id.etNamaBarang)
        etJumlahStok = findViewById(R.id.etJumlahStok)
        etSatuan = findViewById(R.id.etSatuan)
        etHargaJual = findViewById(R.id.etHargaJual)
        tvTotalNilaiInput = findViewById(R.id.tvTotalNilaiInput)

        etTanggalOutput = findViewById(R.id.etTanggalOutput)
        etNamaPembeli = findViewById(R.id.etNamaPembeli)
        spStatusPembayaran = findViewById(R.id.spStatusPembayaran)
        layoutNomorTelepon = findViewById(R.id.layoutNomorTelepon)
        etNomorTelepon = findViewById(R.id.etNomorTelepon)
        spBarang = findViewById(R.id.spBarang)
        tvStokTersedia = findViewById(R.id.tvStokTersedia)
        etJumlahKeluar = findViewById(R.id.etJumlahKeluar)
        tvTotalBayar = findViewById(R.id.tvTotalBayar)

        containerDataBarang = findViewById(R.id.containerDataBarang)
        containerDataOutput = findViewById(R.id.containerDataOutput)
    }

    // =====================================================
    // TANGGAL
    // =====================================================

    private fun tanggalHariIni(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())
    }

    private fun tanggalValid(tanggal: String): Boolean {

        if (!Regex("""\d{4}-\d{2}-\d{2}""")
                .matches(tanggal)) {
            return false
        }

        return try {
            val format = SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
            )
            format.isLenient = false
            format.parse(tanggal) != null
        } catch (_: Exception) {
            false
        }
    }

    private fun setupTanggal() {
        etTanggalInput.setText(tanggalHariIni())
        etTanggalOutput.setText(tanggalHariIni())
    }

    // =====================================================
    // TAB MENU
    // =====================================================

    private fun setupTab() {

        tabInputBarang.setOnClickListener {
            tampilkanTab(TAB_INPUT)
        }

        tabOutputBarang.setOnClickListener {
            tampilkanTab(TAB_OUTPUT)
        }

        tabDataBarang.setOnClickListener {
            tampilkanTab(TAB_BARANG)
        }

        tabDataOutput.setOnClickListener {
            tampilkanTab(TAB_DATA_OUTPUT)
        }
    }

    private fun tampilkanTab(tab: Int) {

        sectionInputBarang.visibility = View.GONE
        sectionOutputBarang.visibility = View.GONE
        sectionDataBarang.visibility = View.GONE
        sectionDataOutput.visibility = View.GONE
        layoutStatistik.visibility = View.GONE

        resetWarnaTab()

        when (tab) {

            TAB_INPUT -> {
                sectionInputBarang.visibility = View.VISIBLE
                aktifkanTab(tabInputBarang)
            }

            TAB_OUTPUT -> {
                sectionOutputBarang.visibility = View.VISIBLE
                aktifkanTab(tabOutputBarang)
                loadSpinnerBarang()
            }

            TAB_BARANG -> {
                sectionDataBarang.visibility = View.VISIBLE
                layoutStatistik.visibility = View.VISIBLE
                aktifkanTab(tabDataBarang)

                tampilkanStatistikBarang()
                tampilkanDataBarang()
            }

            TAB_DATA_OUTPUT -> {
                sectionDataOutput.visibility = View.VISIBLE
                layoutStatistik.visibility = View.VISIBLE
                aktifkanTab(tabDataOutput)

                tampilkanStatistikOutput()
                tampilkanDataOutput()
            }
        }
    }

    private fun resetWarnaTab() {

        val semuaTab = listOf(
            tabInputBarang,
            tabOutputBarang,
            tabDataBarang,
            tabDataOutput
        )

        semuaTab.forEach { tombol ->

            tombol.backgroundTintList =
                ColorStateList.valueOf(Color.WHITE)

            tombol.setTextColor(
                getColor(R.color.plantara_green)
            )
        }
    }

    private fun aktifkanTab(button: Button) {

        button.backgroundTintList =
            ColorStateList.valueOf(
                getColor(R.color.plantara_green)
            )

        button.setTextColor(Color.WHITE)
    }

    // =====================================================
    // INPUT BARANG
    // =====================================================

    private fun setupInputBarang() {

        etJumlahStok.addTextChangedListener(
            simpleTextWatcher {
                hitungTotalNilaiInput()
            }
        )

        etHargaJual.addTextChangedListener(
            simpleTextWatcher {
                hitungTotalNilaiInput()
            }
        )

        findViewById<Button>(R.id.btnSimpanBarang)
            .setOnClickListener {
                simpanBarang()
            }

        findViewById<Button>(R.id.btnResetBarang)
            .setOnClickListener {
                resetInputBarang()
            }
    }

    private fun hitungTotalNilaiInput() {

        val stok = etJumlahStok.text
            .toString().toIntOrNull() ?: 0

        val harga = etHargaJual.text
            .toString().toLongOrNull() ?: 0L

        val total = stok.toLong() * harga

        tvTotalNilaiInput.text = formatRupiah(total)
    }

    private fun simpanBarang() {

        val tanggal = etTanggalInput.text.toString().trim()
        val nama = etNamaBarang.text.toString().trim()
        val jumlah = etJumlahStok.text.toString().toIntOrNull()
        val satuan = etSatuan.text.toString().trim()
        val harga = etHargaJual.text.toString().toLongOrNull()

        if (!tanggalValid(tanggal)) {
            etTanggalInput.error = "Gunakan format yyyy-MM-dd"
            return
        }

        if (nama.isEmpty()) {
            etNamaBarang.error = "Nama barang wajib diisi"
            return
        }

        if (jumlah == null || jumlah <= 0) {
            etJumlahStok.error = "Jumlah stok tidak valid"
            return
        }

        if (satuan.isEmpty()) {
            etSatuan.error = "Satuan wajib diisi"
            return
        }

        if (harga == null || harga < 0) {
            etHargaJual.error = "Harga tidak valid"
            return
        }

        val berhasil = database.tambahAtauUpdateBarang(
            tanggal = tanggal,
            nama = nama,
            jumlah = jumlah,
            satuan = satuan,
            hargaJual = harga
        )

        if (berhasil) {

            toast("Barang berhasil disimpan")
            resetInputBarang()
            refreshSemua()
            tampilkanTab(TAB_BARANG)

        } else {

            toast("Gagal menyimpan barang")
        }
    }

    private fun resetInputBarang() {

        etTanggalInput.setText(tanggalHariIni())
        etNamaBarang.text.clear()
        etJumlahStok.text.clear()
        etSatuan.text.clear()
        etHargaJual.text.clear()

        tvTotalNilaiInput.text = formatRupiah(0L)
    }

    // =====================================================
    // STATUS PEMBAYARAN
    // =====================================================

    private fun setupStatusPembayaran() {

        val status = listOf("LUNAS", "HUTANG")

        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            status
        )

        adapter.setDropDownViewResource(
            R.layout.spinner_dropdown_item
        )

        spStatusPembayaran.adapter = adapter

        spStatusPembayaran.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    val hutang = status[position] == "HUTANG"

                    layoutNomorTelepon.visibility =
                        if (hutang) View.VISIBLE else View.GONE

                    if (!hutang) {
                        etNomorTelepon.text.clear()
                    }
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }
    }

    // =====================================================
    // OUTPUT BARANG
    // =====================================================

    private fun setupOutputBarang() {

        etJumlahKeluar.addTextChangedListener(
            simpleTextWatcher {
                hitungTotalOutput()
            }
        )

        spBarang.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    barangDipilih =
                        daftarBarang.getOrNull(position)

                    updateStokTersedia()
                    hitungTotalOutput()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                    barangDipilih = null
                    updateStokTersedia()
                }
            }

        findViewById<Button>(R.id.btnSimpanOutput)
            .setOnClickListener {
                simpanOutput()
            }

        findViewById<Button>(R.id.btnResetOutput)
            .setOnClickListener {
                resetOutput()
            }
    }

    private fun loadSpinnerBarang() {

        val idSebelumnya = barangDipilih?.id

        daftarBarang = database.getSemuaBarang()

        if (daftarBarang.isEmpty()) {

            val adapter = ArrayAdapter(
                this,
                R.layout.spinner_item,
                listOf("Belum ada barang")
            )

            adapter.setDropDownViewResource(
                R.layout.spinner_dropdown_item
            )

            spBarang.adapter = adapter
            barangDipilih = null

            updateStokTersedia()
            hitungTotalOutput()
            return
        }

        val daftarNama = daftarBarang.map { barang ->
            "${barang.nama} - ${barang.stok} ${barang.satuan}"
        }

        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            daftarNama
        )

        adapter.setDropDownViewResource(
            R.layout.spinner_dropdown_item
        )

        spBarang.adapter = adapter

        val posisi = daftarBarang.indexOfFirst {
            it.id == idSebelumnya
        }

        val pilihan = if (posisi >= 0) posisi else 0

        spBarang.setSelection(pilihan)

        barangDipilih = daftarBarang[pilihan]

        updateStokTersedia()
        hitungTotalOutput()
    }

    private fun updateStokTersedia() {

        val barang = barangDipilih

        tvStokTersedia.text = if (barang != null) {
            "${barang.stok} ${barang.satuan}"
        } else {
            "Belum ada barang"
        }
    }

    private fun hitungTotalOutput() {

        val barang = barangDipilih

        val jumlah = etJumlahKeluar.text
            .toString().toIntOrNull() ?: 0

        val total = if (barang != null && jumlah > 0) {
            barang.hargaJual * jumlah.toLong()
        } else {
            0L
        }

        tvTotalBayar.text = formatRupiah(total)
    }

    private fun simpanOutput() {

        val barang = barangDipilih

        if (barang == null) {
            toast("Belum ada barang yang dipilih")
            return
        }

        val tanggal = etTanggalOutput.text.toString().trim()
        val pembeli = etNamaPembeli.text.toString().trim()
        val nomor = etNomorTelepon.text.toString().trim()
        val status = spStatusPembayaran.selectedItem
            ?.toString() ?: "LUNAS"

        val jumlah = etJumlahKeluar.text
            .toString().toIntOrNull()

        if (!tanggalValid(tanggal)) {
            etTanggalOutput.error = "Gunakan format yyyy-MM-dd"
            return
        }

        if (pembeli.isEmpty()) {
            etNamaPembeli.error = "Nama pembeli wajib diisi"
            return
        }

        if (status == "HUTANG" && !nomorTeleponValid(nomor)) {
            etNomorTelepon.error = "Masukkan nomor telepon yang valid"
            etNomorTelepon.requestFocus()
            return
        }

        if (jumlah == null || jumlah <= 0) {
            etJumlahKeluar.error = "Jumlah tidak valid"
            return
        }

        if (jumlah > barang.stok) {
            etJumlahKeluar.error = "Jumlah melebihi stok"
            return
        }

        val berhasil = database.simpanOutput(
            tanggal = tanggal,
            pembeli = pembeli,
            nomorTelepon = if (status == "HUTANG") nomor else "",
            statusPembayaran = status,
            barangId = barang.id,
            jumlah = jumlah
        )

        if (berhasil) {

            toast(
                if (status == "HUTANG") {
                    "Hutang berhasil dicatat"
                } else {
                    "Penjualan berhasil disimpan"
                }
            )

            resetOutput()
            refreshSemua()
            tampilkanTab(TAB_DATA_OUTPUT)

        } else {

            toast("Gagal menyimpan transaksi. Periksa stok.")
        }
    }

    private fun resetOutput() {

        etTanggalOutput.setText(tanggalHariIni())
        etNamaPembeli.text.clear()
        etNomorTelepon.text.clear()
        etJumlahKeluar.text.clear()

        spStatusPembayaran.setSelection(0)

        layoutNomorTelepon.visibility = View.GONE

        tvTotalBayar.text = formatRupiah(0L)

        loadSpinnerBarang()
    }

    private fun nomorTeleponValid(nomor: String): Boolean {

        val bersih = nomor.replace(
            Regex("[\\s()+-]"),
            ""
        )

        return bersih.length in 9..16 &&
                bersih.all { it.isDigit() }
    }

    // =====================================================
    // DATA BARANG
    // =====================================================

    private fun tampilkanDataBarang() {

        containerDataBarang.removeAllViews()

        val data = database.getSemuaBarang()

        if (data.isEmpty()) {

            tambahPesanKosong(
                containerDataBarang,
                "Belum ada data barang."
            )

            return
        }

        data.forEach { barang ->

            val view = LayoutInflater.from(this).inflate(
                R.layout.item_barang,
                containerDataBarang,
                false
            )

            view.findViewById<TextView>(
                R.id.tvItemNamaBarang
            ).text = barang.nama

            view.findViewById<TextView>(
                R.id.tvItemTanggalBarang
            ).text = "Tanggal: ${barang.tanggal}"

            view.findViewById<TextView>(
                R.id.tvItemStokBarang
            ).text = "Stok: ${barang.stok} ${barang.satuan}"

            view.findViewById<TextView>(
                R.id.tvItemHargaBarang
            ).text = "Harga: ${formatRupiah(barang.hargaJual)} / ${barang.satuan}"

            view.findViewById<TextView>(
                R.id.tvItemTotalBarang
            ).text = "Total Nilai: ${formatRupiah(barang.totalNilai)}"

            view.findViewById<Button>(
                R.id.btnEditBarang
            ).setOnClickListener {
                dialogEditBarang(barang)
            }

            view.findViewById<Button>(
                R.id.btnHapusBarang
            ).setOnClickListener {
                konfirmasiHapusBarang(barang)
            }

            containerDataBarang.addView(view)
        }
    }

    // =====================================================
    // DIALOG EDIT BARANG
    // =====================================================

    private fun dialogEditBarang(barang: Barang) {

        val layout = buatLayoutDialog()

        val etTanggal = tambahInput(
            layout,
            "Tanggal (yyyy-MM-dd)",
            barang.tanggal
        )

        val etNama = tambahInput(
            layout,
            "Nama Barang",
            barang.nama
        )

        val etStok = tambahInput(
            layout,
            "Stok",
            barang.stok.toString(),
            true
        )

        val etSatuanDialog = tambahInput(
            layout,
            "Satuan",
            barang.satuan
        )

        val etHarga = tambahInput(
            layout,
            "Harga Jual",
            barang.hargaJual.toString(),
            true
        )

        tampilkanDialogEdit(
            "Edit Barang",
            layout
        ) { dialog ->

            val tanggal = etTanggal.text.toString().trim()
            val nama = etNama.text.toString().trim()
            val stok = etStok.text.toString().toIntOrNull()
            val satuan = etSatuanDialog.text.toString().trim()
            val harga = etHarga.text.toString().toLongOrNull()

            if (!tanggalValid(tanggal)) {
                etTanggal.error = "Tanggal tidak valid"
                return@tampilkanDialogEdit
            }

            if (nama.isBlank()) {
                etNama.error = "Nama barang wajib diisi"
                return@tampilkanDialogEdit
            }

            if (stok == null || stok < 0) {
                etStok.error = "Stok tidak valid"
                return@tampilkanDialogEdit
            }

            if (satuan.isBlank()) {
                etSatuanDialog.error = "Satuan wajib diisi"
                return@tampilkanDialogEdit
            }

            if (harga == null || harga < 0) {
                etHarga.error = "Harga tidak valid"
                return@tampilkanDialogEdit
            }

            val berhasil = database.updateBarang(
                id = barang.id,
                tanggal = tanggal,
                nama = nama,
                stok = stok,
                satuan = satuan,
                hargaJual = harga
            )

            if (berhasil) {

                dialog.dismiss()

                toast("Barang berhasil diperbarui")

                refreshSemua()
                tampilkanTab(TAB_BARANG)

            } else {

                toast("Barang gagal diperbarui")
            }
        }
    }

    // =====================================================
    // HAPUS BARANG
    // =====================================================

    private fun konfirmasiHapusBarang(barang: Barang) {

        AlertDialog.Builder(this)
            .setTitle("Hapus Barang")
            .setMessage(
                "Hapus ${barang.nama}?\n\n" +
                        "Barang yang sudah memiliki riwayat transaksi " +
                        "tidak dapat dihapus agar data stok dan penjualan tetap aman."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->

                val berhasil = database.hapusBarang(barang.id)

                if (berhasil) {

                    toast("Barang berhasil dihapus")

                    refreshSemua()
                    tampilkanTab(TAB_BARANG)

                } else {

                    toast(
                        "Barang tidak dapat dihapus. " +
                                "Kemungkinan memiliki riwayat transaksi."
                    )
                }
            }
            .show()
    }

    // =====================================================
    // DATA OUTPUT
    // =====================================================

    private fun tampilkanDataOutput() {

        containerDataOutput.removeAllViews()

        val data = database.getSemuaOutput()

        if (data.isEmpty()) {

            tambahPesanKosong(
                containerDataOutput,
                "Belum ada data penjualan."
            )

            return
        }

        data.forEach { output ->

            val view = LayoutInflater.from(this).inflate(
                R.layout.item_output,
                containerDataOutput,
                false
            )

            val tvStatus = view.findViewById<TextView>(
                R.id.tvItemStatusPembayaran
            )

            val tvTelepon = view.findViewById<TextView>(
                R.id.tvItemOutputTelepon
            )

            val btnLunasi = view.findViewById<Button>(
                R.id.btnLunasiOutput
            )

            view.findViewById<TextView>(
                R.id.tvItemOutputBarang
            ).text = output.namaBarang

            view.findViewById<TextView>(
                R.id.tvItemOutputTanggal
            ).text = "Tanggal: ${output.tanggal}"

            view.findViewById<TextView>(
                R.id.tvItemOutputPembeli
            ).text = "Pembeli: ${output.pembeli}"

            view.findViewById<TextView>(
                R.id.tvItemOutputJumlah
            ).text = "Jumlah: ${output.jumlah} ${output.satuan}"

            view.findViewById<TextView>(
                R.id.tvItemOutputHarga
            ).text = "Harga: ${formatRupiah(output.harga)} / ${output.satuan}"

            view.findViewById<TextView>(
                R.id.tvItemOutputTotal
            ).text = "Total: ${formatRupiah(output.total)}"

            tvStatus.text = "Status: ${output.statusPembayaran}"

            if (output.statusPembayaran == "HUTANG") {

                tvStatus.setTextColor(
                    Color.rgb(198, 40, 40)
                )

                tvTelepon.visibility = View.VISIBLE
                tvTelepon.text = "Telepon: ${output.nomorTelepon}"

                btnLunasi.visibility = View.VISIBLE

                btnLunasi.setOnClickListener {
                    konfirmasiLunasiHutang(output)
                }

            } else {

                tvStatus.setTextColor(
                    getColor(R.color.plantara_green)
                )

                tvTelepon.visibility = View.GONE
                btnLunasi.visibility = View.GONE
            }

            view.findViewById<Button>(
                R.id.btnEditOutput
            ).setOnClickListener {
                dialogEditOutput(output)
            }

            view.findViewById<Button>(
                R.id.btnPrintOutput
            ).setOnClickListener {
                printOutput(output)
            }

            view.findViewById<Button>(
                R.id.btnHapusOutput
            ).setOnClickListener {
                konfirmasiHapusOutput(output)
            }

            containerDataOutput.addView(view)
        }
    }

    // =====================================================
    // LUNASI HUTANG
    // =====================================================

    private fun konfirmasiLunasiHutang(output: OutputBarang) {

        AlertDialog.Builder(this)
            .setTitle("Lunasi Hutang")
            .setMessage(
                "Pembeli: ${output.pembeli}\n" +
                        "Nomor Telepon: ${output.nomorTelepon}\n" +
                        "Barang: ${output.namaBarang}\n" +
                        "Total: ${formatRupiah(output.total)}\n\n" +
                        "Apakah hutang sudah dibayar penuh?"
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Sudah Lunas") { _, _ ->

                val berhasil = database.lunasiOutput(output.id)

                if (berhasil) {

                    toast("Hutang berhasil dilunasi")

                    refreshSemua()
                    tampilkanTab(TAB_DATA_OUTPUT)

                } else {

                    toast("Gagal memperbarui status hutang")
                }
            }
            .show()
    }

    // =====================================================
    // EDIT OUTPUT
    // =====================================================

    private fun dialogEditOutput(output: OutputBarang) {

        val barangList = database.getSemuaBarang()

        if (barangList.isEmpty()) {
            toast("Belum ada data barang")
            return
        }

        val layout = buatLayoutDialog()

        val etTanggal = tambahInput(
            layout,
            "Tanggal (yyyy-MM-dd)",
            output.tanggal
        )

        val etPembeli = tambahInput(
            layout,
            "Nama Pembeli",
            output.pembeli
        )

        tambahLabel(layout, "Status Pembayaran")

        val statusList = listOf("LUNAS", "HUTANG")
        val spinnerStatus = Spinner(this)

        val adapterStatus = ArrayAdapter(
            this,
            R.layout.spinner_item,
            statusList
        )

        adapterStatus.setDropDownViewResource(
            R.layout.spinner_dropdown_item
        )

        spinnerStatus.adapter = adapterStatus
        layout.addView(spinnerStatus)

        val etTelepon = tambahInput(
            layout,
            "Nomor Telepon",
            output.nomorTelepon
        )

        etTelepon.inputType = InputType.TYPE_CLASS_PHONE

        spinnerStatus.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    etTelepon.visibility =
                        if (position == 1) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }

        spinnerStatus.setSelection(
            if (output.statusPembayaran == "HUTANG") 1 else 0
        )

        tambahLabel(layout, "Pilih Barang")

        val spinnerBarang = Spinner(this)

        val namaBarang = barangList.map {
            "${it.nama} - ${it.stok} ${it.satuan}"
        }

        val adapterBarang = ArrayAdapter(
            this,
            R.layout.spinner_item,
            namaBarang
        )

        adapterBarang.setDropDownViewResource(
            R.layout.spinner_dropdown_item
        )

        spinnerBarang.adapter = adapterBarang
        layout.addView(spinnerBarang)

        val posisi = barangList.indexOfFirst {
            it.id == output.barangId
        }

        if (posisi >= 0) {
            spinnerBarang.setSelection(posisi)
        }

        val etJumlah = tambahInput(
            layout,
            "Jumlah Barang",
            output.jumlah.toString(),
            true
        )

        tampilkanDialogEdit(
            "Edit Penjualan",
            layout
        ) { dialog ->

            val tanggal = etTanggal.text.toString().trim()
            val pembeli = etPembeli.text.toString().trim()
            val status = spinnerStatus.selectedItem
                ?.toString() ?: "LUNAS"

            val nomor = etTelepon.text.toString().trim()
            val jumlah = etJumlah.text.toString().toIntOrNull()

            if (!tanggalValid(tanggal)) {
                etTanggal.error = "Tanggal tidak valid"
                return@tampilkanDialogEdit
            }

            if (pembeli.isBlank()) {
                etPembeli.error = "Nama pembeli wajib diisi"
                return@tampilkanDialogEdit
            }

            if (status == "HUTANG" && !nomorTeleponValid(nomor)) {
                etTelepon.error = "Nomor telepon tidak valid"
                toast("Isi nomor telepon untuk transaksi hutang")
                return@tampilkanDialogEdit
            }

            if (jumlah == null || jumlah <= 0) {
                etJumlah.error = "Jumlah tidak valid"
                return@tampilkanDialogEdit
            }

            val barang = barangList.getOrNull(
                spinnerBarang.selectedItemPosition
            )

            if (barang == null) {
                toast("Barang tidak ditemukan")
                return@tampilkanDialogEdit
            }

            val berhasil = database.updateOutput(
                outputId = output.id,
                tanggal = tanggal,
                pembeli = pembeli,
                nomorTelepon = if (status == "HUTANG") nomor else "",
                statusPembayaran = status,
                barangBaruId = barang.id,
                jumlahBaru = jumlah
            )

            if (berhasil) {

                dialog.dismiss()

                toast("Penjualan berhasil diperbarui")

                refreshSemua()
                tampilkanTab(TAB_DATA_OUTPUT)

            } else {

                toast("Gagal mengedit. Periksa stok barang.")
            }
        }
    }

    // =====================================================
    // HAPUS OUTPUT
    // =====================================================

    private fun konfirmasiHapusOutput(output: OutputBarang) {

        AlertDialog.Builder(this)
            .setTitle("Hapus Transaksi")
            .setMessage(
                "Pembeli: ${output.pembeli}\n" +
                        "Barang: ${output.namaBarang}\n" +
                        "Jumlah: ${output.jumlah} ${output.satuan}\n\n" +
                        "Stok akan dikembalikan jika transaksi dihapus."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->

                val berhasil = database.hapusOutput(output.id)

                if (berhasil) {

                    toast("Transaksi dihapus dan stok dikembalikan")

                    refreshSemua()
                    tampilkanTab(TAB_DATA_OUTPUT)

                } else {

                    toast("Gagal menghapus transaksi")
                }
            }
            .show()
    }

    // =====================================================
    // CETAK STRUK
    // =====================================================

    private fun printOutput(output: OutputBarang) {

        // Mencegah teks pembeli/barang dibaca sebagai HTML.
        fun aman(teks: String): String {
            return TextUtils.htmlEncode(teks)
        }

        val nomorTeleponHtml =
            if (output.statusPembayaran == "HUTANG") {
                """
                <tr>
                    <td>Telepon</td>
                    <td>${aman(output.nomorTelepon)}</td>
                </tr>
                """.trimIndent()
            } else {
                ""
            }

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <style>
                    body {
                        font-family: sans-serif;
                        color: #202020;
                        padding: 25px;
                    }

                    h1 {
                        color: #386641;
                        margin-bottom: 2px;
                    }

                    h2 {
                        font-size: 17px;
                        margin-top: 0;
                    }

                    table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-top: 20px;
                    }

                    td {
                        padding: 9px 4px;
                        border-bottom: 1px solid #dddddd;
                        font-size: 14px;
                    }

                    td:last-child {
                        text-align: right;
                    }

                    .total {
                        margin-top: 25px;
                        font-size: 22px;
                        font-weight: bold;
                        color: #386641;
                    }

                    .footer {
                        text-align: center;
                        margin-top: 35px;
                        font-size: 12px;
                    }
                </style>
            </head>

            <body>
                <h1>PLANTARA</h1>
                <h2>Kasir Pertanian</h2>

                <p>Struk Penjualan #${output.id}</p>

                <table>
                    <tr>
                        <td>Tanggal</td>
                        <td>${aman(output.tanggal)}</td>
                    </tr>

                    <tr>
                        <td>Pembeli</td>
                        <td>${aman(output.pembeli)}</td>
                    </tr>

                    <tr>
                        <td>Status Pembayaran</td>
                        <td>${aman(output.statusPembayaran)}</td>
                    </tr>

                    $nomorTeleponHtml

                    <tr>
                        <td>Barang</td>
                        <td>${aman(output.namaBarang)}</td>
                    </tr>

                    <tr>
                        <td>Jumlah</td>
                        <td>${output.jumlah} ${aman(output.satuan)}</td>
                    </tr>

                    <tr>
                        <td>Harga Satuan</td>
                        <td>${formatRupiah(output.harga)}</td>
                    </tr>
                </table>

                <p class="total">
                    Total: ${formatRupiah(output.total)}
                </p>

                <p class="footer">
                    Terima kasih telah berbelanja.
                </p>
            </body>
            </html>
        """.trimIndent()

        val webView = WebView(this)
        printWebView = webView

        var sudahMencetak = false

        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(
                view: WebView?,
                url: String?
            ) {

                if (sudahMencetak) return

                sudahMencetak = true

                val printManager = getSystemService(
                    Context.PRINT_SERVICE
                ) as PrintManager

                val namaDokumen = "Struk Plantara ${output.id}"

                val adapter =
                    webView.createPrintDocumentAdapter(namaDokumen)

                printManager.print(
                    namaDokumen,
                    adapter,
                    PrintAttributes.Builder().build()
                )
            }
        }

        webView.loadDataWithBaseURL(
            null,
            html,
            "text/html",
            "UTF-8",
            null
        )
    }

    // =====================================================
    // STATISTIK BARANG
    // =====================================================

    private fun tampilkanStatistikBarang() {

        tvStatTitle1.text = "Total Jenis Barang"
        tvStatTitle2.text = "Total Stok"
        tvStatTitle3.text = "Total Nilai Stok"

        tvStatValue1.text =
            database.getTotalJenisBarang().toString()

        tvStatValue2.text =
            database.getTotalStok().toString()

        tvStatValue3.text =
            formatRupiah(database.getTotalNilaiStok())
    }

    // =====================================================
    // STATISTIK PENJUALAN DAN HUTANG
    // =====================================================

    private fun tampilkanStatistikOutput() {

        // Semua transaksi, termasuk hutang.
        val totalPenjualan = database.getTotalPenjualan()

        // Nilai transaksi yang telah berstatus LUNAS.
        val sudahLunas = database.getTotalTerbayar()

        // Nilai transaksi yang masih berstatus HUTANG.
        val sisaHutang = database.getTotalHutang()

        tvStatTitle1.text = "Total Penjualan"
        tvStatTitle2.text = "Sudah Lunas"
        tvStatTitle3.text = "Hutang Belum Lunas"

        tvStatValue1.text = formatRupiah(totalPenjualan)
        tvStatValue2.text = formatRupiah(sudahLunas)
        tvStatValue3.text = formatRupiah(sisaHutang)
    }

    // =====================================================
    // REFRESH DATA
    // =====================================================

    private fun refreshSemua() {

        loadSpinnerBarang()
        tampilkanDataBarang()
        tampilkanDataOutput()
    }

    // =====================================================
    // FORMAT RUPIAH
    // =====================================================

    private fun formatRupiah(nilai: Long): String {

        val formatter = NumberFormat.getCurrencyInstance(
            Locale("id", "ID")
        )

        formatter.minimumFractionDigits = 0
        formatter.maximumFractionDigits = 0

        return formatter.format(nilai)
    }

    // =====================================================
    // TEXT WATCHER
    // =====================================================

    private fun simpleTextWatcher(
        aksi: () -> Unit
    ): TextWatcher {

        return object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                aksi()
            }

            override fun afterTextChanged(
                s: Editable?
            ) {
            }
        }
    }

    // =====================================================
    // HELPER FORM DIALOG
    // =====================================================

    private fun buatLayoutDialog(): LinearLayout {

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            val jarak = dp(20)

            setPadding(
                jarak,
                dp(10),
                jarak,
                dp(10)
            )
        }
    }

    private fun tambahLabel(
        layout: LinearLayout,
        tulisan: String
    ) {

        val label = TextView(this).apply {

            text = tulisan
            textSize = 13f

            setTextColor(Color.rgb(32, 32, 32))

            setPadding(
                0,
                dp(12),
                0,
                dp(5)
            )
        }

        layout.addView(label)
    }

    private fun tambahInput(
        layout: LinearLayout,
        label: String,
        isi: String,
        angka: Boolean = false
    ): EditText {

        tambahLabel(layout, label)

        val editText = EditText(this).apply {

            hint = label
            setText(isi)

            setTextColor(Color.rgb(32, 32, 32))
            setHintTextColor(Color.rgb(110, 110, 110))
            setBackgroundColor(Color.rgb(247, 250, 245))

            if (angka) {
                inputType = InputType.TYPE_CLASS_NUMBER
            } else {
                inputType = InputType.TYPE_CLASS_TEXT
            }

            setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(8)
            )
        }

        layout.addView(
            editText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
        )

        return editText
    }

    private fun tampilkanDialogEdit(
        judul: String,
        layout: LinearLayout,
        ketikaSimpan: (AlertDialog) -> Unit
    ) {

        val scrollView = ScrollView(this).apply {
            addView(layout)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(judul)
            .setView(scrollView)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                ketikaSimpan(dialog)
            }
        }

        dialog.show()
    }

    // =====================================================
    // HELPER UI
    // =====================================================

    private fun tambahPesanKosong(
        container: LinearLayout,
        pesan: String
    ) {

        val textView = TextView(this).apply {

            text = pesan
            textSize = 15f

            setTextColor(
                Color.rgb(90, 90, 90)
            )

            setPadding(
                dp(16),
                dp(24),
                dp(16),
                dp(24)
            )
        }

        container.addView(textView)
    }

    private fun dp(nilai: Int): Int {

        return (
                nilai * resources.displayMetrics.density
                ).toInt()
    }

    private fun toast(pesan: String) {

        Toast.makeText(
            this,
            pesan,
            Toast.LENGTH_LONG
        ).show()
    }
}
