package com.example.firebaseapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val db = FirebaseFirestore.getInstance()
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) { bukaBeranda(); return }   // sudah login
        tvStatus = findViewById(R.id.tvStatus)
        val etNama = findViewById<EditText>(R.id.etNama)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        findViewById<Button>(R.id.btnMasuk).setOnClickListener {
            masuk(etEmail.text.toString().trim(), etPassword.text.toString())
        }
        findViewById<Button>(R.id.btnDaftar).setOnClickListener {
            daftar(etNama.text.toString().trim(), etEmail.text.toString().trim(),
                etPassword.text.toString())
        }

    }

    private fun masuk(email: String, pass: String) {
        if (email.isEmpty() || pass.isEmpty()) {
            tvStatus.text = "Email dan password wajib diisi"
            return
        }
        tvStatus.text = "Memproses..."
        auth.signInWithEmailAndPassword(email, pass).addOnCompleteListener { t ->
            if (t.isSuccessful) bukaBeranda()
            else tvStatus.text = "Gagal masuk: ${t.exception?.message}"
        }
    }
    private fun daftar(nama: String, email: String, pass: String) {
        if (nama.isEmpty() || email.isEmpty() || pass.length < 6) {
            tvStatus.text = "Isi semua kolom, password minimal 6 karakter"
            return
        }
        tvStatus.text = "Memproses..."
        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener { t ->
            if (t.isSuccessful) {
                val uid = auth.currentUser!!.uid
                val data = hashMapOf("nama" to nama, "email" to email)
                db.collection("users").document(uid).set(data)       // simpan data user
                    .addOnSuccessListener { bukaBeranda() }
                    .addOnFailureListener {
                        tvStatus.text = "Akun dibuat, data gagal disimpan: ${it.message}"
                    }
            } else tvStatus.text = "Gagal daftar: ${t.exception?.message}"
        }
    }
    private fun bukaBeranda() {
        startActivity(Intent(this, BerandaActivity::class.java))
        finish()
    }
}