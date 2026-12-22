package com.sigapku.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.sigapku.app.databinding.ActivityDetailBinding

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.surface_page),
                getColor(R.color.surface_page),
            ),
        )
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val baseHeight = binding.toolbarDetail.layoutParams.height
        val baseTop = binding.toolbarDetail.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            binding.toolbarDetail.updateLayoutParams { height = baseHeight + systemBars.top }
            binding.toolbarDetail.setPaddingRelative(
                binding.toolbarDetail.paddingStart,
                baseTop + systemBars.top,
                binding.toolbarDetail.paddingEnd,
                binding.toolbarDetail.paddingBottom,
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)

        setSupportActionBar(binding.toolbarDetail)
        supportActionBar?.title = getString(R.string.detail_title)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbarDetail.setNavigationOnClickListener { finish() }
        displayData(getSelectedKategori())
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun displayData(kategori: Kategori) {
        with(binding) {
            tvDetailTitle.text = kategori.nama
            tvDetailDanger.text = kategori.tingkatBahaya
            tvDetailDanger.setDangerLevelStyle(kategori.tingkatBahaya)
            tvDetailDescription.text = kategori.deskripsiLengkap
            ivDetailImage.setImageResource(kategori.gambar)
            btnCallEmergency.text = getString(R.string.btn_call_emergency, kategori.nomorDarurat)
            btnCallEmergency.setOnClickListener {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${kategori.nomorDarurat}")))
            }
            llDetailSteps.removeAllViews()
            kategori.langkahPenanganan.forEachIndexed { index, step ->
                val row = TextView(this@DetailActivity).apply {
                    text = getString(R.string.numbered_step, index + 1, step)
                    setTextColor(getColor(R.color.hitam_pekat))
                    textSize = 14f
                    typeface = tvDetailDescription.typeface
                    setLineSpacing(resources.getDimension(R.dimen.detail_step_line_spacing), 1f)
                    if (index > 0) {
                        setPadding(0, resources.getDimensionPixelSize(R.dimen.detail_step_spacing), 0, 0)
                    }
                }
                llDetailSteps.addView(row)
            }
        }
    }

    private fun getSelectedKategori(): Kategori {
        val kategori = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(MainActivity.EXTRA_KATEGORI, Kategori::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(MainActivity.EXTRA_KATEGORI)
        }
        return kategori ?: throw IllegalArgumentException(getString(R.string.error_missing_category))
    }
}
