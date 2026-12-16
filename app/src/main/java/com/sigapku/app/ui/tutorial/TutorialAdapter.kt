package com.sigapku.app.ui.tutorial

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.R
import com.sigapku.app.databinding.ItemTutorialBinding
import com.sigapku.app.databinding.ItemTutorialPointBinding

// Menampilkan slide tutorial onboarding pada ViewPager2.
class TutorialAdapter(
    private val items: List<TutorialItem>,
) : RecyclerView.Adapter<TutorialAdapter.TutorialViewHolder>() {

    class TutorialViewHolder(val binding: ItemTutorialBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TutorialViewHolder {
        val binding = ItemTutorialBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TutorialViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TutorialViewHolder, position: Int) {
        val item = items[position]
        val context = holder.binding.root.context

        with(holder.binding) {
            ivIlustrasi.setImageResource(item.ilustrasi)
            ivIlustrasi.contentDescription =
                context.getString(R.string.tutorial_illustration_desc, item.judul)
            tvJudul.text = item.judul
            tvDeskripsi.text = item.deskripsi

            llPoin.removeAllViews()
            val inflater = LayoutInflater.from(context)
            item.poin.forEach { pointText ->
                val pointBinding = ItemTutorialPointBinding.inflate(inflater, llPoin, false)
                pointBinding.tvPoin.text = pointText
                llPoin.addView(pointBinding.root)
            }
        }
    }

    override fun getItemCount(): Int = items.size
}
