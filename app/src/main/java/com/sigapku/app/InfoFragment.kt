package com.sigapku.app

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import com.google.gson.Gson
import com.sigapku.app.data.model.PeringatanDarurat
import com.sigapku.app.data.remote.BmkgRetrofitClient
import com.sigapku.app.data.remote.GempaItem
import com.sigapku.app.data.repository.PeringatanRepository
import com.sigapku.app.databinding.FragmentInfoBinding
import com.sigapku.app.pusatsiaga.PusatSiagaActivity
import com.sigapku.app.ui.gempa.GempaActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class InfoFragment : Fragment() {

    private var _binding: FragmentInfoBinding? = null
    private val binding get() = _binding!!
    private lateinit var peringatanRepository: PeringatanRepository
    private val gson = Gson()

    private data class RadarPin(
        val lat: Double,
        val lng: Double,
        val title: String,
        val detail: String,
        val type: String, // "gempa" or "alert"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        peringatanRepository = PeringatanRepository(requireContext())

        binding.webRadarMap.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        binding.webRadarMap.webViewClient = WebViewClient()
        // Agar gesture geser peta tidak bentrok dengan ScrollView & SwipeRefreshLayout
        binding.webRadarMap.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                    v.parent.requestDisallowInterceptTouchEvent(true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.parent.requestDisallowInterceptTouchEvent(false)
            }
            false
        }

        binding.cardGempaLive.setOnClickListener { openGempa() }
        binding.btnLihatSemuaGempa.setOnClickListener { openGempa() }
        binding.btnLihatSemuaPeringatan.setOnClickListener { openPusatPeringatan() }

        binding.cardBmkg.setOnClickListener { openWebPage(R.string.info_bmkg_url, R.string.info_bmkg_title) }
        binding.cardBnpb.setOnClickListener { openWebPage(R.string.info_bnpb_url, R.string.info_bnpb_title) }
        binding.cardKemkes.setOnClickListener { openWebPage(R.string.info_kemkes_url, R.string.info_kemkes_title) }

        binding.swipePantau.setColorSchemeResources(R.color.merah_darurat)
        binding.swipePantau.setOnRefreshListener { loadLiveData() }

        loadLiveData()
    }

    private fun loadLiveData() {
        binding.swipePantau.isRefreshing = true
        viewLifecycleOwner.lifecycleScope.launch {
            val gempaList = runCatching {
                withContext(Dispatchers.IO) {
                    BmkgRetrofitClient.bmkgApi.getGempaTerkini().infoGempa?.gempa.orEmpty().take(5)
                }
            }.getOrDefault(emptyList())

            val allAlerts = runCatching {
                peringatanRepository.loadPeringatan().items
            }.getOrDefault(emptyList())

            if (_binding == null) return@launch
            binding.swipePantau.isRefreshing = false

            val latestGempa = gempaList.firstOrNull()
            if (latestGempa != null) {
                binding.tvPantauGempaMag.text = "M ${latestGempa.magnitude ?: "-"}"
                binding.tvPantauGempaRegion.text = latestGempa.wilayah ?: "Wilayah Indonesia"
                val waktu = listOfNotNull(latestGempa.tanggal, latestGempa.jam).joinToString(" • ")
                binding.tvPantauGempaMeta.text = "Kedalaman ${latestGempa.kedalaman ?: "-"} • $waktu"
            } else {
                binding.tvPantauGempaMag.text = "BMKG"
                binding.tvPantauGempaRegion.text = "Data Gempa Terkini"
                binding.tvPantauGempaMeta.text = "Ketuk untuk memuat daftar gempa resmi BMKG"
            }

            val nonBmkgAlerts = allAlerts.filterNot { it.isFromBmkg }.ifEmpty { allAlerts }.take(3)
            renderAlertPreview(nonBmkgAlerts)
            renderRadarMap(gempaList, allAlerts.filterNot { it.isFromBmkg })
        }
    }

    private fun renderRadarMap(gempaList: List<GempaItem>, alerts: List<PeringatanDarurat>) {
        val pins = mutableListOf<RadarPin>()
        alerts.forEach { a ->
            val lat = a.latitude
            val lng = a.longitude
            if (lat != null && lng != null) {
                pins.add(
                    RadarPin(
                        lat = lat,
                        lng = lng,
                        title = "[${a.tingkat}] ${a.judul}",
                        detail = "${a.wilayah} • ${a.sumber}",
                        type = "alert",
                    ),
                )
            }
        }
        gempaList.forEach { g ->
            val parts = g.coordinates?.split(",")?.map { it.trim() }
            val lat = parts?.getOrNull(0)?.toDoubleOrNull()
            val lng = parts?.getOrNull(1)?.toDoubleOrNull()
            if (lat != null && lng != null) {
                pins.add(
                    RadarPin(
                        lat = lat,
                        lng = lng,
                        title = "Gempa M ${g.magnitude ?: "-"}",
                        detail = "${g.wilayah ?: "Indonesia"} (${g.kedalaman ?: "-"})",
                        type = "gempa",
                    ),
                )
            }
        }

        binding.tvRadarPinCount.text = "${pins.size} Titik Aktif"
        val pinsJson = gson.toJson(pins)
        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
              <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
              <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
              <style>
                html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #eef2f6; font-family: sans-serif; }
                .leaflet-popup-content { font-size: 12px; line-height: 1.4; }
              </style>
            </head>
            <body>
              <div id="map"></div>
              <script>
                var pins = $pinsJson;
                var map = L.map('map', { zoomControl: true }).setView([0.507, 101.447], 5);
                L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                  maxZoom: 18,
                  attribution: '© OSM'
                }).addTo(map);
                var bounds = [];
                pins.forEach(function(p) {
                  var color = p.type === 'gempa' ? '#D32F2F' : '#FF6F00';
                  var marker = L.circleMarker([p.lat, p.lng], {
                    radius: p.type === 'gempa' ? 9 : 8,
                    fillColor: color,
                    color: '#FFFFFF',
                    weight: 2,
                    opacity: 1,
                    fillOpacity: 0.9
                  }).addTo(map);
                  marker.bindPopup('<b>' + p.title + '</b><br/>' + p.detail);
                  bounds.push([p.lat, p.lng]);
                });
                if (bounds.length > 0) {
                  map.fitBounds(bounds, { padding: [24, 24], maxZoom: 8 });
                }
              </script>
            </body>
            </html>
        """.trimIndent()

        binding.webRadarMap.loadDataWithBaseURL(
            "https://unpkg.com/",
            html,
            "text/html",
            "UTF-8",
            null,
        )
    }

    private fun renderAlertPreview(items: List<PeringatanDarurat>) {
        val container = binding.llPeringatanPreview
        container.removeAllViews()
        val ctx = requireContext()
        val dp = resources.displayMetrics.density

        if (items.isEmpty()) {
            val empty = TextView(ctx).apply {
                text = "Belum ada peringatan aktif. Ketuk Buka Pusat untuk melihat detail."
                textSize = 13f
                setTextColor(ctx.getColor(R.color.text_secondary))
                setPadding(0, (8 * dp).toInt(), 0, (8 * dp).toInt())
            }
            container.addView(empty)
            return
        }

        items.forEach { alert ->
            val card = MaterialCardView(ctx).apply {
                radius = 16f * dp
                cardElevation = 2f * dp
                setCardBackgroundColor(ctx.getColor(R.color.putih))
                strokeColor = ctx.getColor(R.color.card_subtle_stroke)
                strokeWidth = (1 * dp).toInt()
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = (8 * dp).toInt() }
                setOnClickListener { openPusatPeringatan() }
            }

            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                val pad = (14 * dp).toInt()
                setPadding(pad, pad, pad, pad)
            }

            val topRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val title = TextView(ctx).apply {
                text = alert.judul
                textSize = 14f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(ctx.getColor(R.color.hitam_pekat))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val (badgeBg, badgeText) = when (alert.tingkat) {
                "Awas" -> R.color.merah_darurat to R.color.putih
                "Siaga" -> R.color.oranye_siaga to R.color.putih
                else -> R.color.danger_medium to R.color.hitam_pekat
            }
            val badge = TextView(ctx).apply {
                text = alert.tingkat
                textSize = 10f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(ctx, badgeText))
                background = ContextCompat.getDrawable(ctx, R.drawable.bg_peringatan_badge)
                backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, badgeBg))
                setPadding((8 * dp).toInt(), (3 * dp).toInt(), (8 * dp).toInt(), (3 * dp).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { marginStart = (8 * dp).toInt() }
            }

            val sub = TextView(ctx).apply {
                text = "${alert.wilayah} • ${alert.sumber}"
                textSize = 12f
                setTextColor(ctx.getColor(R.color.text_secondary))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = (4 * dp).toInt() }
            }

            topRow.addView(title)
            topRow.addView(badge)
            box.addView(topRow)
            box.addView(sub)
            card.addView(box)
            container.addView(card)
        }
    }

    private fun openGempa() {
        startActivity(Intent(requireContext(), GempaActivity::class.java))
    }

    private fun openPusatPeringatan() {
        startActivity(
            Intent(requireContext(), PusatSiagaActivity::class.java)
                .putExtra(PusatSiagaActivity.EXTRA_INITIAL_TAB, 1),
        )
    }

    private fun openWebPage(urlRes: Int, titleRes: Int) {
        startActivity(
            Intent(requireContext(), WebViewActivity::class.java).apply {
                putExtra(WebViewActivity.EXTRA_URL, getString(urlRes))
                putExtra(WebViewActivity.EXTRA_JUDUL, getString(titleRes))
            },
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
