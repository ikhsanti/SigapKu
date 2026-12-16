package com.sigapku.app.pusatsiaga

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class PusatSiagaTabsAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> PanduanFragment()
        1 -> PeringatanFragment()
        2 -> PerlengkapanFragment()
        else -> throw IllegalStateException("Posisi tidak valid")
    }
}
