package com.example.firebaseapp

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class BerandaActivity : AppCompatActivity() {

    private lateinit var uid: String
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var reg: ListenerRegistration? = null
    private lateinit var adapter: CatatanAdapter


    private lateinit var ivFoto: ImageView
    private lateinit var tvStatusFoto: TextView
    private val pilihFoto = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) unggahFoto(uri) }


    private val izinNotif = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diberi ->
        if (!diberi) Toast.makeText(this, "Notifikasi tidak akan tampil",
            Toast.LENGTH_SHORT).show()
    }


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

        uid = user.uid


        ivFoto = findViewById(R.id.ivFoto)
        tvStatusFoto = findViewById(R.id.tvStatusFoto)
        findViewById<Button>(R.id.btnFoto).setOnClickListener {
            pilihFoto.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        tampilkanFoto()

        if (Build.VERSION.SDK_INT >= 33) {
            izinNotif.launch(Manifest.permission.POST_NOTIFICATIONS)   // Android 13 ke atas
        }
        FirebaseMessaging.getInstance().token.addOnSuccessListener { t ->
            Log.d("FCM", "Token: $t")
            db.collection("users").document(uid)
                .set(hashMapOf("fcmToken" to t), SetOptions.merge())
        }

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
    private fun fotoRef() =
        FirebaseStorage.getInstance().reference.child("foto/$uid/profil.jpg")
    private fun unggahFoto(uri: Uri) {
        val bmp = contentResolver.openInputStream(uri)
            ?.use { BitmapFactory.decodeStream(it) } ?: return
        val file = File(filesDir, "profil_$uid.jpg")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        ivFoto.setImageBitmap(BitmapFactory.decodeFile(file.path))
        tvStatusFoto.text = "Foto tersimpan di perangkat"
    }
    private fun tampilkanFoto() {
        fotoRef().getBytes(2L * 1024 * 1024).addOnSuccessListener { b ->
            ivFoto.setImageBitmap(BitmapFactory.decodeByteArray(b, 0, b.size))
        }   // jika belum ada foto, dibiarkan kosong
    }
}