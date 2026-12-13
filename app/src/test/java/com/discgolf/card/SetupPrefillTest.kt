package com.discgolf.card

import com.discgolf.card.data.MAX_PLAYERS
import com.discgolf.card.data.PlayerEntity
import com.discgolf.card.data.PlayerWithScores
import com.discgolf.card.data.RoundEntity
import com.discgolf.card.data.RoundTag
import com.discgolf.card.data.RoundWithPlayers
import com.discgolf.card.ui.setup.PlayerInput
import com.discgolf.card.ui.setup.SetupErrors
import com.discgolf.card.ui.setup.SetupUiState
import com.discgolf.card.ui.setup.seedFromRound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupPrefillTest {

    private fun round(
        courseName: String = "Birch Park",
        layoutName: String = "Blue",
        overallPar: Int? = 54,
        holeCount: Int = 18,
        startingHole: Int = 1,
        tags: String = "",
        players: List<Pair<String, Int>> = listOf("Alex" to 0, "Sam" to 1)
    ) = RoundWithPlayers(
        round = RoundEntity(
            id = "round-1",
            courseName = courseName,
            layoutName = layoutName,
            startedAt = 1_000L,
            finishedAt = 2_000L,
            overallPar = overallPar,
            holeCount = holeCount,
            startingHole = startingHole,
            tags = tags
        ),
        players = players.map { (name, position) ->
            PlayerWithScores(
                player = PlayerEntity(
                    id = "player-$position",
                    roundId = "round-1",
                    name = name,
                    position = position
                ),
                scores = emptyList()
            )
        }
    )

    @Test
    fun `pristine form is seeded with players ordered by position`() {
        val seeded = seedFromRound(
            latest = round(players = listOf("Sam" to 2, "Alex" to 0, "Kim" to 1)),
            current = SetupUiState()
        )

        assertEquals("Birch Park", seeded.courseName)
        assertEquals("Blue", seeded.layoutName)
        assertEquals("54", seeded.overallParText)
        assertEquals("18", seeded.holeCountText)
        assertEquals("1", seeded.startingHoleText)
        assertEquals(listOf("Alex", "Kim", "Sam"), seeded.players.map { it.name })
        assertTrue(seeded.errors == SetupErrors())
    }

    @Test
    fun `starting hole always resets to one`() {
        val seeded = seedFromRound(round(startingHole = 5), SetupUiState())

        assertEquals("1", seeded.startingHoleText)
    }

    @Test
    fun `null par seeds blank overall par text`() {
        val seeded = seedFromRound(round(overallPar = null), SetupUiState())

        assertEquals("", seeded.overallParText)
    }

    @Test
    fun `out of range hole count falls back to eighteen`() {
        val seeded = seedFromRound(round(holeCount = 40), SetupUiState())

        assertEquals("18", seeded.holeCountText)
    }

    @Test
    fun `blank player names are dropped`() {
        val seeded = seedFromRound(
            round(players = listOf("Alex" to 0, "   " to 1, "Sam" to 2)),
            SetupUiState()
        )

        assertEquals(listOf("Alex", "Sam"), seeded.players.map { it.name })
    }

    @Test
    fun `players beyond the maximum are capped`() {
        val many = (0 until MAX_PLAYERS + 3).map { "Player $it" to it }

        val seeded = seedFromRound(round(players = many), SetupUiState())

        assertEquals(MAX_PLAYERS, seeded.players.size)
        assertEquals("Player 0", seeded.players.first().name)
    }

    @Test
    fun `all blank names seed a single blank input`() {
        val seeded = seedFromRound(
            round(players = listOf(" " to 0, "" to 1)),
            SetupUiState()
        )

        assertEquals(1, seeded.players.size)
        assertEquals("", seeded.players.single().name)
    }

    @Test
    fun `typed course leaves state unchanged`() {
        val current = SetupUiState(courseName = "Mine")

        assertSame(current, seedFromRound(round(), current))
    }

    @Test
    fun `typed player name leaves state unchanged`() {
        val current = SetupUiState(players = listOf(PlayerInput(name = "Jo")))

        assertSame(current, seedFromRound(round(), current))
    }

    @Test
    fun `typed hole count leaves state unchanged`() {
        val current = SetupUiState(holeCountText = "9")

        assertSame(current, seedFromRound(round(), current))
    }

    @Test
    fun `starting round leaves state unchanged`() {
        val current = SetupUiState(isStarting = true)

        assertSame(current, seedFromRound(round(), current))
    }

    @Test
    fun `draft warning flag is preserved when seeded`() {
        val seeded = seedFromRound(round(), SetupUiState(showDraftWarning = true))

        assertTrue(seeded.showDraftWarning)
    }

    @Test
    fun `tags are copied from the last finished round`() {
        val seeded = seedFromRound(round(tags = "singles,club"), SetupUiState())

        assertEquals(setOf(RoundTag.SINGLES, RoundTag.CLUB), seeded.tags)
    }

    @Test
    fun `user selected tag leaves state unchanged`() {
        val current = SetupUiState(tags = setOf(RoundTag.CLUB))

        assertSame(current, seedFromRound(round(), current))
    }
}
