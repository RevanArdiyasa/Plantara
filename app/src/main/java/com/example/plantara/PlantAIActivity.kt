
package com.example.plantara

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale

class PlantAIActivity : AppCompatActivity() {

    companion object {

        private const val MODEL_NAME = "plantai_multi.tflite"
        private const val LABEL_NAME = "labels.txt"

        // Ambang sementara, belum dikalibrasi.
        private const val SKOR_MINIMUM = 0.70f

        private const val MAKSIMAL_UKURAN_FOTO = 1280
    }

    // ==========================================
    // KOMPONEN TAMPILAN
    // ==========================================

    private lateinit var imgPreview: ImageView
    private lateinit var layoutPlaceholder: LinearLayout
    private lateinit var layoutHasil: LinearLayout

    private lateinit var btnCamera: Button
    private lateinit var btnGallery: Button
    private lateinit var btnAnalisis: Button

    private lateinit var progressAI: ProgressBar

    private lateinit var tvInfoAI: TextView
    private lateinit var tvDiagnosis: TextView
    private lateinit var tvConfidence: TextView
    private lateinit var tvRekomendasi: TextView

    // ==========================================
    // DATA DAN STATUS
    // ==========================================

    private var selectedBitmap: Bitmap? = null

    private var pendingCameraUri: Uri? = null

    private var modelTersedia = false
    private var sedangMemproses = false
    private var sedangMembukaFoto = false

    private var generasiFoto = 0

    // ==========================================
    // CAMERA LAUNCHER
    // ==========================================

    private val cameraLauncher =
        registerForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { berhasil ->

            val uri = pendingCameraUri

            pendingCameraUri = null

            if (berhasil && uri != null) {

                tampilkanFoto(uri)

            } else {

                toast("Pengambilan foto dibatalkan")
            }
        }

    // ==========================================
    // GALLERY LAUNCHER
    // ==========================================

    private val galleryLauncher =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->

