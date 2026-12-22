package com.sigapku.app

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import com.sigapku.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var activeDestination = R.id.navigation_home
    private var categorySearchQuery = ""

    companion object {
        private const val KEY_SELECTED_DESTINATION = "selected_destination"
        private const val KEY_SEARCH_QUERY = "category_search_query"

        const val EXTRA_KATEGORI = "extra_kategori"
        private const val TAG_HOME = "fragment_home"
        private const val TAG_CONTACTS = "fragment_contacts"
        private const val TAG_PROFILE = "fragment_profile"
        private const val TAG_INFO = "fragment_info"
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
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val baseToolbarHeight = binding.toolbar.layoutParams.height
        val baseToolbarTop = binding.toolbar.paddingTop
        val baseBottomNavPad = binding.bottomNavigation.paddingBottom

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
            binding.bottomNavigation.setPadding(
                binding.bottomNavigation.paddingLeft,
                binding.bottomNavigation.paddingTop,
                binding.bottomNavigation.paddingRight,
                baseBottomNavPad + systemBars.bottom,
            )
            insets
        }
        ViewCompat.requestApplyInsets(binding.root)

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
        searchItem.icon?.mutate()?.setTint(getColor(R.color.putih))
        val searchView = searchItem.actionView as? SearchView
        searchView?.queryHint = getString(R.string.search_categories_hint)
        searchView?.findViewById<TextView>(androidx.appcompat.R.id.search_src_text)?.apply {
            setTextColor(getColor(R.color.putih))
            setHintTextColor(getColor(R.color.putih_80))
        }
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
        return when (item.itemId) {
            R.id.action_search -> true
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setCategorySearch(query: String) {
        categorySearchQuery = query
        (supportFragmentManager.findFragmentByTag(TAG_HOME) as? BerandaFragment)?.setSearchQuery(query)
    }

    fun clearCategorySearch() {
        categorySearchQuery = ""
        val searchView = binding.toolbar.menu.findItem(R.id.action_search)?.actionView as? SearchView
        if (searchView?.query?.isNotEmpty() == true) {
            searchView.setQuery("", false)
        } else {
            (supportFragmentManager.findFragmentByTag(TAG_HOME) as? BerandaFragment)?.setSearchQuery("")
        }
    }

    fun openNavigationTab(destinationId: Int) {
        if (destinationId in setOf(
                R.id.navigation_home,
                R.id.navigation_contacts,
                R.id.navigation_profile,
                R.id.navigation_info,
            )
        ) {
            binding.bottomNavigation.selectedItemId = destinationId
        }
    }

    private fun showDestination(destinationId: Int) {
        val manager = supportFragmentManager
        val titles = mapOf(
            R.id.navigation_home to getString(R.string.app_name),
            R.id.navigation_info to "Pantau Bencana",
            R.id.navigation_contacts to getString(R.string.emergency_contacts_title),
            R.id.navigation_profile to getString(R.string.nav_profile),
        )
        val home = manager.findFragmentByTag(TAG_HOME) ?: BerandaFragment()
        val contacts = manager.findFragmentByTag(TAG_CONTACTS) ?: KontakDaruratFragment()
        val profile = manager.findFragmentByTag(TAG_PROFILE) ?: ProfilFragment()
        val info = manager.findFragmentByTag(TAG_INFO) ?: InfoFragment()
        val transaction = manager.beginTransaction().setReorderingAllowed(true)
        addIfMissing(transaction, home, TAG_HOME)
        addIfMissing(transaction, contacts, TAG_CONTACTS)
        addIfMissing(transaction, profile, TAG_PROFILE)
        addIfMissing(transaction, info, TAG_INFO)
        transaction.hide(home).hide(contacts).hide(profile).hide(info)
        val selected = when (destinationId) {
            R.id.navigation_contacts -> contacts
            R.id.navigation_profile -> profile
            R.id.navigation_info -> info
            else -> home
        }
        transaction.show(selected).commit()
        supportActionBar?.title = titles[destinationId] ?: getString(R.string.app_name)
        invalidateOptionsMenu()
    }

    private fun addIfMissing(transaction: androidx.fragment.app.FragmentTransaction, fragment: Fragment, tag: String) {
        if (!fragment.isAdded) transaction.add(R.id.fragmentContainer, fragment, tag)
    }
}
