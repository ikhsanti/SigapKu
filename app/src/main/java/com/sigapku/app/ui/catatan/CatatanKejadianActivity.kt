package com.sigapku.app.ui.catatan

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.R
import com.sigapku.app.data.model.CatatanKejadian
import com.sigapku.app.databinding.ActivityCatatanKejadianBinding
import kotlinx.coroutines.launch

// Menampilkan daftar catatan kejadian dan mendelegasikan aksi ke CatatanViewModel.
class CatatanKejadianActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCatatanKejadianBinding
    private val viewModel: CatatanViewModel by viewModels()
    private var offlineSnackbarShown = false
    private var fullList: List<CatatanKejadian> = emptyList()
    private var selectedCategoryFilter: String = "Semua"

    private val formLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            viewModel.muatCatatan(showLoading = false)
        }
    }

    private val catatanAdapter = CatatanAdapter(
        onDelete = ::hapusCatatan,
        onEdit = ::editCatatan,
        onClickDetail = ::tampilkanDetailCatatan,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.surface_page),
                getColor(R.color.surface_page),
            ),
        )
        binding = ActivityCatatanKejadianBinding.inflate(layoutInflater)
        setContentView(binding.root)
        offlineSnackbarShown = savedInstanceState?.getBoolean(KEY_OFFLINE_SNACKBAR_SHOWN) == true

        binding.toolbar.navigationContentDescription = getString(R.string.catatan_back_accessibility)
        binding.root.applyNavigationAndImeBottomInset()
        binding.toolbar.applyCatatanStatusBarInset()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvCatatan.layoutManager = LinearLayoutManager(this)
        binding.rvCatatan.adapter = catatanAdapter
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.muatCatatan(showLoading = false)
        }
        binding.btnCobaLagi.setOnClickListener {
            viewModel.muatCatatan(showLoading = true)
        }
        binding.fabTambah.setOnClickListener {
            if (!viewModel.isOnline()) {
                tampilkanPesanOffline()
                return@setOnClickListener
            }
            formLauncher.launch(Intent(this, CatatanFormActivity::class.java))
        }
        binding.chipGroupFilterCatatan.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            selectedCategoryFilter = group.findViewById<com.google.android.material.chip.Chip>(checkedIds.first())
                ?.text?.toString() ?: "Semua"
            terapkanFilterKategori()
        }

        observeViewModel()

        if (savedInstanceState == null) {
            viewModel.muatCatatan(showLoading = true)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_OFFLINE_SNACKBAR_SHOWN, offlineSnackbarShown)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        renderState(state)
                    }
                }
                launch {
                    viewModel.actionMessage.collect { message ->
                        Toast.makeText(this@CatatanKejadianActivity, message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun renderState(state: CatatanUiState) {
        when (state) {
            CatatanUiState.Loading -> tampilkanLoading()
            is CatatanUiState.Success -> {
                fullList = state.list
                terapkanFilterKategori()
                binding.swipeRefresh.isRefreshing = false
                binding.progressLoading.visibility = View.GONE
                binding.layoutError.visibility = View.GONE
                if (state.isOffline) {
                    if (!offlineSnackbarShown) {
                        offlineSnackbarShown = true
                        Snackbar.make(
                            binding.root,
                            R.string.catatan_offline_mode,
                            Snackbar.LENGTH_LONG,
                        ).show()
                    }
                } else {
                    offlineSnackbarShown = false
                }
            }
            CatatanUiState.Empty -> {
                offlineSnackbarShown = false
                fullList = emptyList()
                catatanAdapter.submitList(emptyList())
                binding.swipeRefresh.isRefreshing = false
                binding.progressLoading.visibility = View.GONE
                binding.layoutError.visibility = View.GONE
                binding.layoutEmpty.visibility = View.VISIBLE
                binding.swipeRefresh.visibility = View.GONE
            }
            CatatanUiState.Error -> tampilkanError()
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

    private fun tampilkanPesanOffline() {
        Snackbar.make(binding.root, R.string.catatan_need_internet, Snackbar.LENGTH_SHORT).show()
    }

    private fun hapusCatatan(catatan: CatatanKejadian) {
        if (!viewModel.isOnline()) {
            tampilkanPesanOffline()
            return
        }
        viewModel.hapusCatatan(catatan.id)
    }

    private fun terapkanFilterKategori() {
        val filtered = if (selectedCategoryFilter == "Semua") {
            fullList
        } else {
            fullList.filter { it.kategori.equals(selectedCategoryFilter, ignoreCase = true) }
        }
        catatanAdapter.submitList(filtered)
        binding.layoutEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.swipeRefresh.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun tampilkanDetailCatatan(catatan: CatatanKejadian) {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val sheet = com.sigapku.app.databinding.BottomSheetCatatanDetailBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val lokasi = catatan.lokasi.orEmpty().ifBlank { "Tidak disebutkan" }
        sheet.tvCatatanDetailKategori.text = catatan.kategori.orEmpty().ifBlank { "Lainnya" }
        sheet.tvCatatanDetailBahaya.text = catatan.tingkatBahaya.orEmpty().ifBlank { "Sedang" }
        sheet.tvCatatanDetailJudul.text = catatan.judul
        sheet.tvCatatanDetailLokasi.text = "Lokasi: $lokasi"
        sheet.tvCatatanDetailDeskripsi.text = catatan.deskripsi.orEmpty()

        sheet.btnCatatanDetailMap.setOnClickListener {
            val uri = android.net.Uri.parse("geo:0,0?q=${android.net.Uri.encode(lokasi)}")
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        }
        sheet.btnCatatanDetailEdit.setOnClickListener {
            dialog.dismiss()
            editCatatan(catatan)
        }
        sheet.btnCatatanDetailShare.setOnClickListener {
            val text = "[CATATAN KEJADIAN SIGAPKU]\n${catatan.judul}\nKategori: ${catatan.kategori.orEmpty()} (${catatan.tingkatBahaya.orEmpty()})\nLokasi: $lokasi\n\n${catatan.deskripsi.orEmpty()}"
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            startActivity(Intent.createChooser(share, "Bagikan Catatan Kejadian"))
        }
        dialog.show()
    }

    private fun editCatatan(catatan: CatatanKejadian) {
        if (!viewModel.isOnline()) {
            tampilkanPesanOffline()
            return
        }
        formLauncher.launch(
            Intent(this, CatatanFormActivity::class.java)
                .putExtra(CatatanFormActivity.EXTRA_ID, catatan.id),
        )
    }

    private companion object {
        const val KEY_OFFLINE_SNACKBAR_SHOWN = "offline_snackbar_shown"
    }
}
