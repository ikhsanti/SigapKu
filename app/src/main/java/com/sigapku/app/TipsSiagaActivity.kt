package com.sigapku.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.sigapku.app.databinding.ActivityTipsSiagaBinding
import com.sigapku.app.databinding.ItemTipStepBinding
import com.sigapku.app.databinding.BottomSheetTipsBinding

class TipsSiagaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTipsSiagaBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.putih),
                getColor(R.color.putih),
            ),
        )
        binding = ActivityTipsSiagaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom,
            )
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
        val spanCount = if (
            resources.configuration.smallestScreenWidthDp >= 600 ||
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        ) 3 else 2
        binding.rvTips.layoutManager = GridLayoutManager(this, spanCount)
        binding.rvTips.adapter = TipsAdapter(createTips()) { tip -> showTipDetails(tip) }
    }

    private fun createTips(): List<TipsItem> = listOf(
        createTip(
            R.string.tips_bag_title,
            R.string.tips_bag_short,
            R.string.tips_bag_full,
            R.array.tips_bag_steps,
            R.drawable.ic_menu_bag,
            R.color.tip_orange,
        ),
        createTip(
            R.string.tips_route_title,
            R.string.tips_route_short,
            R.string.tips_route_full,
            R.array.tips_route_steps,
            R.drawable.ic_menu_categories,
            R.color.tip_blue,
        ),
        createTip(
            R.string.tips_meeting_title,
            R.string.tips_meeting_short,
            R.string.tips_meeting_full,
            R.array.tips_meeting_steps,
            R.drawable.ic_menu_earthquake,
            R.color.tip_green,
        ),
        createTip(
            R.string.tips_first_aid_title,
            R.string.tips_first_aid_short,
            R.string.tips_first_aid_full,
            R.array.tips_first_aid_steps,
            R.drawable.ic_menu_contacts,
            R.color.cat_medical_bg,
        ),
        createTip(
            R.string.tips_fire_title,
            R.string.tips_fire_short,
            R.string.tips_fire_full,
            R.array.tips_fire_steps,
            R.drawable.ic_fire,
            R.color.tip_yellow,
        ),
        createTip(
            R.string.tips_numbers_title,
            R.string.tips_numbers_short,
            R.string.tips_numbers_full,
            R.array.tips_numbers_steps,
            R.drawable.ic_menu_info,
            R.color.tip_purple,
        ),
    )

    private fun createTip(
        titleRes: Int,
        shortDescriptionRes: Int,
        fullDescriptionRes: Int,
        stepsRes: Int,
        illustrationRes: Int,
        accentColorRes: Int,
    ) = TipsItem(
        id = titleRes,
        judul = getString(titleRes),
        deskripsiSingkat = getString(shortDescriptionRes),
        deskripsiLengkap = getString(fullDescriptionRes),
        langkah = resources.getStringArray(stepsRes).toList(),
        ilustrasi = illustrationRes,
        warnaAksen = accentColorRes,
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
        sheetBinding.btnCloseTips.setOnClickListener { dialog.dismiss() }
        dialog.setContentView(sheetBinding.root)
        dialog.show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
