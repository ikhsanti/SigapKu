package com.sigapku.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.databinding.BottomSheetEmergencyNumbersBinding
import com.sigapku.app.databinding.BottomSheetSosCountdownBinding
import com.sigapku.app.databinding.FragmentBerandaBinding
import com.sigapku.app.pusatsiaga.PusatSiagaActivity
import com.sigapku.app.ui.catatan.CatatanKejadianActivity
import java.util.Locale

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!
    private lateinit var kategoriAdapter: KategoriAdapter
    private lateinit var viewModel: BerandaViewModel
    private var updatingChips = false
    private var hasAnimatedHomeMenu = false
    private var sosTimer: CountDownTimer? = null

    private val locationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (granted) shareEmergencyLocation() else showPermissionDeniedExplanation()
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentBerandaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[BerandaViewModel::class.java]
        binding.tvHomeGreeting.text = getString(
            R.string.home_greeting,
            SessionManager.getDisplayName(requireContext()),
        )
        binding.chipEmergencyHotline.contentDescription = getString(
            R.string.emergency_hotline_description,
            getString(R.string.emergency_hotline_numbers),
        )
        binding.chipEmergencyHotline.setOnClickListener { showEmergencyNumberPicker() }

        kategoriAdapter = KategoriAdapter(::openDetail)
        binding.rvEmergencyCategories.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEmergencyCategories.adapter = kategoriAdapter

        binding.homeScrollView.setOnScrollChangeListener(
            NestedScrollView.OnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                if (scrollY > oldScrollY) binding.fabSos.shrink()
                else if (scrollY < oldScrollY) binding.fabSos.extend()
            },
        )

        setupHomeMenu()
        setupFilters()
        viewModel.uiState.observe(viewLifecycleOwner, ::render)
        viewModel.setKategori(getKategoriData())

        binding.fabSos.setOnClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            showSosCountdownSheet()
        }
        binding.btnResetFilter.setOnClickListener { resetFilters() }
        binding.btnEmptyResetFilter.setOnClickListener { resetFilters() }

        refreshReadinessDashboard()
    }

    override fun onResume() {
        super.onResume()
        refreshHomeState()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) refreshHomeState()
    }

    private fun refreshHomeState() {
        if (_binding != null) {
            binding.tvHomeGreeting.text = getString(
                R.string.home_greeting,
                SessionManager.getDisplayName(requireContext()),
            )
            refreshReadinessDashboard()
        }
    }

    private fun refreshReadinessDashboard() {
        val ctx = requireContext()
        val summary = SessionManager.calculateReadiness(ctx)

        binding.tvReadinessPercent.text = "${summary.scorePercent}%"
        binding.tvReadinessBadge.text = summary.statusLabel
        binding.progressReadiness.setProgressCompat(summary.scorePercent, true)
        binding.tvReadinessAction.text = summary.nextActionText

        val statusColor = when {
            summary.scorePercent >= 80 -> R.color.hijau_aman
            summary.scorePercent >= 45 -> R.color.oranye_siaga
            else -> R.color.merah_darurat
        }
        val colorVal = ContextCompat.getColor(ctx, statusColor)
        binding.tvReadinessBadge.backgroundTintList = ColorStateList.valueOf(colorVal)
        binding.progressReadiness.setIndicatorColor(colorVal)

        binding.tvMenuGoBagSub.text = "${summary.bagChecked}/${summary.bagTotal} item siap"
        binding.tvMenuTipsSub.text = "${summary.tipsLearned}/${summary.tipsTotal} dipelajari"

        binding.cardReadiness.setOnClickListener {
            when (summary.nextAction) {
                ReadinessAction.OPEN_TAS_SIAGA ->
                    startActivity(Intent(ctx, TasSiagaActivity::class.java))
                ReadinessAction.OPEN_PROFIL -> {
                    val dest = if (summary.contactsCount == 0) R.id.navigation_contacts else R.id.navigation_profile
                    (activity as? MainActivity)?.openNavigationTab(dest)
                }
                ReadinessAction.OPEN_TIPS ->
                    startActivity(Intent(ctx, TipsSiagaActivity::class.java))
                ReadinessAction.ALL_READY ->
                    startActivity(Intent(ctx, TasSiagaActivity::class.java))
            }
        }
    }

    private fun setupHomeMenu() {
        val cards = listOf(
            binding.menuCardPusatSiaga,
            binding.menuCardGoBag,
            binding.menuCardTips,
            binding.menuCardCatatanKejadian,
        )
        if (!hasAnimatedHomeMenu) {
            cards.forEachIndexed { index, card ->
                card.alpha = 0f
                card.translationY = resources.displayMetrics.density * 8f
                card.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(index * 40L)
                    .setDuration(220L)
                    .start()
            }
            hasAnimatedHomeMenu = true
        }

        binding.menuCardPusatSiaga.setOnClickListener {
            startActivity(Intent(requireContext(), PusatSiagaActivity::class.java))
        }
        binding.menuCardGoBag.setOnClickListener {
            startActivity(Intent(requireContext(), TasSiagaActivity::class.java))
        }
        binding.menuCardTips.setOnClickListener {
            startActivity(Intent(requireContext(), TipsSiagaActivity::class.java))
        }
        binding.menuCardCatatanKejadian.setOnClickListener {
            startActivity(Intent(requireContext(), CatatanKejadianActivity::class.java))
        }
    }

    private fun showEmergencyNumberPicker() {
        val dialog = BottomSheetDialog(requireContext())
        val pickerBinding = BottomSheetEmergencyNumbersBinding.inflate(layoutInflater)
        dialog.setContentView(pickerBinding.root)
        pickerBinding.btnEmergency112.setOnClickListener {
            dialEmergencyNumber(getString(R.string.contact_general_number))
            dialog.dismiss()
        }
        pickerBinding.btnEmergency113.setOnClickListener {
            dialEmergencyNumber(getString(R.string.contact_fire_number))
            dialog.dismiss()
        }
        pickerBinding.btnEmergency118.setOnClickListener {
            dialEmergencyNumber(getString(R.string.contact_ambulance_number))
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun dialEmergencyNumber(number: String) {
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
        if (dialIntent.resolveActivity(requireContext().packageManager) == null) {
            showSosMessage(R.string.emergency_phone_unavailable)
            return
        }
        try {
            startActivity(dialIntent)
        } catch (_: ActivityNotFoundException) {
            showSosMessage(R.string.emergency_phone_unavailable)
        }
    }

    fun setSearchQuery(query: String) {
        if (_binding != null && ::viewModel.isInitialized) viewModel.setQuery(query)
    }

    private fun setupFilters() {
        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingChips || checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val filter = when (checkedIds.first()) {
                R.id.chipCategoryFire -> FilterKategori.KEBAKARAN
                R.id.chipCategoryMedical -> FilterKategori.MEDIS
                R.id.chipCategoryAccident -> FilterKategori.KECELAKAAN
                R.id.chipCategoryDisaster -> FilterKategori.BENCANA_ALAM
                else -> FilterKategori.SEMUA
            }
            viewModel.setFilterKategori(filter)
        }
    }

    private fun render(state: BerandaUiState) {
        if (_binding == null) return
        kategoriAdapter.submitList(state.kategori)
        binding.btnResetFilter.visibility = if (state.filterAktif) View.VISIBLE else View.GONE
        binding.rvEmergencyCategories.visibility = if (state.kategori.isEmpty()) View.GONE else View.VISIBLE
        binding.emptyState.visibility = if (state.kategori.isEmpty()) View.VISIBLE else View.GONE

        updatingChips = true
        val categoryChipId = when (state.filterKategori) {
            FilterKategori.SEMUA -> R.id.chipCategoryAll
            FilterKategori.KEBAKARAN -> R.id.chipCategoryFire
            FilterKategori.MEDIS -> R.id.chipCategoryMedical
            FilterKategori.KECELAKAAN -> R.id.chipCategoryAccident
            FilterKategori.BENCANA_ALAM -> R.id.chipCategoryDisaster
        }
        if (binding.chipGroupCategory.checkedChipId != categoryChipId) {
            binding.chipGroupCategory.check(categoryChipId)
        }
        updatingChips = false
    }

    private fun resetFilters() {
        (activity as? MainActivity)?.clearCategorySearch()
        viewModel.resetFilter()
    }

    private fun openDetail(kategori: Kategori) {
        startActivity(
            Intent(requireContext(), DetailActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_KATEGORI, kategori)
            },
        )
    }

    private fun showSosCountdownSheet() {
        val ctx = requireContext()
        val dialog = BottomSheetDialog(ctx)
        val sheet = BottomSheetSosCountdownBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val contacts = SessionManager.getEmergencyContacts(ctx)
        val medical = SessionManager.getMedicalProfile(ctx).toSosSummary()
        val recipientText = if (contacts.isNotEmpty()) {
            "Penerima SMS: ${contacts.joinToString(", ") { "${it.nama} (${it.nomor})" }}"
        } else {
            "Belum ada kontak keluarga — pesan SOS akan dibagikan lewat aplikasi pesan."
        }
        sheet.tvSosRecipientsPreview.text = if (medical.isNotBlank()) {
            "$recipientText\nKartu Medis: $medical"
        } else {
            recipientText
        }

        sosTimer?.cancel()
        sosTimer = object : CountDownTimer(3500L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = ((millisUntilFinished + 500L) / 1000L).coerceAtLeast(1L)
                sheet.tvSosCountdown.text = sec.toString()
                sheet.tvSosStatusInfo.text = "Mengirim sinyal SOS & lokasi GPS dalam $sec detik..."
            }

            override fun onFinish() {
                if (dialog.isShowing) dialog.dismiss()
                requestLocationPermission()
            }
        }.start()

        sheet.btnSosCancel.setOnClickListener {
            sosTimer?.cancel()
            dialog.dismiss()
        }
        sheet.btnSosSendNow.setOnClickListener {
            sosTimer?.cancel()
            dialog.dismiss()
            requestLocationPermission()
        }
        dialog.setOnDismissListener { sosTimer?.cancel() }
        dialog.show()
    }

    private fun requestLocationPermission() {
        val fine = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        when {
            fine || coarse -> shareEmergencyLocation()
            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ->
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.sos_location_permission_title)
                    .setMessage(R.string.sos_location_permission_rationale)
                    .setPositiveButton(R.string.sos_continue) { _, _ ->
                        locationPermissionRequest.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                    .setNegativeButton(R.string.sos_cancel, null)
                    .show()
            else -> locationPermissionRequest.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    private fun showPermissionDeniedExplanation() {
        val root = _binding?.root ?: return
        val snackbar = Snackbar.make(root, R.string.sos_permission_denied_explanation, Snackbar.LENGTH_LONG)
        if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
            snackbar.setAction(R.string.sos_open_settings) {
                startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", requireContext().packageName, null),
                    ),
                )
            }
        }
        snackbar.show()
    }

    private fun shareEmergencyLocation() {
        val fine = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            showPermissionDeniedExplanation()
            return
        }

        val locationManager = requireContext().getSystemService(LocationManager::class.java)
        val gpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        if (!gpsOn) {
            sendSosMessage(buildSosPayload(coordinates = null))
            return
        }

        val client = LocationServices.getFusedLocationProviderClient(requireActivity())
        val cts = CancellationTokenSource()
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { currentLoc ->
                if (_binding == null) return@addOnSuccessListener
                if (currentLoc != null) {
                    val coords = String.format(Locale.US, "%.6f,%.6f", currentLoc.latitude, currentLoc.longitude)
                    sendSosMessage(buildSosPayload(coords))
                } else {
                    client.lastLocation.addOnSuccessListener { last ->
                        if (_binding == null) return@addOnSuccessListener
                        val coords = last?.let { String.format(Locale.US, "%.6f,%.6f", it.latitude, it.longitude) }
                        sendSosMessage(buildSosPayload(coords))
                    }
                }
            }
            .addOnFailureListener {
                if (_binding != null) {
                    sendSosMessage(buildSosPayload(coordinates = null))
                }
            }
    }

    private fun buildSosPayload(coordinates: String?): String {
        val ctx = requireContext()
        val name = SessionManager.getDisplayName(ctx)
        val medical = SessionManager.getMedicalProfile(ctx).toSosSummary()
        return buildString {
            append("DARURAT! Saya ($name) butuh bantuan segera.")
            if (!coordinates.isNullOrBlank()) {
                append("\nLokasi GPS: https://maps.google.com/?q=$coordinates")
            } else {
                append("\n(Koordinat GPS sedang tidak tersedia, mohon segera hubungi saya)")
            }
            if (medical.isNotBlank()) {
                append("\nInfo Medis: $medical")
            }
        }
    }

    private fun sendSosMessage(message: String) {
        val contacts = SessionManager.getEmergencyContacts(requireContext())
            .map { it.nomor }
            .filter(String::isNotBlank)

        val intent = if (contacts.isEmpty()) {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
        } else {
            Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${contacts.joinToString(";")}")
                putExtra("sms_body", message)
            }
        }
        try {
            if (contacts.isEmpty()) {
                startActivity(Intent.createChooser(intent, getString(R.string.sos_share_title)))
            } else {
                startActivity(intent)
            }
        } catch (_: ActivityNotFoundException) {
            showSosMessage(R.string.sos_no_messaging_app)
        }
    }

    private fun showSosMessage(messageResId: Int) {
        _binding?.root?.let { Snackbar.make(it, messageResId, Snackbar.LENGTH_LONG).show() }
    }

    private fun getKategoriData(): List<Kategori> = listOf(
        Kategori(
            1,
            getString(R.string.cat_fire_title),
            getString(R.string.danger_very_high),
            getString(R.string.cat_fire_desc),
            getString(R.string.cat_fire_full_desc),
            resources.getStringArray(R.array.cat_fire_steps).toList(),
            getString(R.string.cat_fire_phone),
            R.drawable.img_fire,
            Kategori.JenisKategori.KEBAKARAN,
        ),
        Kategori(
            2,
            getString(R.string.cat_medical_title),
            getString(R.string.danger_critical),
            getString(R.string.cat_medical_desc),
            getString(R.string.cat_medical_full_desc),
            resources.getStringArray(R.array.cat_medical_steps).toList(),
            getString(R.string.cat_medical_phone),
            R.drawable.img_medical,
            Kategori.JenisKategori.MEDIS,
        ),
        Kategori(
            3,
            getString(R.string.cat_accident_title),
            getString(R.string.danger_high),
            getString(R.string.cat_accident_desc),
            getString(R.string.cat_accident_full_desc),
            resources.getStringArray(R.array.cat_accident_steps).toList(),
            getString(R.string.cat_accident_phone),
            R.drawable.img_accident,
            Kategori.JenisKategori.KECELAKAAN,
        ),
        Kategori(
            4,
            getString(R.string.cat_disaster_title),
            getString(R.string.danger_medium),
            getString(R.string.cat_disaster_desc),
            getString(R.string.cat_disaster_full_desc),
            resources.getStringArray(R.array.cat_disaster_steps).toList(),
            getString(R.string.cat_disaster_phone),
            R.drawable.img_disaster,
            Kategori.JenisKategori.BENCANA_ALAM,
        ),
    )

    override fun onDestroyView() {
        sosTimer?.cancel()
        _binding = null
        super.onDestroyView()
    }
}
