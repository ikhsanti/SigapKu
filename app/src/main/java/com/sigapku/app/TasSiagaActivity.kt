package com.sigapku.app

import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.sigapku.app.databinding.ActivityTasSiagaBinding

class TasSiagaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTasSiagaBinding
    private lateinit var adapter: TasSiagaAdapter
    private val checkedIds = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.abu_terang),
                getColor(R.color.abu_terang),
            ),
        )
        binding = ActivityTasSiagaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        checkedIds.clear()
        checkedIds.addAll(SessionManager.getTasSiagaChecked(this))

        adapter = TasSiagaAdapter(::toggleItem)
        binding.rvTasSiaga.layoutManager = LinearLayoutManager(this)
        binding.rvTasSiaga.adapter = adapter

        binding.btnResetChecklist.setOnClickListener { confirmResetChecklist() }
        renderChecklist()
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
        if (item.id in checkedIds) {
            checkedIds.remove(item.id)
        } else {
            checkedIds.add(item.id)
        }
        SessionManager.setTasSiagaChecked(this, checkedIds)
        renderChecklist()
    }

    private fun confirmResetChecklist() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.tas_siaga_reset_dialog_title)
            .setMessage(R.string.tas_siaga_reset_dialog_message)
            .setPositiveButton(R.string.tas_siaga_reset_yes) { _, _ ->
                checkedIds.clear()
                SessionManager.setTasSiagaChecked(this, checkedIds)
                renderChecklist()
            }
            .setNegativeButton(R.string.tas_siaga_reset_cancel, null)
            .show()
    }

    private fun renderChecklist() {
        val items = createDefaultItems().map { item ->
            item.copy(dicentang = item.id in checkedIds)
        }
        val checkedCount = items.count { it.dicentang }
        adapter.submitList(items)
        binding.progressTasSiaga.max = items.size
        binding.progressTasSiaga.progress = checkedCount
        binding.tvProgress.text = getString(R.string.tas_siaga_progress, checkedCount, items.size)
        binding.tvCompleteMessage.visibility =
            if (items.isNotEmpty() && checkedCount == items.size) View.VISIBLE else View.GONE
    }

    private fun createDefaultItems(): List<TasSiagaItem> {
        val docCat = getString(R.string.tas_siaga_cat_documents)
        val foodCat = getString(R.string.tas_siaga_cat_food_water)
        val medCat = getString(R.string.tas_siaga_cat_first_aid)
        val commCat = getString(R.string.tas_siaga_cat_lighting_comm)
        val otherCat = getString(R.string.tas_siaga_cat_other)

        return listOf(
            TasSiagaItem("dokumen_penting", getString(R.string.tas_siaga_item_dokumen_name), getString(R.string.tas_siaga_item_dokumen_desc), docCat),
            TasSiagaItem("uang_tunai", getString(R.string.tas_siaga_item_uang_tunai_name), getString(R.string.tas_siaga_item_uang_tunai_desc), docCat),
            TasSiagaItem("air_minum", getString(R.string.tas_siaga_item_air_minum_name), getString(R.string.tas_siaga_item_air_minum_desc), foodCat),
            TasSiagaItem("makanan_instan", getString(R.string.tas_siaga_item_makanan_name), getString(R.string.tas_siaga_item_makanan_desc), foodCat),
            TasSiagaItem("kotak_p3k", getString(R.string.tas_siaga_item_p3k_name), getString(R.string.tas_siaga_item_p3k_desc), medCat),
            TasSiagaItem("obat_pribadi", getString(R.string.tas_siaga_item_obat_name), getString(R.string.tas_siaga_item_obat_desc), medCat),
            TasSiagaItem("masker", getString(R.string.tas_siaga_item_masker_name), getString(R.string.tas_siaga_item_masker_desc), medCat),
            TasSiagaItem("senter", getString(R.string.tas_siaga_item_senter_name), getString(R.string.tas_siaga_item_senter_desc), commCat),
            TasSiagaItem("power_bank", getString(R.string.tas_siaga_item_powerbank_name), getString(R.string.tas_siaga_item_powerbank_desc), commCat),
            TasSiagaItem("radio_portabel", getString(R.string.tas_siaga_item_radio_name), getString(R.string.tas_siaga_item_radio_desc), commCat),
            TasSiagaItem("peluit", getString(R.string.tas_siaga_item_peluit_name), getString(R.string.tas_siaga_item_peluit_desc), commCat),
            TasSiagaItem("selimut_darurat", getString(R.string.tas_siaga_item_selimut_name), getString(R.string.tas_siaga_item_selimut_desc), otherCat),
            TasSiagaItem("jas_hujan", getString(R.string.tas_siaga_item_jas_hujan_name), getString(R.string.tas_siaga_item_jas_hujan_desc), otherCat),
            TasSiagaItem("pakaian_ganti", getString(R.string.tas_siaga_item_pakaian_name), getString(R.string.tas_siaga_item_pakaian_desc), otherCat),
        )
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
