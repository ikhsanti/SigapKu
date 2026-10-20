package com.sigapku.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.databinding.ItemEmergencyCategoryBinding

class EmergencyAdapter(
    private val itemList: List<EmergencyItem>,
    private val onItemClick: (EmergencyItem) -> Unit,
) : RecyclerView.Adapter<EmergencyAdapter.EmergencyViewHolder>() {

    class EmergencyViewHolder(val binding: ItemEmergencyCategoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EmergencyViewHolder {
        val binding = ItemEmergencyCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return EmergencyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EmergencyViewHolder, position: Int) {
        val item = itemList[position]
        with(holder.binding) {
            ivCategoryIcon.setImageResource(item.imageResId)
            tvCategoryTitle.text = item.title
            tvDangerLevel.text = item.dangerLevel
            tvCategoryDesc.text = item.description

            btnDetail.setOnClickListener {
                onItemClick(item)
            }

            root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    override fun getItemCount(): Int = itemList.size
}