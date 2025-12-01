package com.example.serviconnecta.feature.client.ui.locations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serviconnecta.feature.client.data.MockClientRepository
import com.example.serviconnecta.feature.client.domain.model.Location
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClientLocationsUiState(
    val isLoading: Boolean = false,
    val locations: List<Location> = emptyList(),
    val errorMessage: String? = null,
    val showAddDialog: Boolean = false
)

class ClientLocationsViewModel(
    private val repository: MockClientRepository = MockClientRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClientLocationsUiState())
    val uiState: StateFlow<ClientLocationsUiState> = _uiState.asStateFlow()

    init {
        loadLocations()
    }

    private fun loadLocations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val result = repository.getLocations()

            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        locations = result.getOrDefault(emptyList()),
                        errorMessage = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al cargar ubicaciones"
                    )
                }
            }
        }
    }

    fun deleteLocation(locationId: String) {
        viewModelScope.launch {
            val result = repository.deleteLocation(locationId)
            if (result.isSuccess) {
                loadLocations() // Recargar la lista
            }
        }
    }

    fun addLocation(label: String, address: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val result = repository.createLocation(label, address)

            if (result.isSuccess) {
                _uiState.update { it.copy(showAddDialog = false) }
                loadLocations()
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Error al agregar ubicación"
                    )
                }
            }
        }
    }

    fun showAddDialog() {
        _uiState.update { it.copy(showAddDialog = true) }
    }

    fun hideAddDialog() {
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun refresh() {
        loadLocations()
    }
}
