package com.sigapku.app.ui.catatan

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.sigapku.app.R
import com.sigapku.app.data.model.CatatanKejadian
import com.sigapku.app.databinding.ItemCatatanBinding
import java.text.SimpleDateFormat
import java.util.Locale

// Mengikat data catatan ke tampilan baris menggunakan ListAdapter dan DiffUtil.
class CatatanAdapter(
    private val onDelete: (CatatanKejadian) -> Unit,
    private val onEdit: (CatatanKejadian) -> Unit,
    private val onClickDetail: (CatatanKejadian) -> Unit = onEdit,
) : ListAdapter<CatatanKejadian, CatatanAdapter.CatatanViewHolder>(CatatanDiffCallback) {

    class CatatanViewHolder(val binding: ItemCatatanBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CatatanViewHolder {
        val binding = ItemCatatanBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CatatanViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CatatanViewHolder, position: Int) {
        val note = getItem(position)
        with(holder.binding) {
            tvJudul.text = note.judul
            tvKategori.text = note.kategori.orEmpty()
            tvKategori.setBackgroundResource(R.drawable.bg_badge_catatan)
            tvKategori.setTextColor(
                ContextCompat.getColor(root.context, R.color.catatan_badge_text),
            )
            tvTingkatBahaya.text = note.tingkatBahaya.orEmpty()
            when (note.tingkatBahaya) {
                root.context.getString(R.string.catatan_danger_critical) -> {
                    tvTingkatBahaya.setBackgroundResource(R.drawable.bg_badge_danger_critical)
                    tvTingkatBahaya.setTextColor(
                        ContextCompat.getColor(root.context, R.color.danger_badge_text_light),
                    )
                }
                root.context.getString(R.string.catatan_danger_very_high) -> {
                    tvTingkatBahaya.setBackgroundResource(R.drawable.bg_badge_danger_very_high)
                    tvTingkatBahaya.setTextColor(
                        ContextCompat.getColor(root.context, R.color.danger_badge_text_light),
                    )
                }
                root.context.getString(R.string.catatan_danger_high) -> {
                    tvTingkatBahaya.setBackgroundResource(R.drawable.bg_badge_danger_high)
                    tvTingkatBahaya.setTextColor(
                        ContextCompat.getColor(root.context, R.color.danger_badge_text_light),
                    )
                }
                root.context.getString(R.string.catatan_danger_medium) -> {
                    tvTingkatBahaya.setBackgroundResource(R.drawable.bg_badge_danger_medium)
                    tvTingkatBahaya.setTextColor(
                        ContextCompat.getColor(root.context, R.color.danger_badge_text_dark),
                    )
                }
                else -> {
                    tvTingkatBahaya.setBackgroundResource(R.drawable.bg_badge_danger_medium)
                    tvTingkatBahaya.setTextColor(
                        ContextCompat.getColor(root.context, R.color.danger_badge_text_dark),
                    )
                }
            }
            tvLokasi.text = note.lokasi.orEmpty()
            tvDeskripsi.text = note.deskripsi.orEmpty()
            tvWaktu.text = formatCreateAt(note.createAt, root.context.getString(R.string.catatan_time_unavailable))
            root.setOnClickListener { onClickDetail(note) }
            btnEdit.setOnClickListener { onEdit(note) }
            btnHapus.setOnClickListener {
                MaterialAlertDialogBuilder(root.context)
                    .setTitle(R.string.catatan_delete_title)
                    .setMessage(R.string.catatan_delete_message)
                    .setPositiveButton(R.string.catatan_confirm) { _, _ -> onDelete(note) }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        }
    }

    private fun formatCreateAt(value: String?, fallback: String): String {
        if (value.isNullOrBlank()) return fallback

        val match = ISO_TIMESTAMP.matchEntire(value.trim()) ?: return fallback
        val fraction = match.groupValues[2].take(3).padEnd(3, '0')
        val offset = when (val parsedOffset = match.groupValues[3]) {
            "Z", "z" -> "+00:00"
            else -> if (parsedOffset.length == 5 && ':' !in parsedOffset) {
                parsedOffset.substring(0, 3) + ":" + parsedOffset.substring(3)
            } else {
                parsedOffset
            }
        }
        val normalized = "${match.groupValues[1]}.$fraction$offset"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US).apply {
                isLenient = false
            }
            val parsed = parser.parse(normalized) ?: return fallback
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
                .format(parsed)
        } catch (_: IllegalArgumentException) {
            fallback
        } catch (_: java.text.ParseException) {
            fallback
        }
    }

    private companion object {
        val ISO_TIMESTAMP = Regex(
            """^(.+T\d{2}:\d{2}:\d{2})(?:\.(\d+))?(Z|[+-]\d{2}:?\d{2})$""",
            RegexOption.IGNORE_CASE,
        )
    }

    private object CatatanDiffCallback : DiffUtil.ItemCallback<CatatanKejadian>() {
        override fun areItemsTheSame(oldItem: CatatanKejadian, newItem: CatatanKejadian): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: CatatanKejadian, newItem: CatatanKejadian): Boolean =
            oldItem == newItem
    }
}
