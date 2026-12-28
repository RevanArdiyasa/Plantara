package com.example.plantara

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class EditProfileActivity : AppCompatActivity() {

    private lateinit var imgProfile: ImageView

    private lateinit var etNama: EditText
    private lateinit var etProfesi: EditText
    private lateinit var etTelepon: EditText
    private lateinit var etAlamat: EditText

    private var imageUri: Uri? = null

    private val pilihFoto =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->

            if (uri != null) {

                imageUri = uri

                try {

                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )

                } catch (_: Exception) {
                }

                imgProfile.setImageURI(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(
            R.layout.activity_edit_profile
        )

        imgProfile =
            findViewById(
                R.id.imgEditProfile
            )

        etNama =
            findViewById(
                R.id.etNama
            )

        etProfesi =
            findViewById(
                R.id.etProfesi
            )

        etTelepon =
            findViewById(
                R.id.etTelepon
            )

        etAlamat =
            findViewById(
                R.id.etAlamat
            )

        val btnBack =
            findViewById<TextView>(
                R.id.btnBack
            )

        val btnPilihFoto =
            findViewById<Button>(
                R.id.btnPilihFoto
            )

        val btnSimpan =
            findViewById<Button>(
                R.id.btnSimpan
            )

        loadProfile()

        btnBack.setOnClickListener {
            finish()
        }

        btnPilihFoto.setOnClickListener {

            pilihFoto.launch(
                arrayOf("image/*")
            )
        }

        imgProfile.setOnClickListener {

            pilihFoto.launch(
                arrayOf("image/*")
            )
        }

        btnSimpan.setOnClickListener {

            simpanProfile()
        }
    }

    private fun loadProfile() {

        val prefs =
            getSharedPreferences(
                "profile_data",
                MODE_PRIVATE
            )

        etNama.setText(
            prefs.getString(
                "nama",
                "Petani Plantara"
            )
        )

        etProfesi.setText(
            prefs.getString(
                "profesi",
                "Petani Modern"
            )
        )

        etTelepon.setText(
            prefs.getString(
                "telepon",
                ""
            )
        )

        etAlamat.setText(
            prefs.getString(
                "alamat",
                ""
            )
        )

        val uriString =
            prefs.getString(
                "foto",
                null
            )

        if (!uriString.isNullOrEmpty()) {

            try {

                imageUri =
                    Uri.parse(uriString)

                imgProfile.setImageURI(
                    imageUri
                )

            } catch (_: Exception) {

                imgProfile.setImageResource(
                    R.mipmap.ic_launcher
                )
            }
        }
    }

    private fun simpanProfile() {

        val nama =
            etNama.text
                .toString()
                .trim()

        val profesi =
            etProfesi.text
                .toString()
                .trim()

        val telepon =
            etTelepon.text
                .toString()
                .trim()

        val alamat =
            etAlamat.text
                .toString()
                .trim()

        if (nama.isEmpty()) {

            etNama.error =
                "Nama tidak boleh kosong"

            return
        }

        val prefs =
            getSharedPreferences(
                "profile_data",
                MODE_PRIVATE
            )

        val editor =
            prefs.edit()

        editor.putString(
            "nama",
            nama
        )

        editor.putString(
            "profesi",
            profesi
        )

        editor.putString(
            "telepon",
            telepon
        )

        editor.putString(
            "alamat",
            alamat
        )

        imageUri?.let {

            editor.putString(
                "foto",
                it.toString()
            )
        }

        editor.apply()

        Toast.makeText(
            this,
            "Profil berhasil disimpan",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }
}