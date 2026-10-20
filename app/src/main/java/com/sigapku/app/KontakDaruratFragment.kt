package com.sigapku.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.sigapku.app.databinding.FragmentKontakDaruratBinding

class KontakDaruratFragment : Fragment() {

    private var _binding: FragmentKontakDaruratBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentKontakDaruratBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val contacts = listOf(
            R.string.contact_general to R.string.contact_general_number,
            R.string.contact_police to R.string.contact_police_number,
            R.string.contact_ambulance to R.string.contact_ambulance_number,
            R.string.contact_fire to R.string.contact_fire_number,
            R.string.contact_basarnas to R.string.contact_basarnas_number,
            R.string.contact_bnpb to R.string.contact_bnpb_number,
            R.string.contact_pln to R.string.contact_pln_number,
        ).map { (name, number) ->
            KontakDarurat(getString(name), getString(number))
        }
        binding.rvEmergencyContacts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEmergencyContacts.adapter = KontakDaruratAdapter(contacts)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
