package com.example.plantara

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {

    private lateinit var imgProfile: ImageView

    private lateinit var tvNama: TextView
    private lateinit var tvProfesi: TextView
    private lateinit var tvNamaDetail: TextView
    private lateinit var tvTelepon: TextView
    private lateinit var tvAlamat: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(
            R.layout.activity_profile
        )

        imgProfile =
            findViewById(
                R.id.imgProfile
            )

        tvNama =
            findViewById(
                R.id.tvNama
            )

        tvProfesi =
            findViewById(
                R.id.tvProfesi
            )

        tvNamaDetail =
            findViewById(
                R.id.tvNamaDetail
            )

        tvTelepon =
            findViewById(
                R.id.tvTelepon
            )

        tvAlamat =
            findViewById(
                R.id.tvAlamat
            )

        val btnEditProfile =
            findViewById<Button>(
                R.id.btnEditProfile
            )

        val navHome =
            findViewById<View>(
                R.id.navHome
            )

        val navKasir =
            findViewById<View>(
                R.id.navKasir
            )

        val navPlantAI =
            findViewById<View>(
                R.id.navPlantAI
            )

        btnEditProfile.setOnClickListener {

            val intent =
                Intent(
                    this,
                    EditProfileActivity::class.java
                )

            startActivity(intent)
        }

        navHome.setOnClickListener {

            val intent =
                Intent(
                    this,
                    MainActivity::class.java
                )

            intent.flags =
                Intent.FLAG_ACTIVITY_CLEAR_TOP

            startActivity(intent)

            finish()
        }

        navKasir.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    KasirActivity::class.java
                )
            )

            finish()
        }

        navPlantAI.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    PlantAIActivity::class.java
                )
            )

            finish()
        }
    }

    override fun onResume() {
        super.onResume()

        loadProfile()
    }

    private fun loadProfile() {

        val prefs =
            getSharedPreferences(
                "profile_data",
                MODE_PRIVATE
            )

        val nama =
            prefs.getString(
                "nama",
                "Petani Plantara"
            ) ?: "Petani Plantara"

        val profesi =
            prefs.getString(
                "profesi",
                "Petani Modern"
            ) ?: "Petani Modern"

        val telepon =
            prefs.getString(
                "telepon",
                "-"
            ) ?: "-"

        val alamat =
            prefs.getString(
                "alamat",
                "-"
            ) ?: "-"

        tvNama.text =
            nama

        tvNamaDetail.text =
            nama

        tvProfesi.text =
            profesi

        tvTelepon.text =
            if (telepon.isEmpty()) {
                "-"
            } else {
                telepon
            }

        tvAlamat.text =
            if (alamat.isEmpty()) {
                "-"
            } else {
                alamat
            }

        val uriString =
            prefs.getString(
                "foto",
                null
            )

        if (!uriString.isNullOrEmpty()) {

            try {

                imgProfile.setImageURI(
                    Uri.parse(uriString)
                )

            } catch (_: Exception) {

                imgProfile.setImageResource(
                    R.mipmap.ic_launcher
                )
            }

        } else {

            imgProfile.setImageResource(
                R.mipmap.ic_launcher
            )
        }
    }
}