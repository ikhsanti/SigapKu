package com.sigapku.app.pusatsiaga

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.R
import com.sigapku.app.databinding.ItemPeringatanBinding

class PeringatanAdapter(
    private val list: List<PeringatanModel>,
    private val onItemClick: (PeringatanModel) -> Unit,
) : RecyclerView.Adapter<PeringatanAdapter.PeringatanViewHolder>() {

    inner class PeringatanViewHolder(
        private val binding: ItemPeringatanBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PeringatanModel) {
            binding.tvJudulPeringatan.text = item.judul
            binding.tvDeskripsiPeringatan.text = item.deskripsi
            binding.tvTingkatPeringatan.text = item.tingkat
            binding.tvWaktuPeringatan.text = item.waktu
            binding.imgPeringatan.contentDescription =
                binding.root.context.getString(R.string.peringatan_icon_description_named, item.judul)

            val context = binding.root.context
            val (badgeColor, badgeTextColor) = when (item.tingkat) {
                context.getString(R.string.peringatan_level_waspada) ->
                    R.color.danger_medium to R.color.hitam_pekat
                context.getString(R.string.peringatan_level_siaga) ->
                    R.color.oranye_siaga to R.color.putih
                context.getString(R.string.peringatan_level_awas) ->
                    R.color.merah_darurat to R.color.putih
                else ->
                    R.color.text_secondary to R.color.putih
            }
            binding.tvTingkatPeringatan.background =
                ContextCompat.getDrawable(context, R.drawable.bg_peringatan_badge)
            binding.tvTingkatPeringatan.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, badgeColor))
            binding.tvTingkatPeringatan.setTextColor(ContextCompat.getColor(context, badgeTextColor))
            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PeringatanViewHolder {
        val binding = ItemPeringatanBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return PeringatanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PeringatanViewHolder, position: Int) {
        holder.bind(list[position])
    }

    override fun getItemCount(): Int = list.size
}
