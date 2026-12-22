package com.sigapku.app.pusatsiaga

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.R
import com.sigapku.app.databinding.ItemPerlengkapanBinding

class PerlengkapanAdapter(
    private val onItemClick: (PerlengkapanModel) -> Unit,
) : ListAdapter<PerlengkapanModel, PerlengkapanAdapter.PerlengkapanViewHolder>(PerlengkapanDiffCallback) {

    inner class PerlengkapanViewHolder(
        private val binding: ItemPerlengkapanBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PerlengkapanModel) {
            val ctx = binding.root.context
            binding.tvNama.text = item.nama
            binding.tvKeterangan.text = item.keterangan
            binding.imgPerlengkapan.setImageResource(item.iconRes)
            binding.imgPerlengkapan.contentDescription =
                ctx.getString(R.string.perlengkapan_image_description_named, item.nama)
            binding.flIconContainer.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(ctx, item.tintBgRes))

            if (item.sudahSiap) {
                binding.tvStatusBadge.text = "Di Tas ✓"
                binding.tvStatusBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.hijau_aman))
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.putih))
            } else {
                binding.tvStatusBadge.text = "+ Siapkan"
                binding.tvStatusBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.oranye_siaga))
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.putih))
            }

            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PerlengkapanViewHolder {
        val binding = ItemPerlengkapanBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return PerlengkapanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PerlengkapanViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private object PerlengkapanDiffCallback : DiffUtil.ItemCallback<PerlengkapanModel>() {
        override fun areItemsTheSame(oldItem: PerlengkapanModel, newItem: PerlengkapanModel): Boolean =
            oldItem.key == newItem.key

        override fun areContentsTheSame(oldItem: PerlengkapanModel, newItem: PerlengkapanModel): Boolean =
            oldItem == newItem
    }
}
