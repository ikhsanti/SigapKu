package com.sigapku.app

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.data.repository.ProfileRepository
import com.sigapku.app.databinding.BottomSheetMedicalIdBinding
import com.sigapku.app.databinding.FragmentProfilBinding
import kotlinx.coroutines.launch

class ProfilFragment : Fragment() {

    private var _binding: FragmentProfilBinding? = null
    private val binding get() = _binding!!
    private lateinit var profileRepository: ProfileRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentProfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        profileRepository = ProfileRepository(requireContext())
        renderAll()

        binding.btnEditMedicalId.setOnClickListener { showMedicalEditor() }
        binding.cardMedicalId.setOnClickListener { showMedicalEditor() }
        binding.cardStatTas.setOnClickListener {
            startActivity(Intent(requireContext(), TasSiagaActivity::class.java))
        }
        binding.cardStatTips.setOnClickListener {
            startActivity(Intent(requireContext(), TipsSiagaActivity::class.java))
        }
        binding.cardStatContacts.setOnClickListener {
            (activity as? MainActivity)?.openNavigationTab(R.id.navigation_contacts)
        }
        binding.rowManageContacts.setOnClickListener {
            (activity as? MainActivity)?.openNavigationTab(R.id.navigation_contacts)
        }
        binding.rowProfileTutorial.setOnClickListener {
            startActivity(
                Intent(requireContext(), com.sigapku.app.ui.tutorial.TutorialActivity::class.java)
                    .putExtra(com.sigapku.app.ui.tutorial.TutorialActivity.EXTRA_FROM_SETTINGS, true),
            )
        }
        binding.btnProfileLogout.setOnClickListener {
            SessionManager.confirmLogout(requireActivity())
        }

        if (SessionManager.isAuthenticatedWithSupabase(requireContext())) {
            viewLifecycleOwner.lifecycleScope.launch {
                val pulled = profileRepository.pullFromCloud()
                if (pulled && _binding != null) renderAll()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null) renderAll()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) renderAll()
    }

    private fun renderAll() {
        val ctx = requireContext()
        binding.tvProfileUsername.text = SessionManager.getDisplayName(ctx)
        val email = SessionManager.getUserEmail(ctx)
        binding.tvProfileEmail.text = email.ifBlank { "Akun Lokal SigapKu" }
        binding.tvAccountStatusBadge.text = if (SessionManager.isAuthenticatedWithSupabase(ctx)) {
            "● Tersinkron Supabase Cloud"
        } else {
            "● Mode Demo / Lokal"
        }

        val summary = SessionManager.calculateReadiness(ctx)
        binding.tvStatTas.text = "${summary.bagChecked}/${summary.bagTotal}"
        binding.tvStatTips.text = "${summary.tipsLearned}/${summary.tipsTotal}"
        binding.tvStatContacts.text = "${summary.contactsCount}/3"
        binding.tvManageContactsLabel.text = "Kelola Kontak Keluarga (${summary.contactsCount}/3)"

        val profile = SessionManager.getMedicalProfile(ctx)
        binding.tvMedicalBloodType.text =
            if (profile.golonganDarah == "Belum Tahu") "?" else profile.golonganDarah
        binding.tvMedicalAllergies.text =
            "Alergi: ${profile.alergi.ifBlank { "Tidak ada / belum diisi" }}"
        binding.tvMedicalNotes.text =
            "Catatan Medis: ${profile.riwayatMedis.ifBlank { "Belum diisi" }}"

        val versionName = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty()
        binding.tvAppVersion.text = "SigapKu Versi $versionName"
    }

    private fun showMedicalEditor() {
        val dialog = BottomSheetDialog(requireContext())
        val sheet = BottomSheetMedicalIdBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val current = SessionManager.getMedicalProfile(requireContext())
        sheet.etAllergies.setText(current.alergi)
        sheet.etMedicalNotes.setText(current.riwayatMedis)
        sheet.chipGroupBlood.children
            .filterIsInstance<Chip>()
            .firstOrNull { it.text.toString() == current.golonganDarah }
            ?.let { sheet.chipGroupBlood.check(it.id) }

        sheet.btnSaveMedical.setOnClickListener {
            val selectedBlood = sheet.chipGroupBlood
                .findViewById<Chip>(sheet.chipGroupBlood.checkedChipId)
                ?.text?.toString() ?: "Belum Tahu"
            val updated = MedicalProfile(
                golonganDarah = selectedBlood,
                alergi = sheet.etAllergies.text?.toString().orEmpty(),
                riwayatMedis = sheet.etMedicalNotes.text?.toString().orEmpty(),
            )
            SessionManager.saveMedicalProfile(requireContext(), updated)
            renderAll()
            dialog.dismiss()
            syncProfileToCloud("Kartu Medis Darurat diperbarui")
        }
        dialog.show()
    }

    private fun syncProfileToCloud(localMsg: String) {
        if (!SessionManager.isAuthenticatedWithSupabase(requireContext())) {
            showMessage(localMsg)
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val ok = profileRepository.pushToCloud()
            if (_binding != null) {
                showMessage(if (ok) "$localMsg & tersinkron ke Supabase" else "$localMsg (tersimpan lokal)")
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
}
