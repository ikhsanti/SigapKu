package com.sigapku.app

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.databinding.ItemKategoriBinding

class KategoriAdapter(
    private val onItemClick: (Kategori) -> Unit,
) : RecyclerView.Adapter<KategoriAdapter.KategoriViewHolder>() {

    private var kategoriList: List<Kategori> = emptyList()

    class KategoriViewHolder(val binding: ItemKategoriBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): KategoriViewHolder {
        val binding = ItemKategoriBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return KategoriViewHolder(binding)
    }

    override fun onBindViewHolder(holder: KategoriViewHolder, position: Int) {
        val kategori = kategoriList[position]
        with(holder.binding) {
            ivCategoryIcon.setImageResource(kategori.gambar)
            tvCategoryTitle.text = kategori.nama
            tvDangerLevel.text = kategori.tingkatBahaya
            tvDangerLevel.setDangerLevelStyle(kategori.tingkatBahaya)
            tvCategoryDesc.text = kategori.deskripsiSingkat
            root.setOnClickListener { onItemClick(kategori) }
            btnDetail.setOnClickListener { onItemClick(kategori) }
        }
    }

    override fun getItemCount(): Int = kategoriList.size

    fun submitList(items: List<Kategori>) {
        kategoriList = items
        notifyDataSetChanged()
    }
}

internal fun TextView.setDangerLevelStyle(level: String) {
    val colors = when (level) {
        context.getString(R.string.danger_critical) -> R.color.merah_darurat_dark to R.color.putih
        context.getString(R.string.danger_very_high) -> R.color.merah_darurat to R.color.putih
        context.getString(R.string.danger_high) -> R.color.oranye_siaga to R.color.putih
        context.getString(R.string.danger_medium) -> R.color.danger_medium to R.color.hitam_pekat
        else -> R.color.danger_high to R.color.putih
    }
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, colors.first))
    setTextColor(ContextCompat.getColor(context, colors.second))
}
