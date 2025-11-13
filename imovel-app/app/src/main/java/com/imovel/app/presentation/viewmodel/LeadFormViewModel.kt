package com.imovel.app.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imovel.app.domain.model.*
import com.imovel.app.domain.repository.LeadRepository
import com.imovel.app.utils.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

/**
 * ViewModel para o formulário de criação/edição de leads
 * Gerencia validação, salvamento e estado do formulário
 */
@HiltViewModel
class LeadFormViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val leadRepository: LeadRepository
) : ViewModel() {
    
    private val leadId: String? = savedStateHandle["leadId"]
    private val isEditMode = leadId != null
    
    private val _state = MutableStateFlow(LeadFormState())
    val state: StateFlow<LeadFormState> = _state.asStateFlow()
    
    private val _event = MutableSharedFlow<LeadFormEvent>()
    val event: SharedFlow<LeadFormEvent> = _event.asSharedFlow()
    
    init {
        if (isEditMode) {
            loadLead()
        }
        observeValidation()
    }
    
    // ===== CARREGAMENTO DE DADOS =====
    
    private fun loadLead() {
        viewModelScope.launch {
            try {
                _state.update { it.copy(isLoading = true, error = null) }
                
                leadId?.let { id ->
                    leadRepository.getLeadById(id).collect { lead ->
                        if (lead != null) {
                            populateFormWithLead(lead)
                        } else {
                            _state.update { it.copy(error = "Lead não encontrado") }
                        }
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = "Erro ao carregar lead") }
            }
        }
    }
    
    private fun populateFormWithLead(lead: Lead) {
        _state.update { currentState ->
            currentState.copy(
                leadId = lead.id,
                name = lead.name,
                email = lead.email,
                phone = lead.phone,
                whatsapp = lead.whatsapp,
                address = lead.address,
                city = lead.city,
                state = lead.state,
                zipCode = lead.zipCode,
                country = lead.country,
                status = lead.status,
                source = lead.source,
                budget = lead.budget.toString(),
                budgetMin = lead.budgetMin.toString(),
                budgetMax = lead.budgetMax.toString(),
                propertyTypePreference = lead.propertyTypePreference,
                bedroomsPreferred = lead.bedroomsPreferred.toString(),
                areaMin = lead.areaMin.toString(),
                areaMax = lead.areaMax.toString(),
                locationPreference = lead.locationPreference,
                urgencyLevel = lead.urgencyLevel,
                financing = lead.financing,
                existingProperty = lead.existingProperty,
                propertyToSell = lead.propertyToSell,
                notes = lead.notes,
                corretorId = lead.corretorId,
                isActive = lead.isActive,
                isFavorite = lead.isFavorite,
                isPriority = lead.isPriority,
                isLoading = false,
                isEditMode = true
            )
        }
    }
    
    // ===== VALIDAÇÃO =====
    
    private fun observeValidation() {
        viewModelScope.launch {
            _state.collect { currentState ->
                val errors = validateForm(currentState)
                _state.update { it.copy(errors = errors) }
            }
        }
    }
    
    private fun validateForm(state: LeadFormState): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        
        // Validação de campos obrigatórios
        if (state.name.isBlank()) {
            errors["name"] = "Nome é obrigatório"
        }
        
        if (state.email.isBlank()) {
            errors["email"] = "Email é obrigatório"
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(state.email).matches()) {
            errors["email"] = "Email inválido"
        }
        
        if (state.phone.isBlank()) {
            errors["phone"] = "Telefone é obrigatório"
        } else if (!isValidPhone(state.phone)) {
            errors["phone"] = "Telefone inválido"
        }
        
        // Validação de orçamento
        val budget = state.budget.toDoubleOrNull()
        if (budget != null && budget < 0) {
            errors["budget"] = "Orçamento deve ser positivo"
        }
        
        // Validação de intervals de valores
        val budgetMin = state.budgetMin.toDoubleOrNull() ?: 0.0
        val budgetMax = state.budgetMax.toDoubleOrNull() ?: 0.0
        if (budgetMax > 0 && budgetMin > budgetMax) {
            errors["budgetRange"] = "Valor mínimo não pode ser maior que máximo"
        }
        
        // Validação de área
        val areaMin = state.areaMin.toDoubleOrNull() ?: 0.0
        val areaMax = state.areaMax.toDoubleOrNull() ?: 0.0
        if (areaMax > 0 && areaMin > areaMax) {
            errors["areaRange"] = "Área mínima não pode ser maior que máxima"
        }
        
        return errors
    }
    
    private fun isValidPhone(phone: String): Boolean {
        val cleaned = phone.replace(Regex("[^0-9]"), "")
        return cleaned.length >= 10 && cleaned.length <= 11
    }
    
    // ===== ATUALIZAÇÃO DE CAMPOS =====
    
    fun updateName(name: String) {
        _state.update { it.copy(name = name) }
    }
    
    fun updateEmail(email: String) {
        _state.update { it.copy(email = email) }
    }
    
    fun updatePhone(phone: String) {
        _state.update { it.copy(phone = phone) }
    }
    
    fun updateWhatsapp(whatsapp: String) {
        _state.update { it.copy(whatsapp = whatsapp) }
    }
    
    fun updateAddress(address: String) {
        _state.update { it.copy(address = address) }
    }
    
    fun updateCity(city: String) {
        _state.update { it.copy(city = city) }
    }
    
    fun updateState(state: String) {
        _state.update { it.copy(state = state) }
    }
    
    fun updateZipCode(zipCode: String) {
        _state.update { it.copy(zipCode = zipCode) }
    }
    
    fun updateCountry(country: String) {
        _state.update { it.copy(country = country) }
    }
    
    fun updateStatus(status: LeadStatus) {
        _state.update { it.copy(status = status) }
    }
    
    fun updateSource(source: LeadSource) {
        _state.update { it.copy(source = source) }
    }
    
    fun updateBudget(budget: String) {
        _state.update { it.copy(budget = budget) }
    }
    
    fun updateBudgetMin(budgetMin: String) {
        _state.update { it.copy(budgetMin = budgetMin) }
    }
    
    fun updateBudgetMax(budgetMax: String) {
        _state.update { it.copy(budgetMax = budgetMax) }
    }
    
    fun updatePropertyTypePreference(propertyType: String) {
        _state.update { it.copy(propertyTypePreference = propertyType) }
    }
    
    fun updateBedroomsPreferred(bedrooms: String) {
        _state.update { it.copy(bedroomsPreferred = bedrooms) }
    }
    
    fun updateAreaMin(areaMin: String) {
        _state.update { it.copy(areaMin = areaMin) }
    }
    
    fun updateAreaMax(areaMax: String) {
        _state.update { it.copy(areaMax = areaMax) }
    }
    
    fun updateLocationPreference(location: String) {
        _state.update { it.copy(locationPreference = location) }
    }
    
    fun updateUrgencyLevel(urgency: String) {
        _state.update { it.copy(urgencyLevel = urgency) }
    }
    
    fun updateFinancing(financing: String) {
        _state.update { it.copy(financing = financing) }
    }
    
    fun toggleExistingProperty() {
        _state.update { it.copy(existingProperty = !it.existingProperty) }
    }
    
    fun togglePropertyToSell() {
        _state.update { it.copy(propertyToSell = !it.propertyToSell) }
    }
    
    fun updateNotes(notes: String) {
        _state.update { it.copy(notes = notes) }
    }
    
    fun updateCorretorId(corretorId: String?) {
        _state.update { it.copy(corretorId = corretorId) }
    }
    
    fun toggleIsFavorite() {
        _state.update { it.copy(isFavorite = !it.isFavorite) }
    }
    
    fun toggleIsPriority() {
        _state.update { it.copy(isPriority = !it.isPriority) }
    }
    
    // ===== CALCULAÇÃO DE SCORE =====
    
    fun calculateScore() {
        viewModelScope.launch {
            val currentState = _state.value
            var score = 0
            
            // Critérios de score
            if (currentState.budget.toDoubleOrNull() ?: 0.0 > 500000) score += 20
            else if (currentState.budget.toDoubleOrNull() ?: 0.0 > 300000) score += 15
            else if (currentState.budget.toDoubleOrNull() ?: 0.0 > 100000) score += 10
            
            if (currentState.urgencyLevel.contains("Urgente")) score += 25
            else if (currentState.urgencyLevel.contains("1-3 meses")) score += 20
            else if (currentState.urgencyLevel.contains("3-6 meses")) score += 10
            
            if (currentState.existingProperty) score += 15
            if (currentState.propertyToSell) score += 10
            
            when (currentState.source) {
                LeadSource.REFERRAL -> score += 15
                LeadSource.WEBSITE -> score += 10
                LeadSource.PORTAL -> score += 10
                LeadSource.MANUAL -> score += 5
                else -> score += 8
            }
            
            val qualificationLevel = when {
                score >= 80 -> "High"
                score >= 60 -> "Medium"
                score >= 40 -> "Low"
                else -> "Very Low"
            }
            
            _state.update { it.copy(score = score, qualificationLevel = qualificationLevel) }
        }
    }
    
    // ===== SALVAMENTO =====
    
    fun saveLead() {
        viewModelScope.launch {
            val currentState = _state.value
            val errors = validateForm(currentState)
            
            if (errors.isNotEmpty()) {
                _event.emit(LeadFormEvent.ShowValidationErrors(errors))
                return@launch
            }
            
            try {
                _state.update { it.copy(isSaving = true, error = null) }
                
                val lead = createLeadFromState(currentState)
                val result = if (isEditMode) {
                    leadRepository.updateLead(lead)
                } else {
                    val createResult = leadRepository.createLead(lead)
                    when (createResult) {
                        is Result.Success -> Result.Success(Unit)
                        is Result.Error -> createResult
                    }
                }
                
                when (result) {
                    is Result.Success -> {
                        _event.emit(LeadFormEvent.ShowMessage("Lead ${if (isEditMode) "atualizado" else "criado"} com sucesso"))
                        _event.emit(LeadFormEvent.LeadSaved(isEditMode))
                    }
                    is Result.Error -> {
                        _state.update { it.copy(error = result.message, isSaving = false) }
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(error = "Erro ao salvar lead: ${e.message}", isSaving = false) }
            }
        }
    }
    
    private fun createLeadFromState(state: LeadFormState): Lead {
        return Lead(
            id = state.leadId ?: UUID.randomUUID().toString(),
            name = state.name.trim(),
            email = state.email.trim().lowercase(),
            phone = state.phone.trim(),
            whatsapp = state.whatsapp.trim(),
            address = state.address.trim(),
            city = state.city.trim(),
            state = state.state.trim().uppercase(),
            zipCode = state.zipCode.trim(),
            country = state.country.trim(),
            status = state.status,
            source = state.source,
            score = state.score,
            qualificationLevel = state.qualificationLevel,
            budget = state.budget.toDoubleOrNull() ?: 0.0,
            budgetMin = state.budgetMin.toDoubleOrNull() ?: 0.0,
            budgetMax = state.budgetMax.toDoubleOrNull() ?: 0.0,
            propertyTypePreference = state.propertyTypePreference,
            bedroomsPreferred = state.bedroomsPreferred.toIntOrNull() ?: 0,
            areaMin = state.areaMin.toDoubleOrNull() ?: 0.0,
            areaMax = state.areaMax.toDoubleOrNull() ?: 0.0,
            locationPreference = state.locationPreference,
            urgencyLevel = state.urgencyLevel,
            financing = state.financing,
            existingProperty = state.existingProperty,
            propertyToSell = state.propertyToSell,
            notes = state.notes.trim(),
            corretorId = state.corretorId,
            createdAt = if (isEditMode) System.currentTimeMillis() else state.createdAt,
            updatedAt = System.currentTimeMillis(),
            isActive = state.isActive,
            isFavorite = state.isFavorite,
            isPriority = state.isPriority
        )
    }
    
    // ===== NAVEGAÇÃO =====
    
    fun navigateBack() {
        viewModelScope.launch {
            _event.emit(LeadFormEvent.NavigateBack)
        }
    }
    
    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}

