package com.palmnote.ui.settings
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.palmnote.data.db.dao.BillRecycleBinDao
import com.palmnote.data.db.dao.LifeRecycleBinDao
import com.palmnote.data.db.entity.BillRecycleBin
import com.palmnote.data.db.entity.LifeRecycleBin
import com.palmnote.domain.repository.BillRepository
import com.palmnote.domain.repository.LifeItemRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch


@Stable
data class RecycleBinState(
    val deletedBills: List<BillRecycleBin> = emptyList(),
    val deletedLifeItems: List<LifeRecycleBin> = emptyList()
)

@HiltViewModel
class RecycleBinViewModel @Inject constructor(
    private val billRecycleBinDao: BillRecycleBinDao,
    private val lifeRecycleBinDao: LifeRecycleBinDao,
    private val billRepository: BillRepository,
    private val lifeItemRepository: LifeItemRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RecycleBinState())
    val state: StateFlow<RecycleBinState> = _state.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            combine(                billRecycleBinDao.getAll(),
                lifeRecycleBinDao.getTopLevel() ) { bills, lifeItems -> RecycleBinState(deletedBills = bills, deletedLifeItems = lifeItems) }.collect { _state.value = it }
        }
    }
    fun restoreBill(id: Long) { viewModelScope.launch { billRepository.restoreBill(id) } }
    fun restoreLifeItem(id: Long) { viewModelScope.launch { lifeItemRepository.restoreRecycled(id) } }
    fun hardDeleteBill(id: Long) { viewModelScope.launch { billRepository.hardDeleteBill(id) } }
    fun hardDeleteLifeItem(id: Long) { viewModelScope.launch { lifeItemRepository.hardDeleteRecycled(id) } }

    fun clearAll() {
        viewModelScope.launch {
            val current = state.value
            current.deletedBills.forEach { billRepository.hardDeleteBill(it.id) }
            current.deletedLifeItems.forEach { lifeItemRepository.hardDeleteRecycled(it.id) }
        }
    }
}
