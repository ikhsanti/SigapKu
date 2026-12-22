package com.sigapku.app.ui.tutorial

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import com.sigapku.app.LoginActivity
import com.sigapku.app.R
import com.sigapku.app.SessionManager
import com.sigapku.app.databinding.ActivityTutorialBinding
import kotlin.math.abs

// Menampilkan onboarding 5 slide berbasis ViewPager2 saat pertama kali atau dari Profil.
class TutorialActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTutorialBinding
    private lateinit var slides: List<TutorialItem>
    private var fromSettings: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.putih),
                getColor(R.color.putih),
            ),
        )
        binding = ActivityTutorialBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fromSettings = intent.getBooleanExtra(EXTRA_FROM_SETTINGS, false)
        slides = createSlides()

        applyWindowInsets()
        setupViewPager(savedInstanceState?.getInt(KEY_CURRENT_PAGE, 0) ?: 0)
        setupButtons()
        setupBackNavigation()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CURRENT_PAGE, binding.viewPager.currentItem)
    }

    private fun applyWindowInsets() {
        val baseSkipTopMargin =
            (binding.btnLewati.layoutParams as androidx.constraintlayout.widget.ConstraintLayout.LayoutParams).topMargin
        val baseBottomPadding = binding.layoutBottomNav.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.btnLewati.updateLayoutParams<androidx.constraintlayout.widget.ConstraintLayout.LayoutParams> {
                topMargin = baseSkipTopMargin + systemBars.top
            }
            binding.layoutBottomNav.setPadding(
                binding.layoutBottomNav.paddingLeft,
                binding.layoutBottomNav.paddingTop,
                binding.layoutBottomNav.paddingRight,
                baseBottomPadding + systemBars.bottom,
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)
    }

    private fun setupViewPager(initialPage: Int) {
        binding.viewPager.adapter = TutorialAdapter(slides)
        binding.viewPager.setPageTransformer { page, position ->
            val absPos = abs(position)
            page.alpha = if (absPos >= 1f) 0f else 1f - 0.35f * absPos
            page.findViewById<View>(R.id.ivIlustrasi)?.translationX =
                -position * page.width * 0.25f
        }

        TabLayoutMediator(binding.tabIndicator, binding.viewPager) { _, _ -> }.attach()

        binding.viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    updateNavigationUi(position)
                }
            },
        )

        val clampedPage = initialPage.coerceIn(0, slides.lastIndex)
        binding.viewPager.setCurrentItem(clampedPage, false)
        updateNavigationUi(clampedPage)
    }

    private fun setupButtons() {
        binding.btnLewati.setOnClickListener {
            finishTutorial()
        }
        binding.btnKembali.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current > 0) {
                binding.viewPager.currentItem = current - 1
            }
        }
        binding.btnLanjut.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < slides.lastIndex) {
                binding.viewPager.currentItem = current + 1
            } else {
                finishTutorial()
            }
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val current = binding.viewPager.currentItem
                    if (current > 0) {
                        binding.viewPager.currentItem = current - 1
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            },
        )
    }

    private fun updateNavigationUi(position: Int) {
        val total = slides.size
        binding.tvPageCounter.text = getString(R.string.tutorial_page_counter, position + 1, total)
        binding.btnKembali.visibility = if (position > 0) View.VISIBLE else View.GONE

        val isLastSlide = position == slides.lastIndex
        val nextTextRes = when {
            !isLastSlide -> R.string.tutorial_next
            fromSettings -> R.string.tutorial_done
            else -> R.string.tutorial_start
        }
        binding.btnLanjut.setText(nextTextRes)
        binding.btnLanjut.contentDescription = getString(nextTextRes)
    }

    private fun finishTutorial() {
        if (fromSettings) {
            finish()
            return
        }
        SessionManager.setFirstTimeDone(this)
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun createSlides(): List<TutorialItem> = listOf(
        TutorialItem(
            ilustrasi = R.drawable.il_tutorial_welcome,
            judul = "1. Siaga Sebelum Bencana",
            deskripsi = "Bangun kesiapan pribadi dan keluarga sebelum keadaan darurat terjadi.",
            poin = listOf(
                "Checklist Tas Siaga tersinkron cloud dengan pelacak kedaluwarsa",
                "Simpan Kartu Medis Darurat & kontak keluarga terdekat",
                "Pelajari panduan Tips Siaga untuk tingkatkan skor kesiapan",
            ),
        ),
        TutorialItem(
            ilustrasi = R.drawable.il_tutorial_info,
            judul = "2. Pantau Kondisi Sekitar",
            deskripsi = "Dapatkan informasi bencana terkini secara real-time dalam satu tab Pantau.",
            poin = listOf(
                "Peringatan Dini wilayah & data Gempa Terkini resmi BMKG",
                "Catat & laporkan kejadian sekitar otomatis dengan lokasi GPS",
                "Akses langsung portal resmi BMKG, BNPB, dan Kemkes",
            ),
        ),
        TutorialItem(
            ilustrasi = R.drawable.il_tutorial_sos,
            judul = "3. Tanggap Cepat Saat Darurat",
            deskripsi = "Tetap tenang saat krisis dengan alat pertolongan yang siap bekerja bahkan offline.",
            poin = listOf(
                "Tombol SOS Countdown 3 detik kirim GPS & Kartu Medis",
                "Alat Darurat Offline: Senter SOS Morse, Sirene SAR, & GPS Live",
                "Akses 1-tap panggilan darurat 112/113/118 dan keluarga",
            ),
        ),
    )

    companion object {
        const val EXTRA_FROM_SETTINGS = "FROM_SETTINGS"
        private const val KEY_CURRENT_PAGE = "current_page"
    }
}
