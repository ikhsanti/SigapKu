package com.sigapku.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import java.util.Locale
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.location.LocationServices
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.databinding.FragmentBerandaBinding

class BerandaFragment : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!
    private lateinit var kategoriAdapter: KategoriAdapter
    private lateinit var kategoriList: List<Kategori>
    private var searchQuery = ""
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
        searchQuery = savedInstanceState?.getString(STATE_SEARCH_QUERY).orEmpty().ifEmpty { searchQuery }
        kategoriList = getKategoriData()
        kategoriAdapter = KategoriAdapter(::openDetail)
        binding.rvEmergencyCategories.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEmergencyCategories.adapter = kategoriAdapter
        filterCategories(searchQuery)
        binding.fabSos.setOnClickListener { showSosConfirmation() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_SEARCH_QUERY, searchQuery)
        super.onSaveInstanceState(outState)
    }

    fun setSearchQuery(query: String) {
        searchQuery = query
        if (_binding != null && ::kategoriAdapter.isInitialized) filterCategories(query)
    }

    private fun filterCategories(query: String) {
        kategoriAdapter.submitList(
            if (query.isBlank()) kategoriList
            else kategoriList.filter { it.nama.contains(query.trim(), ignoreCase = true) },
        )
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
        ),
    )

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val STATE_SEARCH_QUERY = "category_search_query"
        private const val PREF_NAME = "SigapKuPref"
        private const val KEY_SOS_CONTACTS = "sos_contacts"
        private const val CONTACT_SEPARATOR = "|"
    }
}
