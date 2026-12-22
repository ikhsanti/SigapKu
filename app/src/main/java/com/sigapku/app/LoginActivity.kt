package com.sigapku.app

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.sigapku.app.data.repository.AuthRepository
import com.sigapku.app.data.repository.AuthResult
import com.sigapku.app.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var authRepository: AuthRepository
    private var isRegisterMode = false
    private var isBusy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(getColor(R.color.merah_darurat)),
            navigationBarStyle = SystemBarStyle.light(
                getColor(R.color.surface_page),
                getColor(R.color.surface_page),
            ),
        )
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        authRepository = AuthRepository(this)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.toggleAuthMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            isRegisterMode = checkedId == R.id.btnModeRegister
            updateModeUi()
        }

        binding.btnLogin.setOnClickListener {
            if (!isBusy) submitAuth()
        }

        binding.btnDemoMode.setOnClickListener {
            if (isBusy) return@setOnClickListener
            setLoading(true)
            lifecycleScope.launch {
                SessionManager.clearUserLocalPrefs(this@LoginActivity)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        com.sigapku.app.data.AppDatabase.getInstance(this@LoginActivity)
                            .tasSiagaDao()
                            .clearAll()
                    }
                }
                SessionManager.saveDemoSession(this@LoginActivity, "Pengguna Demo")
                if (isFinishing || isDestroyed) return@launch
                setLoading(false)
                Toast.makeText(this@LoginActivity, "Masuk dalam Mode Demo SigapKu", Toast.LENGTH_SHORT).show()
                navigateToMain()
            }
        }

        updateModeUi()
    }

    private fun updateModeUi() {
        binding.tilFullName.error = null
        binding.tilUsername.error = null
        binding.tilPassword.error = null

        if (isRegisterMode) {
            binding.tilFullName.visibility = View.VISIBLE
            binding.tvCardTitle.text = "Buat Akun SigapKu"
            binding.tvCardSubtitle.text = "Simpan Tas Siaga, Kartu Medis, & kontak keluarga aman di Supabase."
            binding.tilUsername.hint = "Alamat Email"
            binding.btnLogin.text = "Daftar & Mulai"
        } else {
            binding.tilFullName.visibility = View.GONE
            binding.tvCardTitle.text = "Selamat Datang Kembali"
            binding.tvCardSubtitle.text = "Masuk dengan akun Supabase Anda atau gunakan Mode Demo di bawah."
            binding.tilUsername.hint = "Email (atau admin)"
            binding.btnLogin.text = "Masuk"
        }
    }

    private fun submitAuth() {
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val email = binding.etUsername.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString()?.trim().orEmpty()

        var valid = true
        if (isRegisterMode && fullName.length < 2) {
            binding.tilFullName.error = "Masukkan nama lengkap Anda"
            valid = false
        } else {
            binding.tilFullName.error = null
        }

        val isLegacyAdmin = !isRegisterMode && email.equals("admin", ignoreCase = true)
        if (email.isEmpty()) {
            binding.tilUsername.error = "Email tidak boleh kosong"
            valid = false
        } else if (!isLegacyAdmin && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilUsername.error = "Masukkan alamat email yang valid"
            valid = false
        } else {
            binding.tilUsername.error = null
        }

        if (password.length < 6) {
            binding.tilPassword.error = "Password minimal 6 karakter"
            valid = false
        } else {
            binding.tilPassword.error = null
        }

        if (!valid) return

        setLoading(true)
        lifecycleScope.launch {
            val result = if (isRegisterMode) {
                authRepository.signUp(fullName, email, password)
            } else {
                authRepository.signIn(email, password)
            }
            if (isFinishing || isDestroyed) return@launch
            setLoading(false)
            when (result) {
                is AuthResult.Success -> {
                    Toast.makeText(
                        this@LoginActivity,
                        getString(R.string.login_success, result.displayName),
                        Toast.LENGTH_SHORT,
                    ).show()
                    navigateToMain()
                }
                is AuthResult.EmailConfirmationNeeded -> {
                    MaterialAlertDialogBuilder(this@LoginActivity)
                        .setTitle("Pendaftaran Berhasil!")
                        .setMessage(
                            "Kami telah mengirim tautan konfirmasi ke ${result.email}. " +
                                "Silakan cek email Anda lalu masuk kembali (atau gunakan Mode Demo untuk mencoba sekarang).",
                        )
                        .setPositiveButton("Mengerti") { _, _ ->
                            binding.toggleAuthMode.check(R.id.btnModeLogin)
                        }
                        .show()
                }
                is AuthResult.Failure -> {
                    Snackbar.make(binding.root, result.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        isBusy = loading
        binding.progressAuth.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !loading
        binding.btnDemoMode.isEnabled = !loading
        binding.btnLogin.text = when {
            loading -> "Memproses..."
            isRegisterMode -> "Daftar & Mulai"
            else -> "Masuk"
        }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
