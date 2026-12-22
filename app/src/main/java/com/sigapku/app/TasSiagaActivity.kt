package com.sigapku.app

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.data.repository.TasSiagaRepository
import com.sigapku.app.data.repository.TasSiagaSyncState
import com.sigapku.app.databinding.ActivityTasSiagaBinding
import com.sigapku.app.databinding.BottomSheetAddTasItemBinding
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class TasSiagaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTasSiagaBinding
    private lateinit var repository: TasSiagaRepository
    private lateinit var adapter: TasSiagaAdapter
    private var allItems: List<TasSiagaItem> = emptyList()
    private var activeFilter: String = "Semua"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.surface_page),
                getColor(R.color.surface_page),
            ),
        )
        binding = ActivityTasSiagaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        repository = TasSiagaRepository(this)
        adapter = TasSiagaAdapter(
            onToggle = ::toggleItem,
            onSetExpiry = ::pickExpiryForItem,
            onDeleteCustom = ::confirmDeleteCustomItem,
        )
        binding.rvTasSiaga.layoutManager = LinearLayoutManager(this)
        binding.rvTasSiaga.adapter = adapter

        binding.btnResetChecklist.setOnClickListener { confirmResetChecklist() }
        binding.fabAddTasItem.setOnClickListener { showAddItemSheet() }
        binding.chipGroupTasFilter.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            activeFilter = group.findViewById<Chip>(checkedIds.first())?.text?.toString() ?: "Semua"
            applyFilter()
        }

        // Tampilkan lokal seketika (UX instan), lalu sinkron cloud di background
        lifecycleScope.launch {
            val local = repository.loadLocal()
            if (isFinishing || isDestroyed) return@launch
            allItems = local
            renderSummary(syncedCloud = false, isAuth = SessionManager.isAuthenticatedWithSupabase(this@TasSiagaActivity))
            applyFilter()

            val synced = repository.syncWithCloud()
            if (isFinishing || isDestroyed) return@launch
            applySyncState(synced)
        }
    }

    private fun applyInsets() {
        val baseToolbarHeight = binding.toolbar.layoutParams.height
        val baseToolbarTop = binding.toolbar.paddingTop
        val baseListBottom = binding.rvTasSiaga.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, 0, systemBars.right, 0)
            binding.toolbar.updateLayoutParams {
                height = baseToolbarHeight + systemBars.top
            }
            binding.toolbar.setPaddingRelative(
                binding.toolbar.paddingStart,
                baseToolbarTop + systemBars.top,
                binding.toolbar.paddingEnd,
                binding.toolbar.paddingBottom,
            )
            binding.rvTasSiaga.setPaddingRelative(
                binding.rvTasSiaga.paddingStart,
                binding.rvTasSiaga.paddingTop,
                binding.rvTasSiaga.paddingEnd,
                baseListBottom + systemBars.bottom,
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun toggleItem(item: TasSiagaItem) {
        // Optimistic update agar respons 0ms di jari pengguna
        allItems = allItems.map { if (it.id == item.id) it.copy(dicentang = !it.dicentang) else it }
        renderSummary(
            syncedCloud = SessionManager.isAuthenticatedWithSupabase(this),
            isAuth = SessionManager.isAuthenticatedWithSupabase(this),
        )
        applyFilter()

        lifecycleScope.launch {
            val state = repository.toggleItem(item.id)
            if (!isFinishing && !isDestroyed) applySyncState(state)
        }
    }

    private fun pickExpiryForItem(item: TasSiagaItem) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                lifecycleScope.launch {
                    val state = repository.updateExpiry(item.id, iso)
                    if (!isFinishing && !isDestroyed) {
                        applySyncState(state)
                        Snackbar.make(binding.root, "Tanggal kedaluwarsa diperbarui", Snackbar.LENGTH_SHORT).show()
                    }
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).apply {
            setTitle("Tanggal Kedaluwarsa ${item.nama}")
            if (!item.tanggalKedaluwarsa.isNullOrBlank()) {
                setButton(DatePickerDialog.BUTTON_NEUTRAL, "Hapus Tanggal") { _, _ ->
                    lifecycleScope.launch {
                        val state = repository.updateExpiry(item.id, null)
                        if (!isFinishing && !isDestroyed) applySyncState(state)
                    }
                }
            }
        }.show()
    }

    private fun confirmDeleteCustomItem(item: TasSiagaItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Perlengkapan?")
            .setMessage("Hapus \"${item.nama}\" dari daftar Tas Siaga Anda?")
            .setPositiveButton("Hapus") { _, _ ->
                lifecycleScope.launch {
                    val state = repository.deleteCustomItem(item.id)
                    if (!isFinishing && !isDestroyed) {
                        applySyncState(state)
                        Snackbar.make(binding.root, "${item.nama} dihapus", Snackbar.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showAddItemSheet() {
        val dialog = BottomSheetDialog(this)
        val sheet = BottomSheetAddTasItemBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        var selectedIso: String? = null
        sheet.btnPickExpiry.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    selectedIso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                    sheet.tvSelectedExpiry.text = "Tanggal kedaluwarsa: $selectedIso"
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
            ).show()
        }

        sheet.btnSaveTasItem.setOnClickListener {
            val name = sheet.etItemName.text?.toString()?.trim().orEmpty()
            val desc = sheet.etItemDesc.text?.toString()?.trim().orEmpty()
            val cat = sheet.chipGroupCategory
                .findViewById<Chip>(sheet.chipGroupCategory.checkedChipId)
                ?.text?.toString() ?: getString(R.string.tas_siaga_cat_other)

            if (name.isBlank()) {
                sheet.tilItemName.error = "Nama perlengkapan wajib diisi"
                return@setOnClickListener
            }
            sheet.tilItemName.error = null
            dialog.dismiss()

            lifecycleScope.launch {
                val state = repository.addCustomItem(name, desc, cat, selectedIso)
                if (!isFinishing && !isDestroyed) {
                    applySyncState(state)
                    val msg = if (state.syncedWithCloud) {
                        "$name ditambahkan & tersinkron ke Supabase"
                    } else {
                        "$name ditambahkan ke Tas Siaga"
                    }
                    Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
                }
            }
        }

        dialog.show()
    }

    private fun confirmResetChecklist() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.tas_siaga_reset_dialog_title)
            .setMessage(R.string.tas_siaga_reset_dialog_message)
            .setPositiveButton(R.string.tas_siaga_reset_yes) { _, _ ->
                lifecycleScope.launch {
                    val state = repository.resetAllChecks()
                    if (!isFinishing && !isDestroyed) applySyncState(state)
                }
            }
            .setNegativeButton(R.string.tas_siaga_reset_cancel, null)
            .show()
    }

    private fun applySyncState(state: TasSiagaSyncState) {
        allItems = state.items
        renderSummary(state.syncedWithCloud, state.isSupabaseUser)
        applyFilter()
    }

    private fun renderSummary(syncedCloud: Boolean, isAuth: Boolean) {
        val total = allItems.size
        val checked = allItems.count { it.dicentang }
        val pct = if (total > 0) (checked * 100) / total else 0
        binding.progressTasSiaga.max = total.coerceAtLeast(1)
        binding.progressTasSiaga.progress = checked
        binding.tvProgress.text = "$checked dari $total item siap ($pct%)"
        binding.tvSyncBadge.text = when {
            syncedCloud -> "Tersinkron Supabase Cloud"
            isAuth -> "Tersimpan Lokal • Menunggu Koneksi"
            else -> "Mode Demo • Tersimpan di Room Lokal"
        }
        binding.tvSyncBadge.setTextColor(
            getColor(if (syncedCloud) R.color.hijau_aman else R.color.text_secondary),
        )

        val expAlertCount = allItems.count {
            val s = it.expiryStatus()
            s == ExpiryStatus.EXPIRED || s == ExpiryStatus.SOON
        }
        if (expAlertCount > 0) {
            binding.tvExpiryWarning.visibility = View.VISIBLE
            binding.tvExpiryWarning.text = "Perhatian: $expAlertCount item sudah/segera kedaluwarsa — periksa & ganti!"
        } else {
            binding.tvExpiryWarning.visibility = View.GONE
        }

        binding.tvCompleteMessage.visibility =
            if (total > 0 && checked == total) View.VISIBLE else View.GONE
    }

    private fun applyFilter() {
        val filtered = when (activeFilter) {
            "Semua" -> allItems
            "Belum Siap" -> allItems.filter { !it.dicentang }
            else -> allItems.filter { it.kategori == activeFilter }
        }
        adapter.submitList(filtered)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