// ===== DATA CLASSES =====

data class LeadFormState(
    val leadId: String? = null,
    val isEditMode: Boolean = false,
    
    // Dados pessoais
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    
    // Endereço
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val zipCode: String = "",
    val country: String = "Brasil",
    
    // Qualificação
    val status: LeadStatus = LeadStatus.NOVO,
    val source: LeadSource = LeadSource.MANUAL,
    val score: Int = 0,
    val qualificationLevel: String = "",
    
    // Critérios de busca
    val budget: String = "",
    val budgetMin: String = "",
    val budgetMax: String = "",
    val propertyTypePreference: String = "",
    val bedroomsPreferred: String = "",
    val areaMin: String = "",
    val areaMax: String = "",
    val locationPreference: String = "",
    
    // Necessidade
    val urgencyLevel: String = "",
    val financing: String = "",
    val existingProperty: Boolean = false,
    val propertyToSell: Boolean = false,
    val notes: String = "",
    
    // Atribuição
    val corretorId: String? = null,
    
    // Flags
    val isActive: Boolean = true,
    val isFavorite: Boolean = false,
    val isPriority: Boolean = false,
    
    // Timestamps
    val createdAt: Long = System.currentTimeMillis(),
    
    // Estado da UI
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val errors: Map<String, String> = emptyMap()
)

sealed class LeadFormEvent {
    data class ShowMessage(val message: String) : LeadFormEvent()
    data class ShowError(val message: String) : LeadFormEvent()
    data class ShowValidationErrors(val errors: Map<String, String>) : LeadFormEvent()
    data class LeadSaved(val isEditMode: Boolean) : LeadFormEvent()
    object NavigateBack : LeadFormEvent()
}