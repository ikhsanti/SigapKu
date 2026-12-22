package com.sigapku.app.pusatsiaga

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.sigapku.app.R
import com.sigapku.app.data.model.PeringatanDarurat
import com.sigapku.app.data.repository.PeringatanRepository
import com.sigapku.app.databinding.BottomSheetPeringatanDetailBinding
import com.sigapku.app.databinding.FragmentPeringatanBinding
import com.sigapku.app.databinding.ItemTipStepBinding
import com.sigapku.app.ui.catatan.CatatanFormActivity
import kotlinx.coroutines.launch

class PeringatanFragment : Fragment() {

    private var _binding: FragmentPeringatanBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: PeringatanRepository
    private val adapter = PeringatanAdapter(::showPeringatanDetail)
    private var allItems: List<PeringatanDarurat> = emptyList()
    private var selectedLevel: String = "Semua"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPeringatanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        repository = PeringatanRepository(requireContext())
        binding.rvPeringatan.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPeringatan.adapter = adapter

        binding.swipePeringatan.setOnRefreshListener { loadAlerts() }
        binding.chipGroupLevel.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            selectedLevel = group.findViewById<Chip>(checkedIds.first())?.text?.toString() ?: "Semua"
            applyFilter()
        }
        binding.fabLaporPeringatan.setOnClickListener {
            startActivity(
                Intent(requireContext(), CatatanFormActivity::class.java)
                    .putExtra(CatatanFormActivity.EXTRA_PUBLISH_ALERT_DEFAULT, true),
            )
        }

        loadAlerts()
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized && _binding != null) {
            loadAlerts()
        }
    }

    private fun loadAlerts() {
        binding.swipePeringatan.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            val result = repository.loadPeringatan()
            if (_binding == null) return@launch
            binding.swipePeringatan.isRefreshing = false
            allItems = result.items
            (activity as? PusatSiagaActivity)?.updateAlertBadge(allItems.size)

            val ctx = requireContext()
            when {
                result.fromCloud -> {
                    binding.tvPeringatanSyncStatus.text = "Live • Tersinkron Supabase & BMKG (${allItems.size} peringatan)"
                    binding.tvPeringatanSyncStatus.setBackgroundColor(ctx.getColor(R.color.status_safe_bg))
                    binding.tvPeringatanSyncStatus.setTextColor(ctx.getColor(R.color.status_safe_text))
                }
                !result.isOffline -> {
                    binding.tvPeringatanSyncStatus.text = "Live BMKG • (${allItems.size} peringatan aktif)"
                    binding.tvPeringatanSyncStatus.setBackgroundColor(ctx.getColor(R.color.status_info_bg))
                    binding.tvPeringatanSyncStatus.setTextColor(ctx.getColor(R.color.status_info_text))
                }
                else -> {
                    binding.tvPeringatanSyncStatus.text = "Mode Offline • Menampilkan data tersimpan lokal"
                    binding.tvPeringatanSyncStatus.setBackgroundColor(ctx.getColor(R.color.status_warn_bg))
                    binding.tvPeringatanSyncStatus.setTextColor(ctx.getColor(R.color.status_warn_text))
                }
            }
            applyFilter()
        }
    }

    private fun applyFilter() {
        val filtered = if (selectedLevel == "Semua") {
            allItems
        } else {
            allItems.filter { it.tingkat.equals(selectedLevel, ignoreCase = true) }
        }
        adapter.submitList(filtered)
        binding.tvPeringatanEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showPeringatanDetail(item: PeringatanDarurat) {
        val ctx = requireContext()
        val dialog = BottomSheetDialog(ctx)
        val sheet = BottomSheetPeringatanDetailBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val (bgRes, textRes) = when (item.tingkat) {
            "Awas" -> R.color.merah_darurat to R.color.putih
            "Siaga" -> R.color.oranye_siaga to R.color.putih
            else -> R.color.danger_medium to R.color.hitam_pekat
        }
        sheet.tvDetailBadge.text = item.tingkat.uppercase()
        sheet.tvDetailBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, bgRes))
        sheet.tvDetailBadge.setTextColor(ContextCompat.getColor(ctx, textRes))
        sheet.tvDetailSource.text = item.sumber
        sheet.tvDetailTitle.text = item.judul
        sheet.tvDetailRegion.text = "Wilayah: ${item.wilayah}"
        sheet.tvDetailDescription.text = item.deskripsi

        val steps = item.langkahList().ifEmpty {
            listOf("Tetap tenang dan ikuti arahan petugas resmi setempat.", "Siapkan Tas Siaga Bencana.")
        }
        sheet.llDetailSteps.removeAllViews()
        steps.forEach { stepText ->
            val rowBinding = ItemTipStepBinding.inflate(layoutInflater, sheet.llDetailSteps, false)
            rowBinding.root.text = stepText
            sheet.llDetailSteps.addView(rowBinding.root)
        }

        val hasCoords = item.latitude != null && item.longitude != null
        sheet.btnDetailMap.visibility = if (hasCoords) View.VISIBLE else View.GONE
        sheet.btnDetailMap.setOnClickListener {
            val lat = item.latitude ?: return@setOnClickListener
            val lng = item.longitude ?: return@setOnClickListener
            val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(item.wilayah)})")
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(ctx, R.string.gempa_map_app_unavailable, Toast.LENGTH_SHORT).show()
            }
        }

        sheet.btnDetailShare.setOnClickListener {
            val shareText = buildString {
                append("[PERINGATAN ${item.tingkat.uppercase()} - SIGAPKU]\n")
                append("${item.judul}\n")
                append("Wilayah: ${item.wilayah}\n")
                append("Sumber: ${item.sumber}\n\n")
                append("${item.deskripsi}\n\n")
                append("Langkah Aman:\n")
                steps.forEach { append("$it\n") }
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(intent, "Bagikan Peringatan Darurat"))
        }

        dialog.show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