            if (uri != null) {

                tampilkanFoto(uri)
            }
        }

    // ==========================================
    // ON CREATE
    // ==========================================

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_plant_ai)

        pendingCameraUri = savedInstanceState
            ?.getString("kamera_uri")
            ?.let { Uri.parse(it) }

        initViews()
        setupButtons()
        periksaModelAI()
    }

    // ==========================================
    // INISIALISASI VIEW
    // ==========================================

    private fun initViews() {

        imgPreview = findViewById(
            R.id.imgPreview
        )

        layoutPlaceholder = findViewById(
            R.id.layoutPlaceholder
        )

        layoutHasil = findViewById(
            R.id.layoutHasil
        )

        btnCamera = findViewById(
            R.id.btnCamera
        )

        btnGallery = findViewById(
            R.id.btnGallery
        )

        btnAnalisis = findViewById(
            R.id.btnAnalisis
        )

        progressAI = findViewById(
            R.id.progressAI
        )

        tvInfoAI = findViewById(
            R.id.tvInfoAI
        )

        tvDiagnosis = findViewById(
            R.id.tvDiagnosis
        )

        tvConfidence = findViewById(
            R.id.tvConfidence
        )

        tvRekomendasi = findViewById(
            R.id.tvRekomendasi
        )

        btnAnalisis.isEnabled = false

        progressAI.visibility = View.GONE

        layoutHasil.visibility = View.GONE

        layoutPlaceholder.visibility = View.VISIBLE
    }

    // ==========================================
    // SETUP BUTTON
    // ==========================================

    private fun setupButtons() {

        // TOMBOL KEMBALI

        findViewById<TextView>(
            R.id.btnBack
        ).setOnClickListener {

            finish()
        }

        // TOMBOL KAMERA

        btnCamera.setOnClickListener {

            if (sedangMemproses || sedangMembukaFoto) {
                return@setOnClickListener
            }

            try {

                val uri: Uri = buatUriFotoKamera()

                pendingCameraUri = uri

                cameraLauncher.launch(uri)

            } catch (e: Exception) {

                toast(
                    "Kamera gagal dibuka: ${e.message}"
                )
            }
        }

        // TOMBOL GALERI

        btnGallery.setOnClickListener {

            if (sedangMemproses || sedangMembukaFoto) {
                return@setOnClickListener
            }

            try {

                galleryLauncher.launch(
                    arrayOf("image/*")
                )

            } catch (e: Exception) {

                toast(
                    "Galeri gagal dibuka: ${e.message}"
                )
            }
        }

        // TOMBOL ANALISIS

        btnAnalisis.setOnClickListener {

            jalankanAnalisis()
        }
    }

    // ==========================================
    // PERIKSA MODEL AI
    // ==========================================

    private fun periksaModelAI() {

        modelTersedia = listOf(
            MODEL_NAME,
            LABEL_NAME
        ).all { namaFile ->

            try {

                assets.open(namaFile).use {
                    // Periksa apakah file dapat dibuka.
                }

                true

            } catch (_: Exception) {

                false
            }
        }

        btnAnalisis.isEnabled =
            modelTersedia && selectedBitmap != null

        tvInfoAI.text = if (modelTersedia) {

            "PlantAI siap digunakan. " +
                    "Ambil foto atau pilih foto tanaman " +
                    "untuk pemeriksaan awal."

        } else {

            "Model AI belum tersedia. " +
                    "Pastikan plantai_multi.tflite dan " +
                    "labels.txt sudah berada di folder assets."
        }
    }

    // ==========================================
    // MENYIMPAN URI KAMERA
    // ==========================================

    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        pendingCameraUri?.let { uri ->

            outState.putString(
                "kamera_uri",
                uri.toString()
            )
        }

        super.onSaveInstanceState(outState)
    }

    // ==========================================
    // MEMBUAT URI FOTO KAMERA
    // ==========================================

    private fun buatUriFotoKamera(): Uri {

        val folder = File(
            cacheDir,
            "plantai_images"
        )

        if (!folder.exists() && !folder.mkdirs()) {

            throw IllegalStateException(
                "Gagal membuat folder kamera"
            )
        }

        val file = File.createTempFile(
            "plantai_",
            ".jpg",
            folder
        )

        return FileProvider.getUriForFile(
            this,
            "$packageName.plantai.fileprovider",
            file
        )
    }

    // ==========================================
    // MENAMPILKAN FOTO
    // ==========================================

    private fun tampilkanFoto(uri: Uri) {

        if (sedangMemproses || sedangMembukaFoto) {
            return
        }

        generasiFoto++

        val versi = generasiFoto

        sedangMembukaFoto = true

        selectedBitmap = null

        btnCamera.isEnabled = false
        btnGallery.isEnabled = false
        btnAnalisis.isEnabled = false

        progressAI.visibility = View.VISIBLE

        layoutHasil.visibility = View.GONE

        imgPreview.setImageDrawable(null)

        layoutPlaceholder.visibility = View.VISIBLE

        tvInfoAI.text = "Sedang membuka foto..."

        Thread {

            try {

                val bitmap = bacaBitmap(uri)

                runOnUiThread {

                    if (
                        isFinishing ||
                        isDestroyed ||
                        versi != generasiFoto
                    ) {

                        bitmap.recycle()
                        return@runOnUiThread
                    }

                    selectedBitmap = bitmap

                    imgPreview.setImageBitmap(bitmap)

                    layoutPlaceholder.visibility = View.GONE

                    sedangMembukaFoto = false

                    progressAI.visibility = View.GONE

                    btnCamera.isEnabled = true
                    btnGallery.isEnabled = true

                    btnAnalisis.isEnabled = modelTersedia

                    btnAnalisis.text =
                        "ANALISIS DENGAN PLANTAI"

                    tvInfoAI.text = if (modelTersedia) {

                        "Foto berhasil dimuat. " +
                                "Tekan tombol Analisis untuk " +
                                "memeriksa kondisi tanaman."

                    } else {

                        "Foto berhasil dimuat, tetapi " +
                                "model AI belum tersedia."
                    }
                }

            } catch (e: Exception) {

                runOnUiThread {

                    if (
                        isFinishing ||
                        isDestroyed ||
                        versi != generasiFoto
                    ) {
                        return@runOnUiThread
                    }

                    sedangMembukaFoto = false

                    progressAI.visibility = View.GONE

                    btnCamera.isEnabled = true
                    btnGallery.isEnabled = true

                    btnAnalisis.isEnabled = false

                    layoutPlaceholder.visibility =
                        View.VISIBLE

                    tvInfoAI.text =
                        "Foto gagal dibaca. " +
                                "Silakan pilih foto lain " +
                                "atau ambil ulang melalui kamera."

                    toast(
                        "Gagal membaca foto: ${e.message}"
                    )
                }
            }

        }.start()
    }

    // ==========================================
    // MEMBUKA INPUT STREAM FOTO
    // ==========================================

    private fun bukaInputFoto(
        uri: Uri
    ): java.io.InputStream {

        // Cara pertama: membaca melalui ContentResolver.

        try {

            val stream = contentResolver
                .openInputStream(uri)

            if (stream != null) {
                return stream
            }

        } catch (_: Exception) {
            // Coba metode berikutnya.
        }

        // Cara kedua: membaca melalui FileDescriptor.

        val descriptor = contentResolver
            .openFileDescriptor(uri, "r")
            ?: throw IllegalStateException(
                "Foto tidak dapat diakses. " +
                        "Silakan pilih atau ambil ulang foto."
            )

        return ParcelFileDescriptor.AutoCloseInputStream(
            descriptor
        )
    }

    // ==========================================
    // MEMBACA BITMAP
    // ==========================================

    private fun bacaBitmap(uri: Uri): Bitmap {

        // Membuat file sementara untuk memproses gambar.

        val folder = File(
            cacheDir,
            "plantai_temp"
        )

        if (!folder.exists() && !folder.mkdirs()) {

            throw IllegalStateException(
                "Gagal membuat folder sementara"
            )
        }

        val file = File.createTempFile(
            "foto_tanaman_",
            ".img",
            folder
        )

        try {

            // ==================================
            // SALIN FOTO KE FILE SEMENTARA
            // ==================================

            bukaInputFoto(uri).use { sumber ->

                file.outputStream().use { tujuan ->

                    sumber.copyTo(tujuan)
                }
            }

            if (!file.exists() || file.length() == 0L) {

                throw IllegalStateException(
                    "File foto kosong atau tidak ditemukan"
                )
            }

            // ==================================
            // MEMBACA UKURAN FOTO
            // ==================================

            val bounds = BitmapFactory.Options().apply {

                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(
                file.absolutePath,
                bounds
            )

            if (
                bounds.outWidth <= 0 ||
                bounds.outHeight <= 0
            ) {

                throw IllegalStateException(
                    "Format gambar tidak didukung"
                )
            }

            // ==================================
            // MENYESUAIKAN RESOLUSI
            // ==================================

            var sampleSize = 1

            while (
                maxOf(
                    bounds.outWidth / sampleSize,
                    bounds.outHeight / sampleSize
                ) > MAKSIMAL_UKURAN_FOTO
            ) {

                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply {

                inSampleSize = sampleSize

                inPreferredConfig =
                    Bitmap.Config.ARGB_8888
            }

            val bitmap = BitmapFactory.decodeFile(
                file.absolutePath,
                options
            ) ?: throw IllegalStateException(
                "Gagal memproses gambar"
            )

            // ==================================
            // MEMERIKSA ORIENTASI FOTO
            // ==================================

            val orientation = try {

                ExifInterface(
                    file.absolutePath
                ).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )

            } catch (_: Exception) {

                ExifInterface.ORIENTATION_NORMAL
            }

            val matrix = Matrix()

            when (orientation) {

                ExifInterface.ORIENTATION_ROTATE_90 -> {
                    matrix.postRotate(90f)
                }

                ExifInterface.ORIENTATION_ROTATE_180 -> {
                    matrix.postRotate(180f)
                }

                ExifInterface.ORIENTATION_ROTATE_270 -> {
                    matrix.postRotate(270f)
                }

                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                    matrix.postScale(-1f, 1f)
                }

                ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                    matrix.postScale(1f, -1f)
                }

                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }

                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
            }

            if (matrix.isIdentity) {

                return bitmap
            }

            val hasil = Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )

            if (hasil !== bitmap) {

                bitmap.recycle()
            }

            return hasil

        } finally {

            // Menghapus salinan foto sementara.
            file.delete()
        }
    }

    // ==========================================
    // MENJALANKAN MODEL AI
    // ==========================================

    private fun jalankanAnalisis() {

        if (sedangMemproses || sedangMembukaFoto) {
            return
        }

        if (!modelTersedia) {

            toast("Model PlantAI belum tersedia")
            return
        }

        val foto = selectedBitmap

        if (foto == null) {

            toast("Pilih foto tanaman terlebih dahulu")
            return
        }

        sedangMemproses = true

        btnCamera.isEnabled = false
        btnGallery.isEnabled = false
        btnAnalisis.isEnabled = false

        btnAnalisis.text = "MENGANALISIS..."

        progressAI.visibility = View.VISIBLE

        layoutHasil.visibility = View.GONE

        tvInfoAI.text =
            "PlantAI sedang menganalisis gambar..."

        Thread {

            var hasil: PlantDiseaseClassifier.Prediction? = null

            var error: String? = null

            try {

                PlantDiseaseClassifier(
                    applicationContext
                ).use { classifier ->

                    hasil = classifier.classify(foto)
                }

            } catch (e: Exception) {

                error = e.message
                    ?: "Terjadi kesalahan saat analisis"
            }

            runOnUiThread {

                if (isFinishing || isDestroyed) {
                    return@runOnUiThread
                }

                sedangMemproses = false

                progressAI.visibility = View.GONE

                btnCamera.isEnabled = true
                btnGallery.isEnabled = true
                btnAnalisis.isEnabled = true

                btnAnalisis.text = "ANALISIS ULANG"

                val prediksi = hasil

                if (prediksi != null) {

                    tampilkanHasil(prediksi)

                    tambahJumlahPindaian()

                } else {

                    layoutHasil.visibility = View.GONE

                    tvInfoAI.text =
                        "Analisis gagal. Periksa model " +
                                "AI dan coba kembali."

                    toast(
                        "Analisis gagal: $error"
                    )
                }
            }

        }.start()
    }

    // ==========================================
    // TERJEMAHAN NAMA TANAMAN
    // ==========================================

    private fun namaTanaman(
        kode: String
    ): String {

        return when (
            kode.lowercase(Locale.ROOT)
        ) {

            "apple" -> "Apel"

            "blueberry" -> "Blueberry"

            "cherry_(including_sour)" -> "Ceri"

            "corn_(maize)" -> "Jagung"

            "grape" -> "Anggur"

            "peach" -> "Persik"

            "pepper,_bell" -> "Paprika"

            "potato" -> "Kentang"

            "raspberry" -> "Raspberry"

            "soybean" -> "Kedelai"

            "squash" -> "Labu"

            "strawberry" -> "Stroberi"

            "tomato" -> "Tomat"

            else -> kode
                .replace("_", " ")
                .replace(",", "")
                .trim()
        }
    }

    // ==========================================
    // TERJEMAHAN PENYAKIT TANAMAN
    // ==========================================

    private fun namaKondisi(
        kode: String
    ): String {

        val kondisi = kode.lowercase(Locale.ROOT)

        return when {

            kondisi == "healthy" -> {
                "Sehat (prediksi model)"
            }

            kondisi.contains("apple_scab") -> {
                "Kudis daun apel"
            }

            kondisi.contains("cedar_apple_rust") -> {
                "Karat daun apel"
            }

            kondisi.contains("black_rot") -> {
                "Busuk hitam"
            }

            kondisi.contains("common_rust") -> {
                "Karat daun"
            }

            kondisi.contains("northern_leaf_blight") -> {
                "Hawar daun jagung"
            }

            kondisi.contains("gray_leaf_spot") -> {
                "Bercak daun abu-abu"
            }

            kondisi.contains("cercospora") -> {
                "Bercak daun Cercospora"
            }

            kondisi.contains("bacterial_spot") -> {
                "Bercak bakteri"
            }

            kondisi.contains("early_blight") -> {
                "Hawar awal"
            }

            kondisi.contains("late_blight") -> {
                "Hawar akhir"
            }

            kondisi.contains("powdery_mildew") -> {
                "Embun tepung"
            }

            kondisi.contains("leaf_mold") -> {
                "Kapang daun"
            }

            kondisi.contains("leaf_scorch") -> {
                "Leaf scorch / kerusakan daun"
            }

            kondisi.contains("leaf_blight") -> {
                "Hawar daun"
            }

            kondisi.contains("spider_mites") -> {
                "Gangguan tungau"
            }

            kondisi.contains("target_spot") -> {
                "Bercak target"
            }

            kondisi.contains("septoria_leaf_spot") -> {
                "Bercak daun Septoria"
            }

            kondisi.contains("tomato_mosaic_virus") -> {
                "Virus mosaik tomat"
            }

            kondisi.contains("yellow_leaf_curl_virus") -> {
                "Virus keriting daun kuning"
            }

            kondisi.contains("esca") -> {
                "Esca / black measles"
            }

            else -> kode
                .replace("_", " ")
                .replace("  ", " ")
                .trim()
        }
    }

    // ==========================================
    // MENAMPILKAN HASIL ANALISIS
    // ==========================================

    private fun tampilkanHasil(
        hasil: PlantDiseaseClassifier.Prediction
    ) {

        // Format label dataset:
        // Tomato___Early_blight

        val bagian = hasil.label.split(
            "___",
            limit = 2
        )

        val kodeTanaman = bagian
            .firstOrNull()
            .orEmpty()

        val kodeKondisi = bagian.getOrNull(1)
            ?: "unknown"

        val tanaman = namaTanaman(kodeTanaman)

        val kondisi = namaKondisi(kodeKondisi)

        val skor = hasil.score

        val skorRendah = skor < SKOR_MINIMUM

        val prediksiSehat = kodeKondisi.equals(
            "healthy",
            ignoreCase = true
        )

        // ==================================
        // DIAGNOSIS
        // ==================================

        tvDiagnosis.text = if (skorRendah) {

            "Hasil belum meyakinkan\n\n" +
                    "Prediksi tanaman: $tanaman\n" +
                    "Prediksi kondisi: $kondisi"

        } else {

            "Perkiraan tanaman: $tanaman\n\n" +
                    "Perkiraan kondisi: $kondisi"
        }

        // ==================================
        // SKOR MODEL
        // ==================================

        tvConfidence.text = String.format(
            Locale("id", "ID"),
            "Skor prediksi: %.1f%% (belum terkalibrasi)",
            skor * 100f
        )

        // ==================================
        // REKOMENDASI
        // ==================================

        tvRekomendasi.text = when {

            skorRendah -> {

                "Hasil model belum meyakinkan.\n\n" +

                        "1. Ambil foto ulang dengan cahaya cukup.\n" +
                        "2. Fokuskan kamera pada daun.\n" +
                        "3. Hindari gambar buram.\n" +
                        "4. Pastikan tanaman termasuk jenis " +
                        "yang didukung model.\n" +
                        "5. Konsultasikan gejala dengan " +
                        "penyuluh atau ahli tanaman."
            }

            prediksiSehat -> {

                "Model memilih kelas tanaman sehat.\n\n" +

                        "1. Periksa kondisi daun lainnya.\n" +
                        "2. Amati perubahan warna daun.\n" +
                        "3. Pastikan penyiraman sesuai kebutuhan.\n" +
                        "4. Jaga pencahayaan dan kebersihan tanaman.\n" +
                        "5. Periksa lebih lanjut jika muncul gejala.\n\n" +

                        "Prediksi sehat bukan jaminan " +
                        "tanaman bebas dari semua penyakit."
            }

            else -> {

                "Model mendeteksi kemungkinan " +
                        "kondisi: $kondisi.\n\n" +

                        "1. Periksa gejala pada daun lainnya.\n" +
                        "2. Ambil foto dari beberapa sudut.\n" +
                        "3. Catat perkembangan gejala.\n" +
                        "4. Periksa kondisi lingkungan tanaman.\n" +
                        "5. Konsultasikan penanganan dengan " +
                        "penyuluh atau ahli tanaman.\n\n" +

                        "Jangan menggunakan pestisida " +
                        "hanya berdasarkan prediksi AI."
            }
        }

        // ==================================
        // INFORMASI MODEL
        // ==================================

        tvInfoAI.text =
            "Analisis selesai. Model PlantAI menggunakan " +
                    "38 kelas kondisi dari dataset PlantVillage. " +
                    "Tanaman di luar dataset dapat salah dikenali " +
                    "meskipun skornya tinggi. " +
                    "Hasil bukan diagnosis pasti."

        layoutHasil.visibility = View.VISIBLE
    }

    // ==========================================
    // MENYIMPAN JUMLAH PEMINDAIAN
    // ==========================================

    private fun tambahJumlahPindaian() {

        val preferences = getSharedPreferences(
            "plant_ai_data",
            MODE_PRIVATE
        )

        val jumlahSebelumnya = preferences.getInt(
            "jumlah_pindaian",
            0
        )

        preferences.edit()
            .putInt(
                "jumlah_pindaian",
                jumlahSebelumnya + 1
            )
            .apply()
    }

    // ==========================================
    // TOAST
    // ==========================================

    private fun toast(
        pesan: String
    ) {

        Toast.makeText(
            this,
            pesan,
            Toast.LENGTH_LONG
        ).show()
    }

    // ==========================================
    // ON DESTROY
    // ==========================================

    override fun onDestroy() {

        generasiFoto++

        super.onDestroy()
    }
}
