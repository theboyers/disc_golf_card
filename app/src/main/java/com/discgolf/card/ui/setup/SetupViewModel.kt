package com.discgolf.card.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.discgolf.card.data.MAX_HOLES
import com.discgolf.card.data.MAX_PLAYERS
import com.discgolf.card.data.RoundConfig
import com.discgolf.card.data.RoundEntity
import com.discgolf.card.data.RoundRepository
import com.discgolf.card.data.RoundTag
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class PlayerInput(val id: String = UUID.randomUUID().toString(), val name: String = "")

data class SetupErrors(
    val courseRequired: Boolean = false,
    val holeCountInvalid: Boolean = false,
    val startingHoleInvalid: Boolean = false,
    val overallParInvalid: Boolean = false,
    val blankPlayerIds: Set<String> = emptySet()
) {
    val hasErrors: Boolean
        get() = courseRequired || holeCountInvalid || startingHoleInvalid ||
            overallParInvalid || blankPlayerIds.isNotEmpty()
}

data class SetupUiState(
    val courseName: String = "",
    val layoutName: String = "",
    val players: List<PlayerInput> = listOf(PlayerInput()),
    val holeCountText: String = "18",
    val startingHoleText: String = "1",
    val overallParText: String = "",
    val tags: Set<RoundTag> = emptySet(),
    val errors: SetupErrors = SetupErrors(),
    val isStarting: Boolean = false,
    val showDraftWarning: Boolean = false,
    val isPrefilled: Boolean = false,
    val isParPrefilled: Boolean = false
) {
    val holeCount: Int? get() = holeCountText.toIntOrNull()?.takeIf { it in 1..MAX_HOLES }
    val canAddPlayer: Boolean get() = players.size < MAX_PLAYERS
}

sealed interface SetupEvent {
    data class OpenScorecard(val roundId: String) : SetupEvent
}

class SetupViewModel(private val repository: RoundRepository) : ViewModel() {

    private val _state = MutableStateFlow(SetupUiState())
    val state: StateFlow<SetupUiState> = _state.asStateFlow()

