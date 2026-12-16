package com.sigapku.app

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

enum class FilterKategori {
    SEMUA,
    KEBAKARAN,
    MEDIS,
    KECELAKAAN,
    BENCANA_ALAM,
}

data class BerandaUiState(
    val kategori: List<Kategori> = emptyList(),
    val filterKategori: FilterKategori = FilterKategori.SEMUA,
    val filterBahaya: Set<String> = emptySet(),
    val query: String = "",
    val filterAktif: Boolean = false,
)

class BerandaViewModel : ViewModel() {

    private val kategoriSemua = mutableListOf<Kategori>()
    private var filterKategori = FilterKategori.SEMUA
    private var filterBahaya: Set<String> = emptySet()
    private var query = ""

    private val _uiState = MutableLiveData(BerandaUiState())
    val uiState: LiveData<BerandaUiState> = _uiState

    fun setKategori(kategori: List<Kategori>) {
        kategoriSemua.clear()
        kategoriSemua.addAll(kategori)
        publish()
    }

    fun setFilterKategori(filter: FilterKategori) {
        filterKategori = filter
        publish()
    }

    fun setFilterBahaya(levels: Set<String>) {
        filterBahaya = levels
        publish()
    }

    fun setQuery(value: String) {
        query = value
        publish()
    }

    fun resetFilter() {
        filterKategori = FilterKategori.SEMUA
        filterBahaya = emptySet()
        query = ""
        publish()
    }

    private fun publish() {
        val normalizedQuery = query.trim()
        val filtered = kategoriSemua.filter { kategori ->
            matchesCategory(kategori) &&
                (filterBahaya.isEmpty() || kategori.tingkatBahaya in filterBahaya) &&
                (normalizedQuery.isEmpty() || kategori.nama.contains(normalizedQuery, ignoreCase = true))
        }
        _uiState.value = BerandaUiState(
            kategori = filtered,
            filterKategori = filterKategori,
            filterBahaya = filterBahaya,
            query = query,
            filterAktif = filterKategori != FilterKategori.SEMUA ||
                filterBahaya.isNotEmpty() ||
                query.isNotBlank(),
        )
    }

    private fun matchesCategory(kategori: Kategori): Boolean = when (filterKategori) {
        FilterKategori.SEMUA -> true
        FilterKategori.KEBAKARAN -> kategori.jenis == Kategori.JenisKategori.KEBAKARAN
        FilterKategori.MEDIS -> kategori.jenis == Kategori.JenisKategori.MEDIS
        FilterKategori.KECELAKAAN -> kategori.jenis == Kategori.JenisKategori.KECELAKAAN
        FilterKategori.BENCANA_ALAM -> kategori.jenis == Kategori.JenisKategori.BENCANA_ALAM
    }
}
