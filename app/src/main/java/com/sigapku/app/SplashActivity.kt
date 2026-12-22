package com.sigapku.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.sigapku.app.data.remote.RetrofitClient
import com.sigapku.app.databinding.ActivitySplashBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    companion object {
        private const val PREF_NAME = "SigapKuPref"
        private const val KEY_IS_LOGIN = "isLogin"
        private const val SPLASH_DELAY_MS = 1200L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat_dark)),
        )
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.flSplashLogo.alpha = 0f
        binding.flSplashLogo.scaleX = 0.85f
        binding.flSplashLogo.scaleY = 0.85f
        binding.flSplashLogo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(450L)
            .start()

        Handler(Looper.getMainLooper()).postDelayed(
            {
                if (!isFinishing && !isDestroyed) checkLoginAndNavigate()
            },
            SPLASH_DELAY_MS,
        )

        // Segarkan JWT Supabase di latar belakang saat pengguna sudah login agar sesi tidak kedaluwarsa
        if (SessionManager.isAuthenticatedWithSupabase(this)) {
            lifecycleScope.launch(Dispatchers.IO) {
                RetrofitClient.refreshSessionIfPossible(applicationContext)
            }
        }
    }

    private fun checkLoginAndNavigate() {
        val pref = getSharedPreferences(PREF_NAME, MODE_PRIVATE)
        val isLogin = pref.getBoolean(KEY_IS_LOGIN, false)

        val intent = when {
            isLogin -> Intent(this, MainActivity::class.java)
            SessionManager.isFirstTime(this) -> Intent(
                this,
                com.sigapku.app.ui.tutorial.TutorialActivity::class.java,
            )
            else -> Intent(this, LoginActivity::class.java)
        }

        startActivity(intent)
        finish()
    }
}
