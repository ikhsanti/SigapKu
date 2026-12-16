package com.sigapku.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.databinding.FragmentProfilBinding

class ProfilFragment : Fragment() {

    private var _binding: FragmentProfilBinding? = null
    private val binding get() = _binding!!
    private val privateContacts = mutableListOf<String>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentProfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val prefs = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        binding.tvProfileUsername.text =
            prefs.getString(getString(R.string.preference_username_key), "").orEmpty()
        binding.tvAppVersion.text = getString(
            R.string.profile_app_version,
            requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
                .versionName.orEmpty(),
        )
        loadPrivateContacts()
        renderPrivateContacts()
        binding.btnAddPrivateContact.setOnClickListener { addPrivateContact() }
        binding.btnProfileTutorial.setOnClickListener {
            startActivity(
                Intent(requireContext(), com.sigapku.app.ui.tutorial.TutorialActivity::class.java)
                    .putExtra(com.sigapku.app.ui.tutorial.TutorialActivity.EXTRA_FROM_SETTINGS, true),
            )
        }
        binding.btnProfileLogout.setOnClickListener {
            Log.d("SigapKu", "Logout diklik")
            SessionManager.confirmLogout(requireActivity())
        }
        binding.btnProfileLogout.bringToFront()
    }

    private fun loadPrivateContacts() {
        val stored = requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SOS_CONTACTS, null)
        privateContacts.clear()
        if (!stored.isNullOrBlank()) {
            privateContacts.addAll(stored.split(CONTACT_SEPARATOR).filter(String::isNotBlank))
        }
    }

    private fun addPrivateContact() {
        val number = binding.etPrivateContact.text?.toString()?.trim().orEmpty()
        val digits = number.count(Char::isDigit)
        when {
            digits !in MIN_PHONE_DIGITS..MAX_PHONE_DIGITS || !Patterns.PHONE.matcher(number).matches() ->
                showContactMessage(R.string.private_contact_invalid)
            privateContacts.size >= MAX_PRIVATE_CONTACTS ->
                showContactMessage(R.string.private_contact_limit)
            privateContacts.any { it.filter(Char::isDigit) == number.filter(Char::isDigit) } ->
                showContactMessage(R.string.private_contact_duplicate)
            else -> {
                privateContacts.add(number)
                savePrivateContacts()
                binding.etPrivateContact.text?.clear()
                renderPrivateContacts()
            }
        }
    }

    private fun removePrivateContact(number: String) {
        privateContacts.remove(number)
        savePrivateContacts()
        renderPrivateContacts()
    }

    private fun savePrivateContacts() {
        requireContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_SOS_CONTACTS, privateContacts.joinToString(CONTACT_SEPARATOR))
        }
    }

    private fun renderPrivateContacts() {
        val container = binding.llPrivateContacts
        container.removeAllViews()
        privateContacts.forEach { number ->
            val card = MaterialCardView(requireContext()).apply {
                radius = resources.getDimension(R.dimen.private_contact_card_radius)
                cardElevation = resources.getDimension(R.dimen.private_contact_card_elevation)
                setCardBackgroundColor(requireContext().getColor(R.color.card_background))
                strokeColor = requireContext().getColor(R.color.merah_darurat_light)
                strokeWidth = resources.getDimensionPixelSize(R.dimen.private_contact_card_stroke)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    bottomMargin = resources.getDimensionPixelSize(R.dimen.private_contact_card_spacing)
                }
            }
            val row = LinearLayout(requireContext()).apply {
                gravity = Gravity.CENTER_VERTICAL
                orientation = LinearLayout.HORIZONTAL
                val padding = resources.getDimensionPixelSize(R.dimen.private_contact_card_padding)
                setPadding(padding, padding, padding, padding)
            }
            val numberView = TextView(requireContext()).apply {
                text = number
                textSize = 16f
                setTextColor(requireContext().getColor(R.color.hitam_pekat))
                typeface = binding.tvAppVersion.typeface
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val removeButton = MaterialButton(
                requireContext(),
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle,
            ).apply {
                text = getString(R.string.private_contact_remove)
                setTextColor(requireContext().getColor(R.color.merah_darurat))
                setOnClickListener { removePrivateContact(number) }
            }
            row.addView(numberView)
            row.addView(removeButton)
            card.addView(row)
            container.addView(card)
        }
        binding.btnAddPrivateContact.isEnabled = privateContacts.size < MAX_PRIVATE_CONTACTS
        binding.etPrivateContact.isEnabled = privateContacts.size < MAX_PRIVATE_CONTACTS
    }

    private fun showContactMessage(messageId: Int) {
        Snackbar.make(binding.root, messageId, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val PREF_NAME = "SigapKuPref"
        private const val KEY_SOS_CONTACTS = "sos_contacts"
        private const val CONTACT_SEPARATOR = "|"
        private const val MAX_PRIVATE_CONTACTS = 3
        private const val MIN_PHONE_DIGITS = 3
        private const val MAX_PHONE_DIGITS = 15
    }
}
