package com.discgolf.card.ui.setup

import com.discgolf.card.data.MAX_HOLES
import com.discgolf.card.data.MAX_PLAYERS
import com.discgolf.card.data.RoundWithPlayers
import com.discgolf.card.data.parseTags

/**
 * Seeds a pristine setup form from the most recently finished round so the common
 * "same course, same group" round takes a single tap. Returns [current] untouched when the
 * user has already typed anything or a start is in flight.
 */
fun seedFromRound(latest: RoundWithPlayers, current: SetupUiState): SetupUiState {
    if (current.isStarting || !current.isPristine()) return current

    val round = latest.round
    val names = latest.players
        .sortedBy { it.player.position }
        .map { it.player.name.trim() }
        .filter { it.isNotEmpty() }
        .take(MAX_PLAYERS)
    val players = names.ifEmpty { listOf("") }.map { PlayerInput(name = it) }

    return current.copy(
        courseName = round.courseName.trim(),
        layoutName = round.layoutName.trim(),
        players = players,
        holeCountText = round.holeCount.takeIf { it in 1..MAX_HOLES }?.toString() ?: "18",
        startingHoleText = "1",
        overallParText = round.overallPar?.takeIf { it in 1..999 }?.toString() ?: "",
        tags = parseTags(round.tags),
        errors = SetupErrors()
    )
}

private fun SetupUiState.isPristine(): Boolean =
    courseName.isBlank() &&
        layoutName.isBlank() &&
        overallParText.isBlank() &&
        holeCountText == "18" &&
        startingHoleText == "1" &&
        tags.isEmpty() &&
        players.size == 1 &&
        players.single().name.isBlank()
