package com.discgolf.card

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.discgolf.card.data.FileTransfer
import com.discgolf.card.data.ImportResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Holds the outcome of an "open with" import across activity recreation. */
class ImportViewModel(private val fileTransfer: FileTransfer) : ViewModel() {

    private val _outcome = MutableStateFlow<Result<ImportResult>?>(null)
    val outcome: StateFlow<Result<ImportResult>?> = _outcome.asStateFlow()

    fun import(uri: Uri) {
        viewModelScope.launch {
            _outcome.value = fileTransfer.import(uri)
        }
    }

    fun dismiss() {
        _outcome.value = null
    }

    companion object {
        fun factory(fileTransfer: FileTransfer) = viewModelFactory {
            initializer { ImportViewModel(fileTransfer) }
        }
    }
}
