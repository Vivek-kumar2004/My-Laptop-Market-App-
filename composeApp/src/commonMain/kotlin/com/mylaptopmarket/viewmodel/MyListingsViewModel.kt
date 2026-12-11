package com.mylaptopmarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mylaptopmarket.model.Product
import com.mylaptopmarket.network.SessionManager
import com.mylaptopmarket.repository.ProductRepository
import com.mylaptopmarket.util.HomeCatalogStore
import com.mylaptopmarket.util.OfflineSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class MyListingsViewModel(private val repository: ProductRepository) : ViewModel() {

    private val _myProducts = MutableStateFlow<List<Product>>(emptyList())
    val myProducts: StateFlow<List<Product>> = _myProducts.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            OfflineSync.revision.collect { revision ->
                if (revision > 0) loadMyListings()
            }
        }
    }

    fun loadMyListings() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val session = SessionManager.currentSession.value
            if (session == null) {
                _myProducts.value = emptyList()
                _isLoading.value = false
                return@launch
            }
            val vendorId = session.id.toString()
            try {
                val products = repository.getMyListings(vendorId).firstOrNull()
                if (products != null) {
                    _myProducts.value = products
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val cached = HomeCatalogStore.ownListings(vendorId)
                if (cached.isNotEmpty()) {
                    _myProducts.value = cached
                } else if (_myProducts.value.isEmpty()) {
                    _error.value = e.message?.takeIf { it.isNotBlank() } ?: "Could not load your listings."
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
}