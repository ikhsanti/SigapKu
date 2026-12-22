package com.sigapku.app.pusatsiaga

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.R
import com.sigapku.app.SessionManager
import com.sigapku.app.TasSiagaActivity
import com.sigapku.app.data.repository.TasSiagaRepository
import com.sigapku.app.databinding.FragmentPerlengkapanBinding
import kotlinx.coroutines.launch

class PerlengkapanFragment : Fragment() {

    private var _binding: FragmentPerlengkapanBinding? = null
    private val binding get() = _binding!!
    private lateinit var tasSiagaRepository: TasSiagaRepository
    private lateinit var perlengkapanAdapter: PerlengkapanAdapter
    private var selectedCategory: String = "Semua"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPerlengkapanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tasSiagaRepository = TasSiagaRepository(requireContext())
        perlengkapanAdapter = PerlengkapanAdapter(::showItemDialog)
        binding.rvPerlengkapan.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvPerlengkapan.adapter = perlengkapanAdapter

        selectedCategory = getString(R.string.perlengkapan_filter_all)
        binding.chipGroupPerlengkapan.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            selectedCategory = group.findViewById<Chip>(checkedIds.first())
                ?.text?.toString() ?: getString(R.string.perlengkapan_filter_all)
            renderList()
        }

        renderList()
    }

    override fun onResume() {
        super.onResume()
        if (_binding != null && ::perlengkapanAdapter.isInitialized) {
            renderList()
        }
    }

    private fun renderList() {
        val checkedKeys = SessionManager.getTasSiagaChecked(requireContext())
        val all = createCatalog(checkedKeys)
        val filtered = if (selectedCategory == getString(R.string.perlengkapan_filter_all)) {
            all
        } else {
            all.filter { it.kategori == selectedCategory }
        }
        perlengkapanAdapter.submitList(filtered)
        binding.tvPerlengkapanEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showItemDialog(item: PerlengkapanModel) {
        val toggleLabel = if (item.sudahSiap) "Tandai Belum Siap" else "Tandai Siap di Tas Siaga"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(item.nama)
            .setMessage("${item.keterangan}\n\nKategori: ${item.kategori}\nStatus: ${if (item.sudahSiap) "Sudah siap di Tas Siaga ✓" else "Belum disiapkan"}")
            .setPositiveButton(toggleLabel) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val synced = tasSiagaRepository.setItemCheckedByNameOrKey(
                        itemKey = item.key,
                        nama = item.nama,
                        keterangan = item.keterangan,
                        kategori = mapToTasCategory(item.kategori),
                        checked = !item.sudahSiap,
                    )
                    if (_binding == null) return@launch
                    renderList()
                    val statusMsg = if (!item.sudahSiap) "${item.nama} ditandai siap di Tas Siaga!" else "${item.nama} dibatalkan dari Tas Siaga."
                    val suffix = if (synced) " (Cloud)" else ""
                    Snackbar.make(binding.root, "$statusMsg$suffix", Snackbar.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton("Buka Tas Siaga") { _, _ ->
                startActivity(Intent(requireContext(), TasSiagaActivity::class.java))
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun mapToTasCategory(cat: String): String = when (cat) {
        getString(R.string.perlengkapan_filter_first_aid) -> getString(R.string.tas_siaga_cat_first_aid)
        getString(R.string.perlengkapan_filter_lighting),
        getString(R.string.perlengkapan_filter_communication) -> getString(R.string.tas_siaga_cat_lighting_comm)
        getString(R.string.perlengkapan_filter_documents) -> getString(R.string.tas_siaga_cat_documents)
        else -> getString(R.string.tas_siaga_cat_food_water)
    }

    private fun createCatalog(checkedKeys: Set<String>): List<PerlengkapanModel> {
        val p3k = getString(R.string.perlengkapan_filter_first_aid)
        val light = getString(R.string.perlengkapan_filter_lighting)
        val comm = getString(R.string.perlengkapan_filter_communication)
        val doc = getString(R.string.perlengkapan_filter_documents)
        val basic = getString(R.string.perlengkapan_category_basic)

        fun item(key: String, nameRes: Int, cat: String, descRes: Int, icon: Int, bg: Int) =
            PerlengkapanModel(
                key = key,
                nama = getString(nameRes),
                kategori = cat,
                keterangan = getString(descRes),
                iconRes = icon,
                tintBgRes = bg,
                sudahSiap = key in checkedKeys,
            )

        return listOf(
            item("air_minum", R.string.perlengkapan_air, basic, R.string.perlengkapan_desc_water, R.drawable.ic_menu_bag, R.color.brand_tint_soft),
            item("makanan_instan", R.string.perlengkapan_food, basic, R.string.perlengkapan_desc_food, R.drawable.ic_menu_bag, R.color.brand_tint_soft),
            item("kotak_p3k", R.string.perlengkapan_first_aid, p3k, R.string.perlengkapan_desc_first_aid, R.drawable.ic_medical_card, R.color.brand_tint_soft),
            item("obat_pribadi", R.string.perlengkapan_medicine, p3k, R.string.perlengkapan_desc_medicine, R.drawable.ic_medical_card, R.color.brand_tint_soft),
            item("masker", R.string.perlengkapan_mask, p3k, R.string.perlengkapan_desc_mask, R.drawable.ic_shield_check, R.color.brand_tint_soft),
            item("senter", R.string.perlengkapan_flashlight, light, R.string.perlengkapan_desc_flashlight, R.drawable.ic_flashlight, R.color.brand_tint_soft),
            item("baterai_cadangan", R.string.perlengkapan_batteries, light, R.string.perlengkapan_desc_batteries, R.drawable.ic_flashlight, R.color.brand_tint_soft),
            item("power_bank", R.string.perlengkapan_power_bank, comm, R.string.perlengkapan_desc_power_bank, R.drawable.ic_phone_red, R.color.brand_tint_soft),
            item("radio_portabel", R.string.perlengkapan_radio, comm, R.string.perlengkapan_desc_radio, R.drawable.ic_siren, R.color.brand_tint_soft),
            item("peluit", R.string.perlengkapan_whistle, comm, R.string.perlengkapan_desc_whistle, R.drawable.ic_siren, R.color.brand_tint_soft),
            item("dokumen_penting", R.string.perlengkapan_documents, doc, R.string.perlengkapan_desc_documents, R.drawable.ic_tab_panduan, R.color.brand_tint_soft),
            item("uang_tunai", R.string.perlengkapan_cash, doc, R.string.perlengkapan_desc_cash, R.drawable.ic_tab_panduan, R.color.brand_tint_soft),
            item("selimut_darurat", R.string.perlengkapan_blanket, p3k, R.string.perlengkapan_desc_blanket, R.drawable.ic_shield_check, R.color.brand_tint_soft),
            item("jas_hujan", R.string.perlengkapan_raincoat, basic, R.string.perlengkapan_desc_raincoat, R.drawable.ic_menu_bag, R.color.brand_tint_soft),
            item("pakaian_ganti", R.string.perlengkapan_clothes, basic, R.string.perlengkapan_desc_clothes, R.drawable.ic_menu_bag, R.color.brand_tint_soft),
            item("peta_evakuasi", R.string.perlengkapan_evacuation_map, doc, R.string.perlengkapan_desc_evacuation_map, R.drawable.ic_gps, R.color.brand_tint_soft),
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
