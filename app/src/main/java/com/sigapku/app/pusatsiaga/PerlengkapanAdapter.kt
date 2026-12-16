package com.sigapku.app.pusatsiaga

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.sigapku.app.R
import com.sigapku.app.databinding.ItemPerlengkapanBinding

class PerlengkapanAdapter(
    private val onItemClick: (PerlengkapanModel) -> Unit,
) : ListAdapter<PerlengkapanModel, PerlengkapanAdapter.PerlengkapanViewHolder>(PerlengkapanDiffCallback) {

    inner class PerlengkapanViewHolder(
        private val binding: ItemPerlengkapanBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: PerlengkapanModel) {
            binding.tvNama.text = item.nama
            binding.tvKeterangan.text = item.keterangan
            binding.imgPerlengkapan.contentDescription =
                binding.root.context.getString(R.string.perlengkapan_image_description_named, item.nama)
            Glide.with(binding.imgPerlengkapan)
                .load(item.imageUrl)
                .placeholder(R.drawable.bg_perlengkapan_image_placeholder)
                .error(R.drawable.bg_perlengkapan_image_placeholder)
                .into(binding.imgPerlengkapan)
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
            oldItem.nama == newItem.nama

        override fun areContentsTheSame(oldItem: PerlengkapanModel, newItem: PerlengkapanModel): Boolean =
            oldItem == newItem
    }
}
