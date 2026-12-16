package com.sigapku.app.pusatsiaga

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.sigapku.app.databinding.FragmentPeringatanBinding

class PeringatanFragment : Fragment() {

    private var _binding: FragmentPeringatanBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentPeringatanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.rvPeringatan.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPeringatan.setHasFixedSize(true)
        binding.rvPeringatan.adapter = PeringatanAdapter(PeringatanData.items(requireContext())) { item ->
            Toast.makeText(
                requireContext(),
                getString(com.sigapku.app.R.string.peringatan_selected, item.judul),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
