package com.sigapku.app

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.sigapku.app.databinding.ItemKontakDaruratBinding

class KontakDaruratAdapter(
    private val contacts: List<KontakDarurat>,
) : RecyclerView.Adapter<KontakDaruratAdapter.ContactViewHolder>() {

    class ContactViewHolder(val binding: ItemKontakDaruratBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val binding = ItemKontakDaruratBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return ContactViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = contacts[position]
        with(holder.binding) {
            tvContactName.text = contact.nama
            tvContactNumber.text = contact.nomor
            btnCallContact.setOnClickListener {
                root.context.startActivity(
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.nomor}")),
                )
            }
        }
    }

    override fun getItemCount(): Int = contacts.size
}
