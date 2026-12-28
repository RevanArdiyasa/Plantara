package com.example.plantara

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var database: DatabaseHelper

    private lateinit var tvTransaksiHariIni: TextView
    private lateinit var tvPindaianPlantAI: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        // DATABASE
        database = DatabaseHelper(this)

        // RINGKASAN
        tvTransaksiHariIni =
            findViewById(R.id.tvTransaksiHariIni)

        tvPindaianPlantAI =
            findViewById(R.id.tvPindaianPlantAI)

        // CARD
        val cardKasir =
            findViewById<View>(R.id.cardKasir)

        val cardPlantAI =
            findViewById<View>(R.id.cardPlantAI)

        // BOTTOM NAVIGATION
        val navHome =
            findViewById<View>(R.id.navHome)

        val navKasir =
            findViewById<View>(R.id.navKasir)

        val navPlantAI =
            findViewById<View>(R.id.navPlantAI)

        val navProfile =
            findViewById<View>(R.id.navProfile)

        // CARD KASIR
        cardKasir.setOnClickListener {
            bukaKasir()
        }

        // CARD PLANT AI
        cardPlantAI.setOnClickListener {
            bukaPlantAI()
        }

        // HOME
        navHome.setOnClickListener {
            // Sudah di Home
        }

        // KASIR
        navKasir.setOnClickListener {
            bukaKasir()
        }

        // PLANT AI
        navPlantAI.setOnClickListener {
            bukaPlantAI()
        }

        // PROFILE
        navProfile.setOnClickListener {
            bukaProfile()
        }
    }

    override fun onResume() {
        super.onResume()

        updateDashboard()
    }

    private fun updateDashboard() {

        // TRANSAKSI HARI INI
        val jumlahTransaksi =
            database.getJumlahTransaksiHariIni()

        tvTransaksiHariIni.text =
            jumlahTransaksi.toString()

        // JUMLAH PINDAIAN PLANT AI
        val prefs =
            getSharedPreferences(
                "plant_ai_data",
                MODE_PRIVATE
            )

        val jumlahPindaian =
            prefs.getInt(
                "jumlah_pindaian",
                0
            )

        tvPindaianPlantAI.text =
            jumlahPindaian.toString()
    }

    private fun bukaKasir() {

        val intent =
            Intent(
                this,
                KasirActivity::class.java
            )

        startActivity(intent)
    }

    private fun bukaPlantAI() {

        val intent =
            Intent(
                this,
                PlantAIActivity::class.java
            )

        startActivity(intent)
    }

    private fun bukaProfile() {

        val intent =
            Intent(
                this,
                ProfileActivity::class.java
            )

        startActivity(intent)
    }
}