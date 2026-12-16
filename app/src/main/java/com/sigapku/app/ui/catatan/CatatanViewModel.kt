package com.sigapku.app.ui.catatan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sigapku.app.R
import com.sigapku.app.data.model.CatatanKejadian
import com.sigapku.app.data.repository.CatatanRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface CatatanUiState {
    data object Loading : CatatanUiState
    data class Success(
        val list: List<CatatanKejadian>,
        val isOffline: Boolean,
    ) : CatatanUiState
    data object Empty : CatatanUiState
    data object Error : CatatanUiState
}

sealed interface CatatanFormDetailState {
    data object Idle : CatatanFormDetailState
    data object Loading : CatatanFormDetailState
    data class Loaded(val catatan: CatatanKejadian) : CatatanFormDetailState
    data class Error(val message: String) : CatatanFormDetailState
}

sealed interface CatatanFormSubmitState {
    data object Idle : CatatanFormSubmitState
    data object Saving : CatatanFormSubmitState
    data object Success : CatatanFormSubmitState
    data class Error(val message: String) : CatatanFormSubmitState
}

// Mengelola state UI Catatan Kejadian dan form melalui CatatanRepository.
class CatatanViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CatatanRepository(application)

    private val _uiState = MutableStateFlow<CatatanUiState>(CatatanUiState.Loading)
    val uiState: StateFlow<CatatanUiState> = _uiState.asStateFlow()

    private val _actionMessage = MutableSharedFlow<String>()
    val actionMessage: SharedFlow<String> = _actionMessage.asSharedFlow()

    private val _formDetailState = MutableStateFlow<CatatanFormDetailState>(CatatanFormDetailState.Idle)
    val formDetailState: StateFlow<CatatanFormDetailState> = _formDetailState.asStateFlow()

    private val _formSubmitState = MutableStateFlow<CatatanFormSubmitState>(CatatanFormSubmitState.Idle)
    val formSubmitState: StateFlow<CatatanFormSubmitState> = _formSubmitState.asStateFlow()

    fun isOnline(): Boolean = repository.isOnline()

    fun muatCatatan(showLoading: Boolean = _uiState.value !is CatatanUiState.Success) {
        if (showLoading) {
            _uiState.value = CatatanUiState.Loading
        }
        viewModelScope.launch {
            if (repository.isOnline()) {
                try {
                    val list = withContext(Dispatchers.IO) { repository.refresh() }
                    _uiState.value = if (list.isEmpty()) {
                        CatatanUiState.Empty
                    } else {
                        CatatanUiState.Success(list = list, isOffline = false)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    tampilkanCacheAtauError()
                }
            } else {
                tampilkanCacheAtauError()
            }
        }
    }

    private suspend fun tampilkanCacheAtauError() {
        val cache = withContext(Dispatchers.IO) { repository.getCache() }
        _uiState.value = if (cache.isNotEmpty()) {
            CatatanUiState.Success(list = cache, isOffline = true)
        } else {
            CatatanUiState.Error
        }
    }

    fun hapusCatatan(id: Long) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { repository.hapus(id) }
                result.onSuccess {
                    val updatedList = withContext(Dispatchers.IO) { repository.getCache() }
                    _uiState.value = if (updatedList.isEmpty()) {
                        CatatanUiState.Empty
                    } else {
                        CatatanUiState.Success(list = updatedList, isOffline = false)
                    }
                }.onFailure { error ->
                    _actionMessage.emit(
                        error.message ?: getApplication<Application>().getString(R.string.catatan_delete_failed),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _actionMessage.emit(
                    getApplication<Application>().getString(R.string.catatan_delete_failed),
                )
            }
        }
    }

    fun muatCatatanUntukEdit(id: Long) {
        if (_formDetailState.value !is CatatanFormDetailState.Idle) return
        _formDetailState.value = CatatanFormDetailState.Loading
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { repository.getCatatanById(id) }
                result.onSuccess { catatan ->
                    _formDetailState.value = CatatanFormDetailState.Loaded(catatan)
                }.onFailure { error ->
                    _formDetailState.value = CatatanFormDetailState.Error(
                        error.message ?: getApplication<Application>().getString(R.string.catatan_load_failed),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _formDetailState.value = CatatanFormDetailState.Error(
                    getApplication<Application>().getString(R.string.catatan_load_failed),
                )
            }
        }
    }

    fun simpanCatatan(
        id: Long?,
        judul: String,
        kategori: String,
        tingkatBahaya: String,
        lokasi: String,
        deskripsi: String,
    ) {
        _formSubmitState.value = CatatanFormSubmitState.Saving
        val fallbackError = getApplication<Application>().getString(
            if (id == null) R.string.catatan_save_failed else R.string.catatan_update_failed,
        )
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    if (id == null) {
                        repository.tambah(judul, kategori, tingkatBahaya, lokasi, deskripsi)
                    } else {
                        repository.ubah(id, judul, kategori, tingkatBahaya, lokasi, deskripsi)
                    }
                }
                result.onSuccess {
                    _formSubmitState.value = CatatanFormSubmitState.Success
                }.onFailure { error ->
                    _formSubmitState.value = CatatanFormSubmitState.Error(
                        error.message ?: fallbackError,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _formSubmitState.value = CatatanFormSubmitState.Error(fallbackError)
            }
        }
    }

    fun consumeFormSubmitError() {
        if (_formSubmitState.value is CatatanFormSubmitState.Error) {
            _formSubmitState.value = CatatanFormSubmitState.Idle
        }
    }
}
