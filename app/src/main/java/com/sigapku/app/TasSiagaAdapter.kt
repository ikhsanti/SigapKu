package com.sigapku.app

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.databinding.ItemTasSiagaBinding

class TasSiagaAdapter(
    private val onToggle: (TasSiagaItem) -> Unit,
) : ListAdapter<TasSiagaItem, TasSiagaAdapter.TasSiagaViewHolder>(TasSiagaDiffCallback) {

    class TasSiagaViewHolder(val binding: ItemTasSiagaBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TasSiagaViewHolder {
        val binding = ItemTasSiagaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return TasSiagaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TasSiagaViewHolder, position: Int) {
        val item = getItem(position)
        val context = holder.binding.root.context
        with(holder.binding) {
            tvKategoriTas.text = item.kategori
            tvNamaTas.text = item.nama
            tvKeteranganTas.text = item.keterangan
            cbTasSiaga.isChecked = item.dicentang

            if (item.dicentang) {
                tvNamaTas.paintFlags = tvNamaTas.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                tvNamaTas.setTextColor(ContextCompat.getColor(context, R.color.tas_siaga_checked_text))
                tvKeteranganTas.setTextColor(ContextCompat.getColor(context, R.color.tas_siaga_checked_text))
            } else {
                tvNamaTas.paintFlags = tvNamaTas.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                tvNamaTas.setTextColor(ContextCompat.getColor(context, R.color.hitam_pekat))
                tvKeteranganTas.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            }

            root.setOnClickListener { onToggle(item) }
        }
    }

    private object TasSiagaDiffCallback : DiffUtil.ItemCallback<TasSiagaItem>() {
        override fun areItemsTheSame(oldItem: TasSiagaItem, newItem: TasSiagaItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: TasSiagaItem, newItem: TasSiagaItem): Boolean =
            oldItem == newItem
    }
}
