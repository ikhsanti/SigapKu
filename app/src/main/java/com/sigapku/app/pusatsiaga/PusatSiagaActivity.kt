package com.sigapku.app.pusatsiaga

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.sigapku.app.R
import com.sigapku.app.databinding.ActivityPusatSiagaBinding

class PusatSiagaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPusatSiagaBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.putih),
                getColor(R.color.putih),
            ),
        )
        binding = ActivityPusatSiagaBinding.inflate(layoutInflater)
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
        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.viewPager.adapter = PusatSiagaTabsAdapter(this)
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            val (titleRes, iconRes) = when (position) {
                0 -> R.string.pusat_siaga_tab_panduan to R.drawable.ic_tab_panduan
                1 -> R.string.pusat_siaga_tab_peringatan to R.drawable.ic_tab_peringatan
                2 -> R.string.pusat_siaga_tab_perlengkapan to R.drawable.ic_tab_perlengkapan
                else -> throw IllegalStateException("Posisi tidak valid")
            }
            tab.text = getString(titleRes)
            tab.icon = ContextCompat.getDrawable(this, iconRes)

            when (position) {
                0 -> tab.getOrCreateBadge().apply {
                    isVisible = true
                    backgroundColor = ContextCompat.getColor(this@PusatSiagaActivity, R.color.oranye_siaga)
                }
                1 -> tab.getOrCreateBadge().apply {
                    isVisible = true
                    number = PeringatanData.items(this@PusatSiagaActivity).size
                    backgroundColor = ContextCompat.getColor(this@PusatSiagaActivity, R.color.oranye_siaga)
                    badgeTextColor = ContextCompat.getColor(this@PusatSiagaActivity, R.color.putih)
                }
            }
        }.attach()

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (tab.position == 1) tab.removeBadge()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit

            override fun onTabReselected(tab: TabLayout.Tab) {
                if (tab.position == 1) tab.removeBadge()
            }
        })
    }
}
