package com.example.serviconnecta.feature.client.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serviconnecta.feature.client.domain.model.Category
import com.example.serviconnecta.feature.client.domain.model.Provider
import com.example.serviconnecta.feature.client.domain.model.ServiceItem
import com.example.serviconnecta.feature.client.domain.usecase.GetClientHomeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ClientHomeUiState(
    val isLoading: Boolean = false,
    val deliveryAddress: String = "",
    val categories: List<Category> = emptyList(),
    val bestServices: List<ServiceItem> = emptyList(),
    val featuredWorkers: List<Provider> = emptyList(),
    val error: String? = null
)

class ClientHomeViewModel(
    private val getClientHomeUseCase: GetClientHomeUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClientHomeUiState())
    val uiState: StateFlow<ClientHomeUiState> = _uiState

    fun loadHome(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true, error = null)

                val data = getClientHomeUseCase(latitude, longitude)

                _uiState.value = ClientHomeUiState(
                    isLoading = false,
                    deliveryAddress = data.deliveryAddressLabel,
                    categories = data.categories,
                    bestServices = data.topServices,
                    featuredWorkers = data.featuredWorkers,
                    error = null
                )
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error al cargar el inicio"
                )
            }
        }
    }

    fun reset() {
        _uiState.value = ClientHomeUiState()
    }
}