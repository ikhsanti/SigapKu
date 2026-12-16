package com.sigapku.app

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.sigapku.app.databinding.FragmentInfoBinding

class InfoFragment : Fragment() {

    private var _binding: FragmentInfoBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.cardBmkg.setOnClickListener {
            openWebPage(R.string.info_bmkg_url, R.string.info_bmkg_title)
        }
        binding.cardBnpb.setOnClickListener {
            openWebPage(R.string.info_bnpb_url, R.string.info_bnpb_title)
        }
        binding.cardKemkes.setOnClickListener {
            openWebPage(R.string.info_kemkes_url, R.string.info_kemkes_title)
        }
    }

    private fun openWebPage(urlRes: Int, titleRes: Int) {
        startActivity(Intent(requireContext(), WebViewActivity::class.java).apply {
            putExtra(WebViewActivity.EXTRA_URL, getString(urlRes))
            putExtra(WebViewActivity.EXTRA_JUDUL, getString(titleRes))
        })
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
