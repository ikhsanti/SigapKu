package com.sigapku.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.data.repository.ProfileRepository
import com.sigapku.app.databinding.BottomSheetAddContactBinding
import com.sigapku.app.databinding.FragmentKontakDaruratBinding
import kotlinx.coroutines.launch

class KontakDaruratFragment : Fragment() {

    private var _binding: FragmentKontakDaruratBinding? = null
    private val binding get() = _binding!!
    private val familyContacts = mutableListOf<EmergencyContact>()
    private lateinit var profileRepository: ProfileRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentKontakDaruratBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        profileRepository = ProfileRepository(requireContext())

        val officialContacts = listOf(
            R.string.contact_general to R.string.contact_general_number,
            R.string.contact_police to R.string.contact_police_number,
            R.string.contact_ambulance to R.string.contact_ambulance_number,
            R.string.contact_fire to R.string.contact_fire_number,
            R.string.contact_basarnas to R.string.contact_basarnas_number,
            R.string.contact_bnpb to R.string.contact_bnpb_number,
            R.string.contact_pln to R.string.contact_pln_number,
        ).map { (name, number) ->
            KontakDarurat(getString(name), getString(number))
        }
        binding.rvEmergencyContacts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEmergencyContacts.adapter = KontakDaruratAdapter(officialContacts)

        binding.btnAddFamilyContact.setOnClickListener {
            if (familyContacts.size >= MAX_PRIVATE_CONTACTS) {
                showMessage(getString(R.string.private_contact_limit))
            } else {
                showAddContactSheet()
            }
        }

        loadAndRenderFamilyContacts()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) loadAndRenderFamilyContacts()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) loadAndRenderFamilyContacts()
    }

    private fun loadAndRenderFamilyContacts() {
        familyContacts.clear()
        familyContacts.addAll(SessionManager.getEmergencyContacts(requireContext()))
        renderFamilyContacts()
    }

    private fun showAddContactSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val sheet = BottomSheetAddContactBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        sheet.btnSaveContact.setOnClickListener {
            val nama = sheet.etContactName.text?.toString()?.trim().orEmpty()
            val phone = sheet.etContactPhone.text?.toString()?.trim().orEmpty()
            val relation = sheet.chipGroupRelation
                .findViewById<Chip>(sheet.chipGroupRelation.checkedChipId)
                ?.text?.toString() ?: "Keluarga"

            val digits = phone.count(Char::isDigit)
            sheet.tilContactName.error = if (nama.isBlank()) "Nama kontak wajib diisi" else null
            sheet.tilContactPhone.error = when {
                digits !in MIN_PHONE_DIGITS..MAX_PHONE_DIGITS || !Patterns.PHONE.matcher(phone).matches() ->
                    getString(R.string.private_contact_invalid)
                familyContacts.any { it.nomor.filter(Char::isDigit) == phone.filter(Char::isDigit) } ->
                    getString(R.string.private_contact_duplicate)
                else -> null
            }

            if (sheet.tilContactName.error != null || sheet.tilContactPhone.error != null) return@setOnClickListener

            familyContacts.add(EmergencyContact(nama = nama, hubungan = relation, nomor = phone))
            SessionManager.saveEmergencyContacts(requireContext(), familyContacts)
            renderFamilyContacts()
            dialog.dismiss()
            syncToCloud("Kontak keluarga ditambahkan")
        }

        dialog.show()
    }

    private fun removeFamilyContact(contact: EmergencyContact) {
        familyContacts.remove(contact)
        SessionManager.saveEmergencyContacts(requireContext(), familyContacts)
        renderFamilyContacts()
        syncToCloud("Kontak keluarga dihapus")
    }

    private fun renderFamilyContacts() {
        val container = binding.llFamilyContacts
        container.removeAllViews()
        binding.tvEmptyFamilyContacts.visibility = if (familyContacts.isEmpty()) View.VISIBLE else View.GONE
        binding.btnAddFamilyContact.isEnabled = familyContacts.size < MAX_PRIVATE_CONTACTS

        val ctx = requireContext()
        val dp = resources.displayMetrics.density
        familyContacts.forEach { contact ->
            val card = MaterialCardView(ctx).apply {
                radius = 16f * dp
                cardElevation = 2f * dp
                setCardBackgroundColor(ctx.getColor(R.color.putih))
                strokeColor = ctx.getColor(R.color.medical_card_stroke)
                strokeWidth = (1 * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = (8 * dp).toInt() }
            }

            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val pad = (14 * dp).toInt()
                setPadding(pad, pad, pad, pad)
            }

            val infoCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val nameView = TextView(ctx).apply {
                text = "${contact.nama} • ${contact.hubungan}"
                textSize = 14f
                setTextColor(ctx.getColor(R.color.hitam_pekat))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val phoneView = TextView(ctx).apply {
                text = contact.nomor
                textSize = 13f
                setTextColor(ctx.getColor(R.color.text_secondary))
            }
            infoCol.addView(nameView)
            infoCol.addView(phoneView)

            val callBtn = MaterialButton(
                ctx,
                null,
                com.google.android.material.R.attr.materialButtonTonalStyle,
            ).apply {
                text = "Panggil"
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setTextColor(ctx.getColor(R.color.hijau_aman))
                backgroundTintList = android.content.res.ColorStateList.valueOf(ctx.getColor(R.color.status_safe_bg))
                setOnClickListener {
                    runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.nomor}"))) }
                }
            }

            val removeBtn = MaterialButton(
                ctx,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle,
            ).apply {
                text = "Hapus"
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { marginStart = (6 * dp).toInt() }
                setTextColor(ctx.getColor(R.color.merah_darurat))
                setOnClickListener { removeFamilyContact(contact) }
            }

            row.addView(infoCol)
            row.addView(callBtn)
            row.addView(removeBtn)
            card.addView(row)
            container.addView(card)
        }
    }

    private fun syncToCloud(localMsg: String) {
        if (!SessionManager.isAuthenticatedWithSupabase(requireContext())) {
            showMessage(localMsg)
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val ok = profileRepository.pushToCloud()
            if (_binding != null) {
                showMessage(if (ok) "$localMsg & tersinkron ke Supabase" else localMsg)
            }
        }
    }

    private fun showMessage(msg: String) {
        _binding?.root?.let { Snackbar.make(it, msg, Snackbar.LENGTH_SHORT).show() }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val MAX_PRIVATE_CONTACTS = 3
        private const val MIN_PHONE_DIGITS = 3
        private const val MAX_PHONE_DIGITS = 15
    }
}
