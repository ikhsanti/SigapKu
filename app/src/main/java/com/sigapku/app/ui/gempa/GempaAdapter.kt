package com.sigapku.app.ui.gempa

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.R
import com.sigapku.app.data.remote.GempaItem
import com.sigapku.app.databinding.ItemGempaBinding

// Menampilkan daftar gempa BMKG menggunakan ListAdapter dan DiffUtil.
class GempaAdapter(
    private val onItemClick: (GempaItem) -> Unit,
) : ListAdapter<GempaItem, GempaAdapter.GempaViewHolder>(GempaDiffCallback) {

    class GempaViewHolder(val binding: ItemGempaBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GempaViewHolder {
        val binding = ItemGempaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GempaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GempaViewHolder, position: Int) {
        val item = getItem(position)
        val context = holder.binding.root.context
        val fallback = context.getString(R.string.gempa_data_unavailable)

        with(holder.binding) {
            val magnitudeText = item.magnitude?.takeIf { it.isNotBlank() } ?: fallback
            val magnitudeValue = item.magnitude?.trim()?.replace(',', '.')?.toDoubleOrNull()
            val badgeColorRes = when {
                magnitudeValue == null -> R.color.text_secondary
                magnitudeValue < 5.0 -> R.color.hijau_aman
                magnitudeValue <= 6.0 -> R.color.oranye_siaga
                else -> R.color.merah_darurat
            }
            badgeMagnitude.setBackgroundResource(R.drawable.bg_badge_gempa_magnitude)
            ViewCompat.setBackgroundTintList(
                badgeMagnitude,
                ColorStateList.valueOf(ContextCompat.getColor(context, badgeColorRes)),
            )
            tvMagnitude.text = magnitudeText
            tvMagnitudeUnit.text = context.getString(R.string.gempa_magnitude_unit)

            tvWilayah.text = item.wilayah?.takeIf { it.isNotBlank() } ?: fallback
            tvWaktu.text = formatWaktu(item, fallback)

            val kedalaman = item.kedalaman?.takeIf { it.isNotBlank() } ?: fallback
            tvKedalaman.text = context.getString(R.string.gempa_depth_value, kedalaman)

            tvKoordinat.text = formatKoordinat(item, fallback)
            tvPotensi.text = item.potensi?.takeIf { it.isNotBlank() } ?: fallback

            root.setOnClickListener { onItemClick(item) }
        }
    }

    companion object {
        internal fun formatWaktu(item: GempaItem, fallback: String): String {
            val tanggal = item.tanggal?.trim().orEmpty()
            val jam = item.jam?.trim().orEmpty()
            return listOf(tanggal, jam)
                .filter { it.isNotEmpty() }
                .joinToString(" • ")
                .ifEmpty { fallback }
        }

        internal fun formatKoordinat(item: GempaItem, fallback: String): String {
            val lintang = item.lintang?.trim().orEmpty()
            val bujur = item.bujur?.trim().orEmpty()
            val lintangBujur = listOf(lintang, bujur)
                .filter { it.isNotEmpty() }
                .joinToString(", ")
            return lintangBujur.ifEmpty {
                item.coordinates?.takeIf { it.isNotBlank() } ?: fallback
            }
        }
    }

    private object GempaDiffCallback : DiffUtil.ItemCallback<GempaItem>() {
        override fun areItemsTheSame(oldItem: GempaItem, newItem: GempaItem): Boolean =
            oldItem.dateTime == newItem.dateTime &&
                oldItem.tanggal == newItem.tanggal &&
                oldItem.jam == newItem.jam &&
                oldItem.coordinates == newItem.coordinates

        override fun areContentsTheSame(oldItem: GempaItem, newItem: GempaItem): Boolean =
            oldItem == newItem
    }
}
