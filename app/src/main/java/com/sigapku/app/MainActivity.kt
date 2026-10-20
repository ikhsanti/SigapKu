package com.sigapku.app

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.widget.SearchView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.sigapku.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var activeDestination = R.id.navigation_home
    private var categorySearchQuery = ""

    companion object {
        private const val PREF_NAME = "SigapKuPref"
        private const val KEY_IS_LOGIN = "isLogin"
        private const val KEY_SELECTED_DESTINATION = "selected_destination"
        private const val KEY_SEARCH_QUERY = "category_search_query"

        const val EXTRA_KATEGORI = "extra_kategori"
        private const val TAG_HOME = "fragment_home"
        private const val TAG_CONTACTS = "fragment_contacts"
        private const val TAG_PROFILE = "fragment_profile"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.root.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        setSupportActionBar(binding.toolbar)
        activeDestination = savedInstanceState?.getInt(KEY_SELECTED_DESTINATION) ?: R.id.navigation_home
        categorySearchQuery = savedInstanceState?.getString(KEY_SEARCH_QUERY).orEmpty()

        binding.bottomNavigation.selectedItemId = activeDestination
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            activeDestination = item.itemId
            showDestination(item.itemId)
            true
        }
        showDestination(activeDestination)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_SELECTED_DESTINATION, activeDestination)
        outState.putString(KEY_SEARCH_QUERY, categorySearchQuery)
        super.onSaveInstanceState(outState)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        val searchItem = menu.findItem(R.id.action_search)
        searchItem.isVisible = activeDestination == R.id.navigation_home
        val searchView = searchItem.actionView as? SearchView
        searchView?.queryHint = getString(R.string.search_categories_hint)
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                setCategorySearch(query.orEmpty())
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                setCategorySearch(newText.orEmpty())
                return true
            }
        })
        if (activeDestination == R.id.navigation_home && categorySearchQuery.isNotEmpty()) {
            searchItem.expandActionView()
            searchView?.setQuery(categorySearchQuery, false)
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return if (item.itemId == R.id.action_search) true else super.onOptionsItemSelected(item)
    }

    private fun setCategorySearch(query: String) {
        categorySearchQuery = query
        (supportFragmentManager.findFragmentByTag(TAG_HOME) as? BerandaFragment)?.setSearchQuery(query)
    }

    private fun showDestination(destinationId: Int) {
        val manager = supportFragmentManager
        val titles = mapOf(
            R.id.navigation_home to getString(R.string.nav_home),
            R.id.navigation_contacts to getString(R.string.nav_contacts),
            R.id.navigation_profile to getString(R.string.nav_profile),
        )
        val home = manager.findFragmentByTag(TAG_HOME) ?: BerandaFragment()
        val contacts = manager.findFragmentByTag(TAG_CONTACTS) ?: KontakDaruratFragment()
        val profile = manager.findFragmentByTag(TAG_PROFILE) ?: ProfilFragment()
        val transaction = manager.beginTransaction().setReorderingAllowed(true)
        addIfMissing(transaction, home, TAG_HOME)
        addIfMissing(transaction, contacts, TAG_CONTACTS)
        addIfMissing(transaction, profile, TAG_PROFILE)
        transaction.hide(home).hide(contacts).hide(profile)
        val selected = when (destinationId) {
            R.id.navigation_contacts -> contacts
            R.id.navigation_profile -> profile
            else -> home
        }
        transaction.show(selected).commit()
        supportActionBar?.title = titles[destinationId] ?: getString(R.string.nav_home)
        invalidateOptionsMenu()
    }

    private fun addIfMissing(transaction: androidx.fragment.app.FragmentTransaction, fragment: Fragment, tag: String) {
        if (!fragment.isAdded) transaction.add(R.id.fragmentContainer, fragment, tag)
    }

    fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.dialog_logout_title)
            .setMessage(R.string.dialog_logout_message)
            .setPositiveButton(R.string.dialog_logout_positive) { _, _ -> performLogout() }
            .setNegativeButton(R.string.dialog_logout_negative, null)
            .show()
    }

    private fun performLogout() {
        getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit {
            putBoolean(KEY_IS_LOGIN, false)
            remove(getString(R.string.preference_username_key))
        }
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
