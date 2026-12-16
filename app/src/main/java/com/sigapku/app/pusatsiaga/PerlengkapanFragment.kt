package com.sigapku.app.pusatsiaga

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.sigapku.app.databinding.FragmentPerlengkapanBinding
import com.google.android.material.chip.Chip

class PerlengkapanFragment : Fragment() {

    private var _binding: FragmentPerlengkapanBinding? = null
    private val binding get() = _binding!!
    private lateinit var perlengkapan: List<PerlengkapanModel>
    private lateinit var perlengkapanAdapter: PerlengkapanAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPerlengkapanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        perlengkapan = createPerlengkapan()
        perlengkapanAdapter = PerlengkapanAdapter { item ->
            Toast.makeText(
                requireContext(),
                getString(com.sigapku.app.R.string.perlengkapan_selected, item.nama),
                Toast.LENGTH_SHORT,
            ).show()
        }
        binding.rvPerlengkapan.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvPerlengkapan.setHasFixedSize(true)
        binding.rvPerlengkapan.adapter = perlengkapanAdapter
        perlengkapanAdapter.submitList(perlengkapan)

        binding.chipGroupPerlengkapan.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val selectedCategory = group.findViewById<Chip>(checkedIds.first())
                ?.text
                ?.toString()
                ?: getString(com.sigapku.app.R.string.perlengkapan_filter_all)
            val filteredList = if (selectedCategory == getString(com.sigapku.app.R.string.perlengkapan_filter_all)) {
                perlengkapan
            } else {
                perlengkapan.filter { it.kategori == selectedCategory }
            }
            perlengkapanAdapter.submitList(filteredList)
            binding.tvPerlengkapanEmpty.visibility =
                if (filteredList.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun createPerlengkapan() = listOf(
        perlengkapan(com.sigapku.app.R.string.perlengkapan_air, com.sigapku.app.R.string.perlengkapan_category_basic, com.sigapku.app.R.string.perlengkapan_desc_water, "air-minum-siaga"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_first_aid, com.sigapku.app.R.string.perlengkapan_filter_first_aid, com.sigapku.app.R.string.perlengkapan_desc_first_aid, "kotak-p3k-darurat"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_flashlight, com.sigapku.app.R.string.perlengkapan_filter_lighting, com.sigapku.app.R.string.perlengkapan_desc_flashlight, "senter-evakuasi"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_power_bank, com.sigapku.app.R.string.perlengkapan_filter_communication, com.sigapku.app.R.string.perlengkapan_desc_power_bank, "power-bank-siaga"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_radio, com.sigapku.app.R.string.perlengkapan_filter_communication, com.sigapku.app.R.string.perlengkapan_desc_radio, "radio-portabel-bencana"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_whistle, com.sigapku.app.R.string.perlengkapan_filter_communication, com.sigapku.app.R.string.perlengkapan_desc_whistle, "peluit-evakuasi"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_mask, com.sigapku.app.R.string.perlengkapan_filter_first_aid, com.sigapku.app.R.string.perlengkapan_desc_mask, "masker-perlindungan"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_blanket, com.sigapku.app.R.string.perlengkapan_filter_first_aid, com.sigapku.app.R.string.perlengkapan_desc_blanket, "selimut-darurat"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_raincoat, com.sigapku.app.R.string.perlengkapan_category_general, com.sigapku.app.R.string.perlengkapan_desc_raincoat, "jas-hujan-evakuasi"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_food, com.sigapku.app.R.string.perlengkapan_category_basic, com.sigapku.app.R.string.perlengkapan_desc_food, "makanan-instan-siaga"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_medicine, com.sigapku.app.R.string.perlengkapan_filter_first_aid, com.sigapku.app.R.string.perlengkapan_desc_medicine, "obat-pribadi-darurat"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_documents, com.sigapku.app.R.string.perlengkapan_filter_documents, com.sigapku.app.R.string.perlengkapan_desc_documents, "dokumen-penting-keluarga"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_rope, com.sigapku.app.R.string.perlengkapan_category_general, com.sigapku.app.R.string.perlengkapan_desc_rope, "tali-serbaguna-siaga"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_lighter, com.sigapku.app.R.string.perlengkapan_category_general, com.sigapku.app.R.string.perlengkapan_desc_lighter, "korek-tahan-air"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_cash, com.sigapku.app.R.string.perlengkapan_filter_documents, com.sigapku.app.R.string.perlengkapan_desc_cash, "uang-tunai-bencana"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_clothes, com.sigapku.app.R.string.perlengkapan_category_general, com.sigapku.app.R.string.perlengkapan_desc_clothes, "pakaian-ganti-evakuasi"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_gloves, com.sigapku.app.R.string.perlengkapan_filter_first_aid, com.sigapku.app.R.string.perlengkapan_desc_gloves, "sarung-tangan-p3k"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_spare_power_bank, com.sigapku.app.R.string.perlengkapan_filter_communication, com.sigapku.app.R.string.perlengkapan_desc_spare_power_bank, "powerbank-cadangan-darurat"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_batteries, com.sigapku.app.R.string.perlengkapan_filter_lighting, com.sigapku.app.R.string.perlengkapan_desc_batteries, "baterai-cadangan-senter"),
        perlengkapan(com.sigapku.app.R.string.perlengkapan_evacuation_map, com.sigapku.app.R.string.perlengkapan_filter_documents, com.sigapku.app.R.string.perlengkapan_desc_evacuation_map, "peta-jalur-evakuasi"),
    )

    private fun perlengkapan(
        nameRes: Int,
        categoryRes: Int,
        descriptionRes: Int,
        seed: String,
    ) = PerlengkapanModel(
        nama = getString(nameRes),
        kategori = getString(categoryRes),
        keterangan = getString(descriptionRes),
        imageUrl = "https://picsum.photos/seed/$seed/400/300",
    )

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
