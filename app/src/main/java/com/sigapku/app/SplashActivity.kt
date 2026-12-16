package com.sigapku.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.sigapku.app.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    companion object {
        private const val PREF_NAME = "SigapKuPref"
        private const val KEY_IS_LOGIN = "isLogin"
        private const val SPLASH_DELAY_MS = 2000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.putih),
                getColor(R.color.putih),
            ),
        )
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        Handler(Looper.getMainLooper()).postDelayed(
            {
                checkLoginAndNavigate()
            },
            SPLASH_DELAY_MS,
        )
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