package com.sigapku.app

import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.sigapku.app.databinding.ActivityTipsSiagaBinding
import com.sigapku.app.databinding.BottomSheetTipsBinding
import com.sigapku.app.databinding.ItemTipStepBinding

class TipsSiagaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTipsSiagaBinding
    private lateinit var adapter: TipsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.surface_page),
                getColor(R.color.surface_page),
            ),
        )
        binding = ActivityTipsSiagaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val spanCount = if (
            resources.configuration.smallestScreenWidthDp >= 600 ||
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        ) 3 else 2

        adapter = TipsAdapter(emptyList()) { tip -> showTipDetails(tip) }
        binding.rvTips.layoutManager = GridLayoutManager(this, spanCount)
        binding.rvTips.adapter = adapter

        refreshTipsUi()
    }

    private fun applyInsets() {
        val baseToolbarHeight = binding.toolbar.layoutParams.height
        val baseToolbarTop = binding.toolbar.paddingTop
        val baseListBottom = binding.rvTips.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, 0, systemBars.right, 0)
            binding.toolbar.updateLayoutParams { height = baseToolbarHeight + systemBars.top }
            binding.toolbar.setPaddingRelative(
                binding.toolbar.paddingStart,
                baseToolbarTop + systemBars.top,
                binding.toolbar.paddingEnd,
                binding.toolbar.paddingBottom,
            )
            binding.rvTips.setPaddingRelative(
                binding.rvTips.paddingStart,
                binding.rvTips.paddingTop,
                binding.rvTips.paddingEnd,
                baseListBottom + systemBars.bottom,
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun refreshTipsUi() {
        val learned = SessionManager.getLearnedTipIds(this)
        val tips = createTips(learned)
        adapter.submitItems(tips)

        val count = learned.size.coerceAtMost(tips.size)
        val pct = if (tips.isNotEmpty()) (count * 100) / tips.size else 0
        binding.tvTipsProgressTitle.text = "$count dari ${tips.size} panduan dipelajari"
        binding.tvTipsPercent.text = "$pct%"
        binding.progressTips.max = tips.size
        binding.progressTips.setProgressCompat(count, true)
    }

    private fun createTips(learnedKeys: Set<String>): List<TipsItem> = listOf(
        createTip("tip_bag", R.string.tips_bag_title, R.string.tips_bag_short, R.string.tips_bag_full, R.array.tips_bag_steps, R.drawable.ic_menu_bag, R.color.brand_tint_soft, learnedKeys),
        createTip("tip_route", R.string.tips_route_title, R.string.tips_route_short, R.string.tips_route_full, R.array.tips_route_steps, R.drawable.ic_gps, R.color.brand_tint_soft, learnedKeys),
        createTip("tip_meeting", R.string.tips_meeting_title, R.string.tips_meeting_short, R.string.tips_meeting_full, R.array.tips_meeting_steps, R.drawable.ic_shield_check, R.color.brand_tint_soft, learnedKeys),
        createTip("tip_first_aid", R.string.tips_first_aid_title, R.string.tips_first_aid_short, R.string.tips_first_aid_full, R.array.tips_first_aid_steps, R.drawable.ic_medical_card, R.color.brand_tint_soft, learnedKeys),
        createTip("tip_fire", R.string.tips_fire_title, R.string.tips_fire_short, R.string.tips_fire_full, R.array.tips_fire_steps, R.drawable.ic_fire, R.color.brand_tint_soft, learnedKeys),
        createTip("tip_numbers", R.string.tips_numbers_title, R.string.tips_numbers_short, R.string.tips_numbers_full, R.array.tips_numbers_steps, R.drawable.ic_phone_red, R.color.brand_tint_soft, learnedKeys),
    )

    private fun createTip(
        key: String,
        titleRes: Int,
        shortDescriptionRes: Int,
        fullDescriptionRes: Int,
        stepsRes: Int,
        illustrationRes: Int,
        accentColorRes: Int,
        learnedKeys: Set<String>,
    ) = TipsItem(
        id = titleRes,
        key = key,
        judul = getString(titleRes),
        deskripsiSingkat = getString(shortDescriptionRes),
        deskripsiLengkap = getString(fullDescriptionRes),
        langkah = resources.getStringArray(stepsRes).toList(),
        ilustrasi = illustrationRes,
        warnaAksen = accentColorRes,
        sudahDipelajari = key in learnedKeys,
    )

    private fun showTipDetails(tip: TipsItem) {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetTipsBinding.inflate(layoutInflater)
        sheetBinding.tvTipDetailTitle.text = tip.judul
        sheetBinding.tvTipDetailDescription.text = tip.deskripsiLengkap
        tip.langkah.forEachIndexed { index, step ->
            val stepBinding = ItemTipStepBinding.inflate(
                layoutInflater,
                sheetBinding.tipStepsContainer,
                false,
            )
            stepBinding.root.text = getString(R.string.tips_numbered_step, index + 1, step)
            sheetBinding.tipStepsContainer.addView(stepBinding.root)
        }
        sheetBinding.btnCloseTips.text = if (tip.sudahDipelajari) "Tutup" else "Tandai Sudah Dipahami"
        sheetBinding.btnCloseTips.setOnClickListener {
            if (!tip.sudahDipelajari) {
                SessionManager.markTipLearned(this, tip.key)
                refreshTipsUi()
                Toast.makeText(this, "Panduan ditandai sudah dipahami", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }
        dialog.setContentView(sheetBinding.root)
        dialog.show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
