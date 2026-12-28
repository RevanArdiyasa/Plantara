
package com.example.plantara

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PlantDiseaseClassifier(
    context: Context
) : Closeable {

    data class Prediction(
        val label: String,
        val score: Float
    )

    companion object {
        private const val MODEL_NAME = "plantai_multi.tflite"
        private const val LABEL_NAME = "labels.txt"
        private const val IMAGE_SIZE = 224
        private const val CHANNELS = 3
    }

    private val labels: List<String>

    private val interpreter: Interpreter

    init {

        // Membaca 38 label tanaman dan penyakit
        labels = context.assets.open(LABEL_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { reader ->

                reader.readLines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }

        require(labels.isNotEmpty()) {
            "File labels.txt kosong"
        }

        // Membaca model AI yang sudah dilatih
        val modelBytes = context.assets.open(
            MODEL_NAME
        ).use {
            it.readBytes()
        }

        val modelBuffer = ByteBuffer.allocateDirect(
            modelBytes.size
        ).order(ByteOrder.nativeOrder())

        modelBuffer.put(modelBytes)
        modelBuffer.rewind()

        // Menjalankan model menggunakan LiteRT
        interpreter = Interpreter(
            modelBuffer,
            Interpreter.Options().setNumThreads(2)
        )

        val inputTensor = interpreter.getInputTensor(0)
        val outputTensor = interpreter.getOutputTensor(0)

        val inputShape = inputTensor.shape()
        val outputShape = outputTensor.shape()

        require(
            inputShape.contentEquals(
                intArrayOf(
                    1,
                    IMAGE_SIZE,
                    IMAGE_SIZE,
                    CHANNELS
                )
            )
        ) {
            "Ukuran input model tidak sesuai"
        }

        require(
            inputTensor.dataType() == DataType.FLOAT32
        ) {
            "Model harus menggunakan input FLOAT32"
        }

        require(
            outputShape.contentEquals(
                intArrayOf(1, labels.size)
            )
        ) {
            "Jumlah label tidak sesuai output model"
        }

        require(
            outputTensor.dataType() == DataType.FLOAT32
        ) {
            "Model harus menggunakan output FLOAT32"
        }
    }

    // ==========================================
    // ANALISIS FOTO
    // ==========================================

    fun classify(image: Bitmap): Prediction {

        // Mengubah gambar menjadi 224x224
        val resized = Bitmap.createScaledBitmap(
            image,
            IMAGE_SIZE,
            IMAGE_SIZE,
            true
        )

        val pixels = IntArray(
            IMAGE_SIZE * IMAGE_SIZE
        )

        resized.getPixels(
            pixels,
            0,
            IMAGE_SIZE,
            0,
            0,
            IMAGE_SIZE,
            IMAGE_SIZE
        )

        // Model Python sudah memiliki Rescaling.
        // Oleh karena itu gunakan RGB 0-255.
        val inputBuffer = ByteBuffer.allocateDirect(
            4 * IMAGE_SIZE * IMAGE_SIZE * CHANNELS
        ).order(ByteOrder.nativeOrder())

        for (pixel in pixels) {

            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF

            inputBuffer.putFloat(red.toFloat())
            inputBuffer.putFloat(green.toFloat())
            inputBuffer.putFloat(blue.toFloat())
        }

        inputBuffer.rewind()

        // Tempat menyimpan hasil probabilitas 38 kelas
        val output = Array(1) {
            FloatArray(labels.size)
        }

        // Jalankan inferensi model AI
        interpreter.run(
            inputBuffer,
            output
        )

        val scores = output[0]

        val indexTertinggi = scores.indices.maxByOrNull {
            scores[it]
        } ?: throw IllegalStateException(
            "Model tidak menghasilkan prediksi"
        )

        val labelTerpilih = labels[indexTertinggi]

        val skor = scores[indexTertinggi]

        return Prediction(
            label = labelTerpilih,
            score = skor.coerceIn(0f, 1f)
        )
    }

    // ==========================================
    // MENUTUP MODEL
    // ==========================================

    override fun close() {
        interpreter.close()
    }
}
