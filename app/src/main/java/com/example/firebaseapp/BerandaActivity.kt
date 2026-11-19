package com.example.firebaseapp

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class BerandaActivity : AppCompatActivity() {


    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var reg: ListenerRegistration? = null
    private lateinit var adapter: CatatanAdapter


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_beranda)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val user = auth.currentUser
        if (user == null) { keLogin(); return }
        val uid = user.uid
        val tvSapa = findViewById<TextView>(R.id.tvSapa)
        db.collection("users").document(uid).get().addOnSuccessListener { d ->
            tvSapa.text = "Halo, ${d.getString("nama") ?: user.email}!"       // READ user
        }
        adapter = CatatanAdapter(
            onUbah = { c -> dialogUbah(c) },
            onHapus = { c -> db.collection("catatan").document(c.id).delete() }   // DELETE
        )
        findViewById<RecyclerView>(R.id.rvCatatan).adapter = adapter
        val et = findViewById<EditText>(R.id.etJudul)
        findViewById<Button>(R.id.btnTambah).setOnClickListener {                // CREATE
            val judul = et.text.toString().trim()
            if (judul.isNotEmpty()) {
                val ref = db.collection("catatan").document()
                ref.set(Catatan(ref.id, judul, uid))
                et.text.clear()
            }
        }
        findViewById<Button>(R.id.btnKeluar).setOnClickListener {
            auth.signOut()
            keLogin()
        }
        reg = db.collection("catatan").whereEqualTo("uid", uid)                  // READ
            .addSnapshotListener { snap, e ->
                if (e != null) {
                    Toast.makeText(this, "Gagal memuat: ${e.message}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                adapter.submit(snap?.toObjects(Catatan::class.java) ?: emptyList())
            }
    }

    private fun dialogUbah(c: Catatan) {                                    // UPDATE
        val input = EditText(this)
        input.setText(c.judul)
        AlertDialog.Builder(this)
            .setTitle("Ubah catatan")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val baru = input.text.toString().trim()
                if (baru.isNotEmpty()) {
                    db.collection("catatan").document(c.id).update("judul", baru)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
    private fun keLogin() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
    override fun onDestroy() {
        super.onDestroy()
        reg?.remove()
    }
}