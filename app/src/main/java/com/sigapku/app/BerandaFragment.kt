package com.sigapku.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.graphics.Rect
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import java.util.Locale
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.core.widget.NestedScrollView
import com.google.android.gms.location.LocationServices
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.chip.Chip
import com.sigapku.app.databinding.BottomSheetEmergencyNumbersBinding
import com.sigapku.app.databinding.FragmentBerandaBinding
import com.sigapku.app.pusatsiaga.PusatSiagaActivity

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!
    private lateinit var kategoriAdapter: KategoriAdapter
    private lateinit var viewModel: BerandaViewModel
    private var updatingChips = false
    private var hasAnimatedHomeMenu = false
    private val locationPermissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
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
        val username = requireContext()
            .getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
            .getString(getString(R.string.preference_username_key), null)
            .orEmpty()
            .ifBlank { getString(R.string.app_name) }
        binding.tvHomeGreeting.text = getString(R.string.home_greeting, username)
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
        binding.fabSos.setOnClickListener { showSosConfirmation() }
        binding.btnResetFilter.setOnClickListener { resetFilters() }
        binding.btnEmptyResetFilter.setOnClickListener { resetFilters() }
    }

    private fun setupHomeMenu() {
        val cards = listOf(
            binding.menuCardCategories,
            binding.menuCardContacts,
            binding.menuCardEarthquake,
            binding.menuCardInfo,
            binding.menuCardGoBag,
            binding.menuCardTips,
            binding.menuCardPusatSiaga,
            binding.menuCardCatatanKejadian,
        )
        if (!hasAnimatedHomeMenu) {
            cards.forEachIndexed { index, card ->
                card.alpha = 0f
                card.translationY = resources.displayMetrics.density * 12f
                card.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(index * 60L)
                    .setDuration(280L)
                    .start()
            }
            hasAnimatedHomeMenu = true
        }
        binding.menuCardCategories.setOnClickListener { scrollToCategories() }
        binding.menuCardContacts.setOnClickListener {
            (activity as? MainActivity)?.openNavigationTab(R.id.navigation_contacts)
        }
        binding.menuCardEarthquake.setOnClickListener {
            startActivity(
                Intent(
                    requireContext(),
                    com.sigapku.app.ui.gempa.GempaActivity::class.java,
                ),
            )
        }
        binding.menuCardInfo.setOnClickListener {
            (activity as? MainActivity)?.openNavigationTab(R.id.navigation_info)
        }
        binding.menuCardGoBag.setOnClickListener {
            startActivity(Intent(requireContext(), TasSiagaActivity::class.java))
        }
        binding.menuCardTips.setOnClickListener {
            startActivity(Intent(requireContext(), TipsSiagaActivity::class.java))
        }
        binding.menuCardPusatSiaga.setOnClickListener {
            startActivity(Intent(requireContext(), PusatSiagaActivity::class.java))
        }
        binding.menuCardCatatanKejadian.setOnClickListener {
            startActivity(
                Intent(
                    requireContext(),
                    com.sigapku.app.ui.catatan.CatatanKejadianActivity::class.java,
                ),
            )
        }
    }

    private fun scrollToCategories() {
        binding.rvEmergencyCategories.post {
            if (_binding == null) return@post
            val bounds = Rect()
            binding.rvEmergencyCategories.getDrawingRect(bounds)
            binding.homeScrollView.offsetDescendantRectToMyCoords(binding.rvEmergencyCategories, bounds)
            binding.homeScrollView.smoothScrollTo(0, bounds.top)
        }
    }

    private fun showComingSoon() {
        _binding?.root?.let {
            Snackbar.make(it, R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun showEmergencyNumberPicker() {
        val dialog = BottomSheetDialog(requireContext())
        val pickerBinding = BottomSheetEmergencyNumbersBinding.inflate(layoutInflater)
        dialog.setContentView(pickerBinding.root)
        pickerBinding.btnEmergency112.contentDescription =
            getString(R.string.call_number_accessibility, getString(R.string.contact_general_number))
        pickerBinding.btnEmergency113.contentDescription =
            getString(R.string.call_number_accessibility, getString(R.string.contact_fire_number))
        pickerBinding.btnEmergency118.contentDescription =
            getString(R.string.call_number_accessibility, getString(R.string.contact_ambulance_number))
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
        val canHandleDial = dialIntent.resolveActivity(requireContext().packageManager) != null
        if (!canHandleDial) {
            showPhoneUnavailable()
            return
        }
        try {
            startActivity(dialIntent)
        } catch (_: ActivityNotFoundException) {
            showPhoneUnavailable()
        }
    }

    private fun showPhoneUnavailable() {
        _binding?.root?.let {
            Snackbar.make(it, R.string.emergency_phone_unavailable, Snackbar.LENGTH_LONG).show()
        }
    }

    fun setSearchQuery(query: String) {
        if (_binding != null && ::viewModel.isInitialized) viewModel.setQuery(query)
    }

    private fun setupFilters() {
        binding.chipGroupCategory.setOnCheckedStateChangeListener { group, checkedIds ->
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
        binding.chipGroupDanger.setOnCheckedStateChangeListener { group, checkedIds ->
            if (updatingChips) return@setOnCheckedStateChangeListener
            viewModel.setFilterBahaya(
                checkedIds.mapNotNull { id ->
                    group.findViewById<Chip>(id)?.text?.toString()
                }.toSet(),
            )
        }
    }

    private fun render(state: BerandaUiState) {
        if (_binding == null) return
        kategoriAdapter.submitList(state.kategori)
        binding.tvCategoryCount.text = getString(R.string.category_result_count, state.kategori.size)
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
        val dangerChips = listOf(
            binding.chipDangerCritical,
            binding.chipDangerVeryHigh,
            binding.chipDangerHigh,
        )
        dangerChips.forEach { chip ->
            val shouldBeChecked = chip.text.toString() in state.filterBahaya
            if (chip.isChecked != shouldBeChecked) chip.isChecked = shouldBeChecked
        }
        updatingChips = false
    }

    private fun resetFilters() {
        (activity as? MainActivity)?.clearCategorySearch()
        viewModel.resetFilter()
    }

    private fun openDetail(kategori: Kategori) {
        startActivity(Intent(requireContext(), DetailActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_KATEGORI, kategori)
        })
    }

    private fun showSosConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.sos_confirmation_title)
            .setMessage(R.string.sos_confirmation_message)
            .setPositiveButton(R.string.sos_confirm) { _, _ -> requestLocationPermission() }
            .setNegativeButton(R.string.sos_cancel, null)
            .show()
    }

    private fun requestLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED -> shareEmergencyLocation()
            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ->
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.sos_location_permission_title)
                    .setMessage(R.string.sos_location_permission_rationale)
                    .setPositiveButton(R.string.sos_continue) { _, _ ->
                        locationPermissionRequest.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                    .setNegativeButton(R.string.sos_cancel, null)
                    .show()
            else -> locationPermissionRequest.launch(Manifest.permission.ACCESS_FINE_LOCATION)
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
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            showPermissionDeniedExplanation()
            return
        }
        val locationManager = requireContext().getSystemService(LocationManager::class.java)
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            showSosMessage(R.string.sos_gps_disabled)
            return
        }
        LocationServices.getFusedLocationProviderClient(requireActivity())
            .lastLocation
            .addOnSuccessListener { location ->
                if (location == null) {
                    showSosMessage(R.string.sos_location_unavailable)
                    return@addOnSuccessListener
                }
                val coordinates = String.format(
                    Locale.US,
                    "%1$.6f,%2$.6f",
                    location.latitude,
                    location.longitude,
                )
                sendSosMessage(getString(R.string.sos_message, coordinates))
            }
            .addOnFailureListener { error ->
                showSosMessage(
                    getString(
                        R.string.sos_location_error,
                        error.localizedMessage ?: getString(R.string.sos_location_error_unknown),
                    ),
                )
            }
    }

    private fun sendSosMessage(message: String) {
        val contacts = requireContext()
            .getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
            .getString(KEY_SOS_CONTACTS, null)
            ?.split(CONTACT_SEPARATOR)
            ?.filter(String::isNotBlank)
            .orEmpty()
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

    private fun showSosMessage(message: String) {
        _binding?.root?.let { Snackbar.make(it, message, Snackbar.LENGTH_LONG).show() }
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
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val PREF_NAME = "SigapKuPref"
        private const val KEY_SOS_CONTACTS = "sos_contacts"
        private const val CONTACT_SEPARATOR = "|"
    }
}
