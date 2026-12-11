package com.example.enkkaufsliste

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.enkkaufsliste.data.ApiException
import com.example.enkkaufsliste.data.AppDatabase
import com.example.enkkaufsliste.data.ShoppingItem
import com.example.enkkaufsliste.data.ShoppingList
import com.example.enkkaufsliste.data.SyncRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class ItemViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).itemDao()
    private val repo = SyncRepository(app)

    private fun str(id: Int): String = getApplication<Application>().getString(id)

    val ready = MutableStateFlow(false)
    val currentListId = MutableStateFlow<String?>(repo.currentListId)
    val alexaListId = MutableStateFlow<String?>(repo.alexaListId)

    val lists: StateFlow<List<ShoppingList>> = dao.observeLists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentList: StateFlow<ShoppingList?> =
        combine(lists, currentListId) { l, id -> l.firstOrNull { it.id == id } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val openCounts: StateFlow<Map<String, Int>> = dao.observeOpenCounts()
        .map { rows -> rows.associate { it.listId to it.cnt } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val items: StateFlow<List<ShoppingItem>> = currentListId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.observeItems(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suggestions = MutableStateFlow<List<String>>(emptyList())

    /** false, wenn der letzte Abgleich nicht geklappt hat (z. B. offline) */
    val online = MutableStateFlow(true)

    val pin = MutableStateFlow<String?>(null)
    val alexaPin = MutableStateFlow<String?>(null)
    val error = MutableStateFlow<String?>(null)

    private var pollJob: Job? = null

    init {
        viewModelScope.launch {
            repo.init()
            currentListId.value = repo.currentListId
            ready.value = true
        }
    }

    fun startAutoSync() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (true) {
                if (ready.value) online.value = repo.syncAll()
                delay(5000)
            }
        }
    }

    fun stopAutoSync() {
        pollJob?.cancel()
        pollJob = null
    }

    private suspend fun afterChange() {
        val id = currentListId.value ?: return
        val list = dao.getList(id) ?: return
        if (list.remoteId != null) online.value = repo.syncList(id)
    }

    // ---- Artikel ----

    fun add(name: String, quantity: String) {
        val n = name.trim()
        val listId = currentListId.value
        if (n.isEmpty() || listId == null) return
        viewModelScope.launch {
            dao.upsert(
                ShoppingItem(listId = listId, name = n, quantity = quantity.trim().ifEmpty { "1" })
            )
            suggestions.value = emptyList()
            afterChange()
        }
    }

    fun setChecked(item: ShoppingItem, checked: Boolean) {
        viewModelScope.launch {
            dao.setChecked(item.id, checked, System.currentTimeMillis())
            afterChange()
        }
    }

    fun delete(item: ShoppingItem) {
        viewModelScope.launch {
            dao.markDeleted(item.id, System.currentTimeMillis())
            afterChange()
        }
    }

    fun edit(item: ShoppingItem, name: String, quantity: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch {
            dao.updateText(item.id, n, quantity.trim().ifEmpty { "1" }, System.currentTimeMillis())
            afterChange()
        }
    }

    fun clearChecked() {
        val listId = currentListId.value ?: return
        viewModelScope.launch {
            dao.clearChecked(listId, System.currentTimeMillis())
            afterChange()
        }
    }

    fun updateSuggestions(input: String) {
        val p = input.trim()
        if (p.isEmpty()) {
            suggestions.value = emptyList()
            return
        }
        viewModelScope.launch {
            suggestions.value = dao.suggestions(p).filter { !it.equals(p, ignoreCase = true) }
        }
    }

    // ---- Listen ----

    fun selectList(id: String) {
        repo.currentListId = id
        currentListId.value = id
        online.value = true
        viewModelScope.launch { afterChange() }
    }

    fun createList(name: String, color: Int) {
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch {
            val id = repo.createLocalList(n, color)
            selectList(id)
        }
    }

    fun updateCurrentList(name: String, color: Int) {
        val id = currentListId.value ?: return
        val n = name.trim()
        if (n.isEmpty()) return
        viewModelScope.launch { repo.updateMeta(id, n, color) }
    }

    fun joinWithPin(input: String, onDone: () -> Unit) {
        val p = input.filter { it.isDigit() }
        if (p.length != 6) {
            error.value = str(R.string.error_pin_digits)
            return
        }
        viewModelScope.launch {
            try {
                val id = repo.joinWithPin(p)
                selectList(id)
                error.value = null
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                error.value = if (e.code == 404) str(R.string.error_pin_invalid) else str(R.string.error_network)
            } catch (e: Exception) {
                error.value = str(R.string.error_network)
            }
        }
    }

    fun showPin() {
        val id = currentListId.value ?: return
        viewModelScope.launch {
            try {
                pin.value = repo.createPin(id)
                error.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = str(R.string.error_network)
            }
        }
    }

    fun dismissPin() {
        pin.value = null
    }

    fun showAlexaPin() {
        val id = currentListId.value ?: return
        viewModelScope.launch {
            try {
                alexaPin.value = repo.createPin(id)
                error.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = str(R.string.error_network)
            }
        }
    }

    fun confirmAlexa() {
        val id = currentListId.value ?: return
        repo.alexaListId = id
        alexaListId.value = id
        alexaPin.value = null
    }

    fun dismissAlexa() {
        alexaPin.value = null
    }

    fun leaveCurrentList() {
        val id = currentListId.value ?: return
        viewModelScope.launch {
            repo.leaveList(id)
            currentListId.value = repo.currentListId
            if (alexaListId.value == id) {
                repo.alexaListId = null
                alexaListId.value = null
            }
            pin.value = null
            error.value = null
        }
    }

    fun clearError() {
        error.value = null
    }
}