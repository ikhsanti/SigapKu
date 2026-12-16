package com.sigapku.app.ui.catatan

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.chip.Chip
import com.sigapku.app.R
import com.sigapku.app.data.model.CatatanKejadian
import com.sigapku.app.databinding.ActivityCatatanFormBinding
import kotlinx.coroutines.launch

// Mengumpulkan input pengguna dan menyimpan catatan kejadian melalui CatatanViewModel.
class CatatanFormActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCatatanFormBinding
    private val viewModel: CatatanViewModel by viewModels()
    private var catatanEdit: CatatanKejadian? = null
    private val catatanId: Long
        get() = intent.getLongExtra(EXTRA_ID, INVALID_ID)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCatatanFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.navigationContentDescription = getString(R.string.catatan_back_accessibility)
        binding.toolbar.applyCatatanStatusBarInset()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnSimpan.setOnClickListener { simpanCatatan() }

        observeViewModel()

        if (catatanId != INVALID_ID) {
            binding.toolbar.setTitle(R.string.catatan_edit_title)
            binding.btnSimpan.setText(R.string.catatan_update)
            binding.btnSimpan.isEnabled = false
            viewModel.muatCatatanUntukEdit(catatanId)
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.formDetailState.collect { state ->
                        when (state) {
                            CatatanFormDetailState.Idle -> Unit
                            CatatanFormDetailState.Loading -> {
                                binding.btnSimpan.isEnabled = false
                            }
                            is CatatanFormDetailState.Loaded -> {
                                if (catatanEdit == null) {
                                    catatanEdit = state.catatan
                                    binding.etJudul.setText(state.catatan.judul)
                                    binding.etLokasi.setText(state.catatan.lokasi.orEmpty())
                                    binding.etDeskripsi.setText(state.catatan.deskripsi.orEmpty())
                                    pilihChip(binding.chipGroupKategori, state.catatan.kategori.orEmpty())
                                    pilihChip(binding.chipGroupBahaya, state.catatan.tingkatBahaya.orEmpty())
                                }
                                binding.btnSimpan.isEnabled =
                                    viewModel.formSubmitState.value !is CatatanFormSubmitState.Saving
                            }
                            is CatatanFormDetailState.Error -> {
                                Toast.makeText(
                                    this@CatatanFormActivity,
                                    state.message,
                                    Toast.LENGTH_SHORT,
                                ).show()
                                finish()
                            }
                        }
                    }
                }
                launch {
                    viewModel.formSubmitState.collect { state ->
                        when (state) {
                            CatatanFormSubmitState.Idle -> {
                                binding.btnSimpan.isEnabled =
                                    catatanId == INVALID_ID || catatanEdit != null
                            }
                            CatatanFormSubmitState.Saving -> {
                                binding.btnSimpan.isEnabled = false
                            }
                            CatatanFormSubmitState.Success -> {
                                setResult(RESULT_OK)
                                finish()
                            }
                            is CatatanFormSubmitState.Error -> {
                                binding.btnSimpan.isEnabled = true
                                Toast.makeText(
                                    this@CatatanFormActivity,
                                    state.message,
                                    Toast.LENGTH_SHORT,
                                ).show()
                                viewModel.consumeFormSubmitError()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun pilihChip(
        chipGroup: com.google.android.material.chip.ChipGroup,
        pilihan: String,
    ) {
        val chip = chipGroup.children
            .filterIsInstance<Chip>()
            .firstOrNull { it.text.toString() == pilihan }
        if (chip != null) {
            chipGroup.check(chip.id)
        }
    }

    private fun simpanCatatan() {
        val judul = binding.etJudul.text?.toString()?.trim().orEmpty()
        val lokasi = binding.etLokasi.text?.toString()?.trim().orEmpty()
        val deskripsi = binding.etDeskripsi.text?.toString()?.trim().orEmpty()

        binding.tilJudul.error = if (judul.isBlank()) getString(R.string.catatan_title_required) else null
        binding.tilLokasi.error = if (lokasi.isBlank()) getString(R.string.catatan_location_required) else null
        binding.tilDeskripsi.error =
            if (deskripsi.isBlank()) getString(R.string.catatan_description_required) else null

        if (judul.isBlank() || lokasi.isBlank() || deskripsi.isBlank()) {
            Toast.makeText(this, R.string.catatan_required_toast, Toast.LENGTH_SHORT).show()
            return
        }

        val selectedKategori = binding.chipGroupKategori
            .findViewById<Chip>(binding.chipGroupKategori.checkedChipId)
        val selectedBahaya = binding.chipGroupBahaya
            .findViewById<Chip>(binding.chipGroupBahaya.checkedChipId)
        if (selectedKategori == null || selectedBahaya == null) {
            Toast.makeText(this, R.string.catatan_selection_required, Toast.LENGTH_SHORT).show()
            return
        }

        if (!viewModel.isOnline()) {
            Toast.makeText(this, R.string.catatan_need_internet, Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.simpanCatatan(
            id = if (catatanId == INVALID_ID) null else catatanId,
            judul = judul,
            kategori = selectedKategori.text.toString(),
            tingkatBahaya = selectedBahaya.text.toString(),
            lokasi = lokasi,
            deskripsi = deskripsi,
        )
    }

    companion object {
        const val EXTRA_ID = "com.sigapku.app.ui.catatan.EXTRA_ID"
        private const val INVALID_ID = -1L
    }
}
