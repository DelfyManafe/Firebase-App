package com.example.firebaseapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
class CatatanAdapter(
    private val onUbah: (Catatan) -> Unit,
    private val onHapus: (Catatan) -> Unit
) : RecyclerView.Adapter<CatatanAdapter.VH>() {
    private var data: List<Catatan> = emptyList()
    fun submit(list: List<Catatan>) {
        data = list
        notifyDataSetChanged()
    }
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val judul: TextView = v.findViewById(R.id.tvJudul)
        val hapus: ImageButton = v.findViewById(R.id.btnHapus)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_catatan, parent, false)
        return VH(v)
    }
    override fun onBindViewHolder(h: VH, position: Int) {
        val c = data[position]
        h.judul.text = c.judul
        h.judul.setOnClickListener { onUbah(c) }
        h.hapus.setOnClickListener { onHapus(c) }
    }
    override fun getItemCount() = data.size
}