    val draft: StateFlow<RoundEntity?> = repository.observeDraft()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _events = Channel<SetupEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            // Wait for real history so a form opened before an import still gets seeded.
            val latest = repository.observeHistory().first { it.isNotEmpty() }.first()
            val current = _state.value
            val seeded = seedFromRound(latest, current)
            if (seeded !== current) {
                _state.value = seeded.copy(
                    isPrefilled = true,
                    isParPrefilled = seeded.overallParText.isNotEmpty()
                )
            }
        }
    }

    fun onCourseChange(value: String) = update {
        if (courseName == value) {
            this
        } else {
            val cleared = clearParIfPrefilled()
            cleared.copy(
                courseName = value,
                errors = cleared.errors.copy(courseRequired = false),
                isPrefilled = false
            )
        }
    }

    fun onLayoutChange(value: String) = update {
        if (layoutName == value) {
            this
        } else {
            clearParIfPrefilled().copy(layoutName = value, isPrefilled = false)
        }
    }

    fun onHoleCountChange(value: String) = update {
        val text = value.take(2)
        if (text == holeCountText) {
            this
        } else {
            val cleared = clearParIfPrefilled()
            cleared.copy(
                holeCountText = text,
                errors = cleared.errors.copy(holeCountInvalid = false, startingHoleInvalid = false),
                isPrefilled = false
            )
        }
    }

    fun onHolePreset(value: Int) = update {
        val text = value.toString()
        if (text == holeCountText) {
            this
        } else {
            val cleared = clearParIfPrefilled()
            cleared.copy(
                holeCountText = text,
                errors = cleared.errors.copy(holeCountInvalid = false, startingHoleInvalid = false),
                isPrefilled = false
            )
        }
    }

    fun onStartingHoleChange(value: String) = update {
        val text = value.take(2)
        if (text == startingHoleText) {
            this
        } else {
            copy(
                startingHoleText = text,
                errors = errors.copy(startingHoleInvalid = false),
                isPrefilled = false
            )
        }
    }

    fun onOverallParChange(value: String) = update {
        val text = value.take(3)
        if (text == overallParText) {
            this
        } else {
            copy(
                overallParText = text,
                errors = errors.copy(overallParInvalid = false),
                isParPrefilled = false,
                isPrefilled = false
            )
        }
    }

    fun addPlayer() = update {
        if (players.size >= MAX_PLAYERS) {
            this
        } else {
            copy(players = players + PlayerInput(), isPrefilled = false)
        }
    }

    fun removePlayer(id: String) = update {
        if (players.size <= 1 || players.none { it.id == id }) {
            this
        } else {
            copy(players = players.filterNot { it.id == id }, isPrefilled = false)
        }
    }

    fun toggleTag(tag: RoundTag) = update {
        copy(tags = if (tag in tags) tags - tag else tags + tag, isPrefilled = false)
    }

    fun onPlayerNameChange(id: String, name: String) = update {
        val player = players.firstOrNull { it.id == id }
        if (player == null || player.name == name) {
            this
        } else {
            copy(
                players = players.map { if (it.id == id) it.copy(name = name) else it },
                errors = errors.copy(blankPlayerIds = errors.blankPlayerIds - id),
                isPrefilled = false
            )
        }
    }

    /** Drops the last-round seed so nothing the user typed can be wiped by the Clear action. */
    fun clearPrefill() {
        val current = _state.value
        if (!current.isPrefilled || current.isStarting) return
        _state.value = SetupUiState()
    }

    fun onStartClicked() {
        val current = _state.value
        val errors = validate(current)
        if (errors.hasErrors) {
            _state.value = current.copy(errors = errors)
            return
        }
        if (draft.value != null) {
            _state.value = current.copy(showDraftWarning = true)
            return
        }
        startRound()
    }

    fun dismissDraftWarning() = update { copy(showDraftWarning = false) }

    fun confirmDiscardDraftAndStart() {
        _state.value = _state.value.copy(showDraftWarning = false)
        startRound(discardDraftFirst = true)
    }

    fun discardDraft() {
        val currentDraft = draft.value ?: return
        viewModelScope.launch { repository.discardDraft(currentDraft.id) }
    }

    fun onDraftResumed() = update { copy(showDraftWarning = false) }

    private fun startRound(discardDraftFirst: Boolean = false) {
        val current = _state.value
        val holeCount = current.holeCount ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isStarting = true)
            if (discardDraftFirst) draft.value?.let { repository.discardDraft(it.id) }
            val roundId = repository.startRound(
                RoundConfig(
                    courseName = current.courseName,
                    layoutName = current.layoutName,
                    players = current.players.map { it.name },
                    overallPar = current.overallParText.toIntOrNull(),
                    holeCount = holeCount,
                    startingHole = current.startingHoleText.toIntOrNull() ?: 1,
                    tags = current.tags
                )
            )
            _state.value = _state.value.copy(isStarting = false)
            _events.send(SetupEvent.OpenScorecard(roundId))
        }
    }

    private fun update(block: SetupUiState.() -> SetupUiState) {
        val current = _state.value
        val next = current.block()
        if (next != current) _state.value = next
    }

    /**
     * A different course/layout makes the seeded par ambiguous, so the pre-filled par is dropped.
     */
    private fun SetupUiState.clearParIfPrefilled(): SetupUiState =
        if (isParPrefilled) {
            copy(
                overallParText = "",
                errors = errors.copy(overallParInvalid = false),
                isParPrefilled = false
            )
        } else {
            this
        }

    private fun validate(state: SetupUiState): SetupErrors {
        val holeCount = state.holeCount
        val startingHole = state.startingHoleText.toIntOrNull() ?: 1
        val par = state.overallParText.toIntOrNull()
        val blankIds = state.players.filter { it.name.isBlank() }.map { it.id }.toSet()
        return SetupErrors(
            courseRequired = state.courseName.isBlank(),
            holeCountInvalid = holeCount == null,
            startingHoleInvalid = holeCount != null && startingHole !in 1..holeCount,
            overallParInvalid = state.overallParText.isNotBlank() && (par == null || par !in 1..999),
            blankPlayerIds = blankIds
        )
    }

    companion object {
        fun factory(repository: RoundRepository) = viewModelFactory {
            initializer { SetupViewModel(repository) }
        }
    }
}
