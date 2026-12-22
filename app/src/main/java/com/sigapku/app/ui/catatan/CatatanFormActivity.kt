package com.sigapku.app.ui.catatan

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.chip.Chip
import com.sigapku.app.R
import com.sigapku.app.data.model.CatatanKejadian
import com.sigapku.app.data.repository.PeringatanRepository
import com.sigapku.app.databinding.ActivityCatatanFormBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// Mengumpulkan input pengguna, mendukung auto-GPS, dan opsional menerbitkan ke Peringatan Dini Pusat Siaga.
class CatatanFormActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCatatanFormBinding
    private val viewModel: CatatanViewModel by viewModels()
    private var catatanEdit: CatatanKejadian? = null
    private var capturedLat: Double? = null
    private var capturedLng: Double? = null
    private val catatanId: Long
        get() = intent.getLongExtra(EXTRA_ID, INVALID_ID)

    private val gpsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
            val granted = res[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                res[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (granted) fetchGpsLocation() else {
                Toast.makeText(this, "Izin lokasi diperlukan untuk mengambil alamat GPS", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.surface_page),
                getColor(R.color.surface_page),
            ),
        )
        binding = ActivityCatatanFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.navigationContentDescription = getString(R.string.catatan_back_accessibility)
        binding.root.applyNavigationAndImeBottomInset()
        binding.toolbar.applyCatatanStatusBarInset()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnSimpan.setOnClickListener { simpanCatatan() }
        binding.btnAutoGps.setOnClickListener { requestGpsLocation() }

        observeViewModel()

        if (catatanId != INVALID_ID) {
            binding.toolbar.setTitle(R.string.catatan_edit_title)
            binding.btnSimpan.setText(R.string.catatan_update)
            binding.btnSimpan.isEnabled = false
            binding.cardPublishAlert.visibility = View.GONE
            viewModel.muatCatatanUntukEdit(catatanId)
        } else {
            val defaultAlert = intent.getBooleanExtra(EXTRA_PUBLISH_ALERT_DEFAULT, false)
            binding.switchPublishAlert.isChecked = defaultAlert
        }
    }

    private fun requestGpsLocation() {
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            fetchGpsLocation()
        } else {
            gpsPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    private fun fetchGpsLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        binding.btnAutoGps.isEnabled = false
        binding.btnAutoGps.text = "Mengambil lokasi GPS..."
        val client = LocationServices.getFusedLocationProviderClient(this)
        val cts = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    applyLocation(loc.latitude, loc.longitude)
                } else {
                    client.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            applyLocation(last.latitude, last.longitude)
                        } else {
                            resetGpsButton()
                            Toast.makeText(this, "GPS belum terkunci. Coba lagi atau ketik manual.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .addOnFailureListener {
                resetGpsButton()
                Toast.makeText(this, "Gagal membaca lokasi GPS.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun applyLocation(lat: Double, lng: Double) {
        capturedLat = lat
        capturedLng = lng
        lifecycleScope.launch {
            val label = withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    val list = Geocoder(this@CatatanFormActivity, Locale.forLanguageTag("id-ID")).getFromLocation(lat, lng, 1)
                    val addr = list?.firstOrNull()
                    listOfNotNull(addr?.subLocality, addr?.locality, addr?.subAdminArea)
                        .distinct()
                        .joinToString(", ")
                        .takeIf { it.isNotBlank() }
                }.getOrNull()
            } ?: String.format(Locale.US, "%.5f, %.5f", lat, lng)

            if (isFinishing || isDestroyed) return@launch
            binding.etLokasi.setText(label)
            binding.tilLokasi.error = null
            resetGpsButton()
        }
    }

    private fun resetGpsButton() {
        binding.btnAutoGps.isEnabled = true
        binding.btnAutoGps.text = "Gunakan Lokasi GPS Saat Ini"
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
                                if (catatanId == INVALID_ID && binding.switchPublishAlert.isChecked) {
                                    publishToPeringatanAndFinish()
                                } else {
                                    val msg = if (catatanId == INVALID_ID) {
                                        "Catatan kejadian berhasil disimpan"
                                    } else {
                                        "Catatan kejadian berhasil diperbarui"
                                    }
                                    Toast.makeText(this@CatatanFormActivity, msg, Toast.LENGTH_SHORT).show()
                                    setResult(RESULT_OK)
                                    finish()
                                }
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

    private fun publishToPeringatanAndFinish() {
        val judul = binding.etJudul.text?.toString()?.trim().orEmpty()
        val lokasi = binding.etLokasi.text?.toString()?.trim().orEmpty()
        val deskripsi = binding.etDeskripsi.text?.toString()?.trim().orEmpty()
        val kategori = binding.chipGroupKategori
            .findViewById<Chip>(binding.chipGroupKategori.checkedChipId)?.text?.toString().orEmpty()
        val bahaya = binding.chipGroupBahaya
            .findViewById<Chip>(binding.chipGroupBahaya.checkedChipId)?.text?.toString().orEmpty()

        lifecycleScope.launch {
            val res = PeringatanRepository(this@CatatanFormActivity).publishPeringatan(
                judul = judul,
                deskripsi = deskripsi,
                tingkatBahaya = bahaya,
                wilayah = lokasi,
                kategori = kategori,
                latitude = capturedLat,
                longitude = capturedLng,
            )
            if (res.isSuccess) {
                Toast.makeText(
                    this@CatatanFormActivity,
                    "Catatan disimpan & diterbitkan ke Peringatan Dini!",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(
                    this@CatatanFormActivity,
                    "Catatan tersimpan, namun gagal terbit ke Peringatan Dini.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            setResult(RESULT_OK)
            finish()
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

        binding.tilJudul.error = when {
            judul.isBlank() -> getString(R.string.catatan_title_required)
            judul.length < 3 -> "Judul kejadian minimal 3 karakter"
            else -> null
        }
        binding.tilLokasi.error = when {
            lokasi.isBlank() -> getString(R.string.catatan_location_required)
            lokasi.length < 2 -> "Lokasi kejadian minimal 2 karakter"
            else -> null
        }
        binding.tilDeskripsi.error =
            if (deskripsi.isBlank()) getString(R.string.catatan_description_required) else null

        if (binding.tilJudul.error != null ||
            binding.tilLokasi.error != null ||
            binding.tilDeskripsi.error != null
        ) {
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
        const val EXTRA_PUBLISH_ALERT_DEFAULT = "com.sigapku.app.ui.catatan.EXTRA_PUBLISH_ALERT_DEFAULT"
        private const val INVALID_ID = -1L
    }
}
