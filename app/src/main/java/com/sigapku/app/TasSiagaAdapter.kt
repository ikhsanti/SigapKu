package com.sigapku.app

import android.graphics.Paint
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.databinding.ItemTasSiagaBinding

class TasSiagaAdapter(
    private val onToggle: (TasSiagaItem) -> Unit,
    private val onSetExpiry: (TasSiagaItem) -> Unit,
    private val onDeleteCustom: (TasSiagaItem) -> Unit,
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
            tvCustomBadge.visibility = if (item.isCustom) View.VISIBLE else View.GONE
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

            val formattedExp = item.formattedExpiry()
            if (formattedExp != null) {
                tvExpiryBadge.visibility = View.VISIBLE
                btnSetExpiry.text = "Ubah Exp"
                when (item.expiryStatus()) {
                    ExpiryStatus.EXPIRED -> {
                        tvExpiryBadge.text = "Kedaluwarsa • $formattedExp"
                        tvExpiryBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.status_danger_bg))
                        tvExpiryBadge.setTextColor(ContextCompat.getColor(context, R.color.status_danger_text))
                    }
                    ExpiryStatus.SOON -> {
                        tvExpiryBadge.text = "Segera Ganti • $formattedExp"
                        tvExpiryBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.status_warn_bg))
                        tvExpiryBadge.setTextColor(ContextCompat.getColor(context, R.color.status_warn_text))
                    }
                    else -> {
                        tvExpiryBadge.text = "Exp: $formattedExp"
                        tvExpiryBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.status_safe_bg))
                        tvExpiryBadge.setTextColor(ContextCompat.getColor(context, R.color.status_safe_text))
                    }
                }
            } else {
                tvExpiryBadge.visibility = View.GONE
                btnSetExpiry.text = "+ Atur Exp"
            }

            btnDeleteCustom.visibility = if (item.isCustom) View.VISIBLE else View.GONE
            btnSetExpiry.setOnClickListener { onSetExpiry(item) }
            btnDeleteCustom.setOnClickListener { onDeleteCustom(item) }
            root.setOnClickListener { v ->
                v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onToggle(item)
            }
        }
    }

    private object TasSiagaDiffCallback : DiffUtil.ItemCallback<TasSiagaItem>() {
        override fun areItemsTheSame(oldItem: TasSiagaItem, newItem: TasSiagaItem): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: TasSiagaItem, newItem: TasSiagaItem): Boolean =
            oldItem == newItem
    }
}
