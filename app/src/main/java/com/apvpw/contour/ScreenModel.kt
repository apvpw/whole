package com.apvpw.contour

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

internal class ScreenModel(application: Application) : AndroidViewModel(application) {
    private val store = NativeStore(application.filesDir)
    var snapshot by mutableStateOf<Snapshot?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init { refresh() }

    fun refresh() = update { store.read() }
    fun addEntry(scores: IntArray, note: String, focus: Int, done: () -> Unit) =
        update(done) { store.addEntry(scores, note, focus) }
    fun setFocus(id: Int, focus: Int) = update { store.setFocus(id, focus) }
    fun saveGoal(id: Int, area: Int, title: String, done: () -> Unit) = update(done) { store.saveGoal(id, area, title) }
    fun toggleGoal(id: Int) = update { store.toggleGoal(id) }
    fun removeGoal(id: Int) = update { store.removeGoal(id) }

    suspend fun compare(current: Int, previous: Int) = withContext(Dispatchers.IO) { store.compare(current, previous) }
    suspend fun trend(area: Int) = withContext(Dispatchers.IO) { store.trend(area) }
    suspend fun summarize(scores: IntArray) = withContext(Dispatchers.IO) { store.summarize(scores) }

    fun clearError() { error = null }

    private fun update(done: () -> Unit = {}, action: () -> Snapshot) {
        if (busy) return
        busy = true
        clearError()
        viewModelScope.launch {
            try {
                snapshot = withContext(Dispatchers.IO) { action() }
                done()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                error = errorText((exception as? StoreError)?.code)
            } finally {
                busy = false
            }
        }
    }
}

private fun errorText(code: String?) = when (code) {
    "scores" -> "Поставьте оценку от 1 до 10 каждой сфере."
    "note" -> "Сократите заметку до 500 символов."
    "title" -> "Введите название цели до 100 символов."
    "area" -> "Выберите сферу."
    "limit" -> "Достигнут предел числа записей."
    "missing" -> "Цель не найдена."
    "entry" -> "Оценка не найдена."
    "read" -> "Не удалось прочитать записи. Попробуйте открыть их снова."
    else -> "Не удалось сохранить изменения. Попробуйте ещё раз."
}
