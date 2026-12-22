package com.sigapku.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.databinding.ItemTipsBinding

class TipsAdapter(
    private var items: List<TipsItem>,
    private val onClick: (TipsItem) -> Unit,
) : RecyclerView.Adapter<TipsAdapter.TipsViewHolder>() {

    fun submitItems(newItems: List<TipsItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TipsViewHolder {
        val binding = ItemTipsBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TipsViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TipsViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    class TipsViewHolder(private val binding: ItemTipsBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TipsItem, onClick: (TipsItem) -> Unit) {
            binding.ivTipIllustration.setImageResource(item.ilustrasi)
            binding.tipIllustrationContainer.setBackgroundColor(
                ContextCompat.getColor(binding.root.context, item.warnaAksen),
            )
            binding.tvTipTitle.text = item.judul
            binding.tvTipDescription.text = item.deskripsiSingkat
            binding.tvTipLearnedBadge.visibility = if (item.sudahDipelajari) View.VISIBLE else View.GONE
            binding.root.contentDescription = binding.root.context.getString(
                R.string.tips_item_accessibility,
                item.judul,
                item.deskripsiSingkat,
            )
            binding.root.setOnClickListener { onClick(item) }
        }
    }
}
