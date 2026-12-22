package com.sigapku.app.ui.gempa

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.sigapku.app.R
import com.sigapku.app.data.remote.BmkgRetrofitClient
import com.sigapku.app.data.remote.GempaItem
import com.sigapku.app.databinding.ActivityGempaBinding
import com.sigapku.app.databinding.BottomSheetGempaDetailBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Menampilkan daftar gempa terkini dari API terbuka BMKG dan detail lokasi di peta.
class GempaActivity : AppCompatActivity() {
    private lateinit var binding: ActivityGempaBinding
    private val gempaAdapter = GempaAdapter(::tampilkanDetailGempa)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.surface_page),
                getColor(R.color.surface_page),
            ),
        )
        binding = ActivityGempaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.navigationContentDescription = getString(R.string.gempa_back_accessibility)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, bars.bottom)
            insets
        }
        binding.toolbar.applyStatusBarInset()
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.rvGempa.layoutManager = LinearLayoutManager(this)
        binding.rvGempa.adapter = gempaAdapter

        binding.swipeRefresh.setOnRefreshListener {
            muatDataGempa(showFullLoading = false)
        }
        binding.btnCobaLagi.setOnClickListener {
            muatDataGempa(showFullLoading = true)
        }

        muatDataGempa(showFullLoading = true)
    }

    private fun muatDataGempa(showFullLoading: Boolean) {
        if (showFullLoading) {
            tampilkanLoading()
        }
        lifecycleScope.launch {
            try {
                val response = BmkgRetrofitClient.bmkgApi.getGempaTerkini()
                if (isFinishing || isDestroyed) return@launch
                val list = response.infoGempa?.gempa.orEmpty()
                gempaAdapter.submitList(list)
                binding.swipeRefresh.isRefreshing = false
                binding.progressLoading.visibility = View.GONE
                binding.layoutError.visibility = View.GONE
                binding.layoutEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                binding.swipeRefresh.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isFinishing || isDestroyed) return@launch
                tampilkanError()
            }
        }
    }

    private fun tampilkanLoading() {
        binding.swipeRefresh.isRefreshing = false
        binding.progressLoading.visibility = View.VISIBLE
        binding.swipeRefresh.visibility = View.GONE
        binding.layoutEmpty.visibility = View.GONE
        binding.layoutError.visibility = View.GONE
    }

    private fun tampilkanError() {
        binding.swipeRefresh.isRefreshing = false
        binding.progressLoading.visibility = View.GONE
        binding.swipeRefresh.visibility = View.GONE
        binding.layoutEmpty.visibility = View.GONE
        binding.layoutError.visibility = View.VISIBLE
    }

    private fun tampilkanDetailGempa(item: GempaItem) {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetGempaDetailBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val fallback = getString(R.string.gempa_data_unavailable)
        val magnitude = item.magnitude?.takeIf { it.isNotBlank() } ?: fallback
        val wilayah = item.wilayah?.takeIf { it.isNotBlank() } ?: fallback
        val waktu = GempaAdapter.formatWaktu(item, fallback)
        val kedalaman = item.kedalaman?.takeIf { it.isNotBlank() } ?: fallback
        val koordinat = GempaAdapter.formatKoordinat(item, fallback)
        val potensi = item.potensi?.takeIf { it.isNotBlank() } ?: fallback

        with(sheetBinding) {
            tvDetailWilayah.text = wilayah
            tvDetailMagnitude.text = getString(R.string.gempa_detail_magnitude, magnitude)
            tvDetailWaktu.text = getString(R.string.gempa_detail_time, waktu)
            tvDetailKedalaman.text = getString(R.string.gempa_detail_depth, kedalaman)
            tvDetailKoordinat.text = getString(R.string.gempa_detail_coordinates, koordinat)
            tvDetailPotensi.text = getString(R.string.gempa_detail_potential, potensi)

            btnLihatPeta.setOnClickListener {
                bukaDiPeta(item.coordinates, wilayah)
            }
            btnTutup.setOnClickListener {
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun bukaDiPeta(coordinates: String?, wilayah: String) {
        val parts = coordinates?.split(",")?.map { it.trim() }
        val lat = parts?.getOrNull(0)?.toDoubleOrNull()
        val lng = parts?.getOrNull(1)?.toDoubleOrNull()
        if (lat == null || lng == null) {
            Toast.makeText(this, R.string.gempa_coordinates_unavailable, Toast.LENGTH_SHORT).show()
            return
        }

        val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(wilayah)})")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
        try {
            startActivity(mapIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.gempa_map_app_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun MaterialToolbar.applyStatusBarInset() {
        val baseHeight = layoutParams.height
        val basePaddingStart = paddingStart
        val basePaddingTop = paddingTop
        val basePaddingEnd = paddingEnd
        val basePaddingBottom = paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
            val statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.updateLayoutParams {
                height = baseHeight + statusBarHeight
            }
            view.setPaddingRelative(
                basePaddingStart,
                basePaddingTop + statusBarHeight,
                basePaddingEnd,
                basePaddingBottom,
            )
            insets
        }
        ViewCompat.requestApplyInsets(this)
    }
}
