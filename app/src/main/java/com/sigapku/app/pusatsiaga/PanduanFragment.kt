package com.sigapku.app.pusatsiaga

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.R
import com.sigapku.app.databinding.FragmentPanduanBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

class PanduanFragment : Fragment() {

    private var _binding: FragmentPanduanBinding? = null
    private val binding get() = _binding!!

    private var sosFlashJob: Job? = null
    private var isFlashActive = false
    private var torchCameraId: String? = null

    private var sirenJob: Job? = null
    private var isSirenActive = false
    private var lastCoordsText: String? = null

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (granted) fetchCurrentGps() else showMessage("Izin lokasi dibutuhkan untuk membaca koordinat GPS.")
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPanduanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        resolveTorchCamera()
        setupToolkitControls()
        renderFirstSteps()
        renderScenarioGuides()
    }

    private fun resolveTorchCamera() {
        val camManager = runCatching {
            requireContext().getSystemService(Context.CAMERA_SERVICE) as CameraManager
        }.getOrNull() ?: return
        torchCameraId = runCatching {
            camManager.cameraIdList.firstOrNull { id ->
                camManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    private fun setupToolkitControls() {
        binding.cardToolFlashlight.setOnClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            if (isFlashActive) stopSosFlashlight() else startSosFlashlight()
        }

        binding.cardToolSiren.setOnClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            if (isSirenActive) stopSiren() else startSiren()
        }

        binding.btnFetchGps.setOnClickListener {
            val fine = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) {
                fetchCurrentGps()
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            }
        }

        binding.btnCopyGps.setOnClickListener {
            val coords = lastCoordsText ?: return@setOnClickListener
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Koordinat Darurat SigapKu", coords))
            showMessage("Koordinat disalin: $coords")
        }
    }

    private fun startSosFlashlight() {
        val camId = torchCameraId
        if (camId == null) {
            showMessage("Perangkat ini tidak memiliki lampu flash kamera.")
            return
        }
        val camManager = requireContext().getSystemService(Context.CAMERA_SERVICE) as CameraManager
        isFlashActive = true
        updateFlashUi(true)

        // Pola SOS Morse: ... (3x200ms) --- (3x600ms) ... (3x200ms)
        val pattern = listOf(
            200L, 200L, 200L, 200L, 200L, 450L,
            600L, 200L, 600L, 200L, 600L, 450L,
            200L, 200L, 200L, 200L, 200L, 1100L,
        )
        sosFlashJob?.cancel()
        sosFlashJob = viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Default) {
            try {
                while (isActive && isFlashActive) {
                    var on = true
                    for (duration in pattern) {
                        if (!isActive || !isFlashActive) break
                        runCatching { camManager.setTorchMode(camId, on) }
                        delay(duration)
                        on = !on
                    }
                }
            } finally {
                runCatching { camManager.setTorchMode(camId, false) }
            }
        }
    }

    private fun stopSosFlashlight() {
        isFlashActive = false
        sosFlashJob?.cancel()
        sosFlashJob = null
        val camId = torchCameraId
        if (camId != null && context != null) {
            runCatching {
                val camManager = requireContext().getSystemService(Context.CAMERA_SERVICE) as CameraManager
                camManager.setTorchMode(camId, false)
            }
        }
        if (_binding != null) updateFlashUi(false)
    }

    private fun updateFlashUi(active: Boolean) {
        val ctx = requireContext()
        binding.cardToolFlashlight.setCardBackgroundColor(
            ctx.getColor(if (active) R.color.toolkit_active_bg else R.color.toolkit_idle_bg),
        )
        val fg = ctx.getColor(if (active) R.color.putih else R.color.hitam_pekat)
        val sub = ctx.getColor(if (active) R.color.putih_85 else R.color.text_secondary)
        binding.ivFlashlightIcon.setColorFilter(ctx.getColor(if (active) R.color.putih else R.color.merah_darurat))
        binding.tvFlashlightLabel.setTextColor(fg)
        binding.tvFlashlightStatus.setTextColor(sub)
        binding.tvFlashlightStatus.text = if (active) "SOS AKTIF • Ketuk Matikan" else "Kode Morse • Mati"
    }

    private fun startSiren() {
        isSirenActive = true
        updateSirenUi(true)
        sirenJob?.cancel()
        sirenJob = viewLifecycleOwner.lifecycleScope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val chunkSamples = sampleRate / 10 // 100ms chunks
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(chunkSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            try {
                track.play()
                val buffer = ShortArray(chunkSamples)
                var phase = 0.0
                var tick = 0
                while (isActive && isSirenActive) {
                    val high = (tick / 4) % 2 == 0
                    val freq = if (high) 2900.0 else 2100.0
                    val step = 2.0 * PI * freq / sampleRate
                    for (i in buffer.indices) {
                        buffer[i] = (sin(phase) * 26000.0).toInt().toShort()
                        phase += step
                        if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    }
                    track.write(buffer, 0, buffer.size)
                    tick++
                }
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun stopSiren() {
        isSirenActive = false
        sirenJob?.cancel()
        sirenJob = null
        if (_binding != null) updateSirenUi(false)
    }

    private fun updateSirenUi(active: Boolean) {
        val ctx = requireContext()
        binding.cardToolSiren.setCardBackgroundColor(
            ctx.getColor(if (active) R.color.toolkit_active_bg else R.color.toolkit_idle_bg),
        )
        val fg = ctx.getColor(if (active) R.color.putih else R.color.hitam_pekat)
        val sub = ctx.getColor(if (active) R.color.putih_85 else R.color.text_secondary)
        binding.ivSirenIcon.setColorFilter(ctx.getColor(if (active) R.color.putih else R.color.merah_darurat))
        binding.tvSirenLabel.setTextColor(fg)
        binding.tvSirenStatus.setTextColor(sub)
        binding.tvSirenStatus.text = if (active) "SIRENE BUNYI • Matikan" else "Peluit Keras • Mati"
    }

    private fun fetchCurrentGps() {
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        binding.tvGpsCoords.text = "Mengambil koordinat GPS..."
        val client = LocationServices.getFusedLocationProviderClient(requireActivity())
        val cts = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
                if (_binding == null) return@addOnSuccessListener
                if (loc != null) {
                    applyCoordinates(loc.latitude, loc.longitude)
                } else {
                    client.lastLocation.addOnSuccessListener { last ->
                        if (_binding == null) return@addOnSuccessListener
                        if (last != null) {
                            applyCoordinates(last.latitude, last.longitude)
                        } else {
                            binding.tvGpsCoords.text = "GPS belum terkunci. Pastikan Lokasi aktif."
                        }
                    }
                }
            }
            .addOnFailureListener {
                if (_binding != null) {
                    binding.tvGpsCoords.text = "Gagal mengambil lokasi GPS."
                }
            }
    }

    private fun applyCoordinates(lat: Double, lng: Double) {
        val formatted = String.format(Locale.US, "%.6f, %.6f", lat, lng)
        lastCoordsText = formatted
        binding.tvGpsCoords.text = formatted
        binding.btnCopyGps.visibility = View.VISIBLE
    }

    private fun renderFirstSteps() {
        val container = binding.llFirstStepsContainer
        container.removeAllViews()
        val ctx = requireContext()
        val dp = resources.displayMetrics.density

        val steps = listOf(
            Triple(getString(R.string.pusat_siaga_step_stay_calm), "Tarik napas 4 detik, nilai situasi sebelum bertindak.", false),
            Triple(getString(R.string.pusat_siaga_step_secure_area), "Menjauh dari api, kaca pecah, arus air, atau kabel listrik.", false),
            Triple(getString(R.string.pusat_siaga_step_call_emergency), "Sampaikan jenis kejadian, lokasi, dan jumlah korban.", true),
            Triple(getString(R.string.pusat_siaga_step_help_safely), "Bantu orang sekitar tanpa membahayakan keselamatan diri.", false),
        )

        steps.forEach { (title, subtitle, hasCallAction) ->
            val card = MaterialCardView(ctx).apply {
                radius = 14f * dp
                cardElevation = 2f * dp
                setCardBackgroundColor(ctx.getColor(R.color.putih))
                strokeColor = ctx.getColor(R.color.card_subtle_stroke)
                strokeWidth = (1 * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = (8 * dp).toInt() }
            }

            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val pad = (12 * dp).toInt()
                setPadding(pad, pad, pad, pad)
            }

            val checkBox = CheckBox(ctx).apply {
                isClickable = false
                isFocusable = false
                buttonTintList = android.content.res.ColorStateList.valueOf(ctx.getColor(R.color.hijau_aman))
            }

            val textCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (6 * dp).toInt()
                }
            }
            val titleView = TextView(ctx).apply {
                text = title
                textSize = 14f
                setTextColor(ctx.getColor(R.color.hitam_pekat))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val subView = TextView(ctx).apply {
                text = subtitle
                textSize = 12f
                setTextColor(ctx.getColor(R.color.text_secondary))
            }
            textCol.addView(titleView)
            textCol.addView(subView)

            row.addView(checkBox)
            row.addView(textCol)

            if (hasCallAction) {
                val dialBtn = MaterialButton(
                    ctx,
                    null,
                    com.google.android.material.R.attr.materialButtonTonalStyle,
                ).apply {
                    text = "112"
                    textSize = 12f
                    minWidth = 0
                    minimumWidth = 0
                    setTextColor(ctx.getColor(R.color.merah_darurat))
                    backgroundTintList = android.content.res.ColorStateList.valueOf(ctx.getColor(R.color.status_danger_bg))
                    setOnClickListener {
                        runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) }
                    }
                }
                row.addView(dialBtn)
            }

            card.setOnClickListener {
                checkBox.isChecked = !checkBox.isChecked
                card.setCardBackgroundColor(
                    ctx.getColor(if (checkBox.isChecked) R.color.status_safe_bg else R.color.putih),
                )
            }

            card.addView(row)
            container.addView(card)
        }
    }

    private fun renderScenarioGuides() {
        val container = binding.llScenarioGuides
        container.removeAllViews()
        val ctx = requireContext()
        val dp = resources.displayMetrics.density

        val scenarios = listOf(
            "Saat Gempa Bumi (Drop, Cover, Hold On)" to listOf(
                "Berlindung di bawah meja kokoh dan lindungi kepala/leher.",
                "Jauhi jendela kaca, lemari tinggi, dan lampu gantung.",
                "Jika di luar ruangan, jauhi gedung, tiang listrik, dan pohon.",
                "Setelah guncangan reda, keluar lewat tangga dan menuju titik kumpul.",
            ),
            "Saat Banjir & Genangan Tinggi" to listOf(
                "Matikan saklar listrik utama dan cabut peralatan elektronik.",
                "Pindahkan dokumen penting dan Tas Siaga ke tempat lebih tinggi.",
                "Jangan berjalan atau berkendara menerobos arus deras.",
                "Evakuasi segera bila air naik cepat atau ada instruksi petugas.",
            ),
            "Saat Kebakaran Ruangan" to listOf(
                "Bunyikan alarm dan beri tahu penghuni lain.",
                "Merunduk di bawah asap dan tutup hidung dengan kain basah.",
                "Gunakan tangga darurat, JANGAN pernah menggunakan lift.",
                "Hubungi pemadam kebakaran 113 setelah berada di area aman.",
            ),
            "Pertolongan Korban Pingsan / Pendarahan" to listOf(
                "Pastikan area aman, lalu cek respons dengan menepuk bahu korban.",
                "Hubungi ambulans 118 segera bila korban tidak merespons.",
                "Untuk luka berdarah, tekan luka dengan kain/kasa bersih secara stabil.",
                "Jangan beri makan/minum pada korban yang tidak sadar penuh.",
            ),
        )

        scenarios.forEach { (header, bullets) ->
            val card = MaterialCardView(ctx).apply {
                radius = 14f * dp
                cardElevation = 2f * dp
                setCardBackgroundColor(ctx.getColor(R.color.putih))
                strokeColor = ctx.getColor(R.color.card_subtle_stroke)
                strokeWidth = (1 * dp).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = (8 * dp).toInt() }
            }

            val wrapper = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                val pad = (14 * dp).toInt()
                setPadding(pad, pad, pad, pad)
            }

            val headerRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val titleView = TextView(ctx).apply {
                text = header
                textSize = 14f
                setTextColor(ctx.getColor(R.color.hitam_pekat))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val chevron = TextView(ctx).apply {
                text = "Lihat ▼"
                textSize = 12f
                setTextColor(ctx.getColor(R.color.merah_darurat))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            headerRow.addView(titleView)
            headerRow.addView(chevron)

            val detailView = TextView(ctx).apply {
                text = bullets.mapIndexed { idx, line -> "${idx + 1}. $line" }.joinToString("\n")
                textSize = 13f
                setTextColor(ctx.getColor(R.color.text_secondary))
                setLineSpacing(4f * dp, 1f)
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = (10 * dp).toInt() }
            }

            card.setOnClickListener {
                val expanded = detailView.visibility == View.VISIBLE
                detailView.visibility = if (expanded) View.GONE else View.VISIBLE
                chevron.text = if (expanded) "Lihat ▼" else "Tutup ▲"
            }

            wrapper.addView(headerRow)
            wrapper.addView(detailView)
            card.addView(wrapper)
            container.addView(card)
        }
    }

    private fun showMessage(msg: String) {
        _binding?.root?.let { Snackbar.make(it, msg, Snackbar.LENGTH_SHORT).show() }
    }

    override fun onPause() {
        super.onPause()
        stopSosFlashlight()
        stopSiren()
    }

    override fun onDestroyView() {
        stopSosFlashlight()
        stopSiren()
        _binding = null
        super.onDestroyView()
    }
}
