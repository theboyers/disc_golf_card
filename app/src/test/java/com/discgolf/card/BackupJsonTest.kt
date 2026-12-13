package com.discgolf.card

import com.discgolf.card.data.BackupJson
import com.discgolf.card.data.HoleScoreDto
import com.discgolf.card.data.PlayerDto
import com.discgolf.card.data.RoundDto
import com.discgolf.card.data.RoundTag
import com.discgolf.card.data.isValid
import com.discgolf.card.data.normalizedForImport
import com.discgolf.card.data.parseTags
import com.discgolf.card.data.toEntities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupJsonTest {

    private fun round(
        id: String = "round-1",
        holeCount: Int = 2,
        startingHole: Int = 1,
        players: List<PlayerDto> = listOf(
            PlayerDto("p1", "Alex", 0, listOf(HoleScoreDto(1, 3), HoleScoreDto(2, 4))),
            PlayerDto("p2", "Sam", 1, listOf(HoleScoreDto(1, 3), HoleScoreDto(2, 3)))
        )
    ) = RoundDto(
        id = id,
        courseName = "Birch Park",
        layoutName = "Blue",
        startedAt = 1_000L,
        finishedAt = 2_000L,
        overallPar = 6,
        holeCount = holeCount,
        startingHole = startingHole,
        players = players
    )

    @Test
    fun `round trip preserves every field`() {
        val original = listOf(round())
        val decoded = BackupJson.decode(BackupJson.encode(original, exportedAt = 5L))

        assertEquals(1, decoded.schemaVersion)
        assertEquals(5L, decoded.exportedAt)
        assertEquals(1, decoded.rounds.size)
        val restored = decoded.rounds.single()
        assertEquals(original.single(), restored)
        assertTrue(restored.isValid())
    }

    @Test
    fun `unknown keys are ignored and missing optional fields default`() {
        val json = """
            {
              "schemaVersion": 1,
              "exportedAt": 1,
              "futureField": "ignored",
              "rounds": [
                {
                  "id": "r1",
                  "courseName": "Oak Ridge",
                  "startedAt": 10,
                  "holeCount": 1,
                  "players": [
                    {"id": "p", "name": "Alex", "scores": [{"hole": 1, "strokes": 3}]}
                  ]
                }
              ]
            }
        """.trimIndent()

        val decoded = BackupJson.decode(json)
        val restored = decoded.rounds.single()
        assertEquals("", restored.layoutName)
        assertEquals(1, restored.startingHole)
        assertEquals(null, restored.overallPar)
        assertTrue(restored.isValid())
    }

    @Test
    fun `future schema version is rejected`() {
        val json = """{"schemaVersion": 2, "exportedAt": 1, "rounds": []}"""
        try {
            BackupJson.decode(json)
            fail("Expected unsupported version failure")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("Unsupported backup version"))
        }
    }

    @Test
    fun `structurally bad rounds are skipped and counted`() {
        val json = """
            {
              "schemaVersion": 1,
              "exportedAt": 1,
              "rounds": [
                {
                  "id": "good-1",
                  "courseName": "Birch Park",
                  "startedAt": 1000,
                  "holeCount": 1,
                  "players": [
                    {"id": "p1", "name": "Alex", "scores": [{"hole": 1, "strokes": 3}]}
                  ]
                },
                {
                  "id": "bad-null-course",
                  "courseName": null,
                  "startedAt": 1000,
                  "holeCount": 1,
                  "players": [
                    {"id": "p1", "name": "Alex", "scores": [{"hole": 1, "strokes": 3}]}
                  ]
                },
                {
                  "id": "bad-score",
                  "courseName": "Oak Ridge",
                  "startedAt": 1000,
                  "holeCount": 1,
                  "players": [
                    {"id": "p1", "name": "Alex", "scores": [{"hole": 1}]}
                  ]
                },
                42,
                {
                  "id": "good-2",
                  "courseName": "Oak Ridge",
                  "startedAt": 2000,
                  "holeCount": 1,
                  "players": [
                    {"id": "p9", "name": "Sam", "scores": [{"hole": 1, "strokes": 4}]}
                  ]
                }
              ]
            }
        """.trimIndent()

        val decoded = BackupJson.decode(json)

        assertEquals(1, decoded.schemaVersion)
        assertEquals(1L, decoded.exportedAt)
        assertEquals(3, decoded.unreadableRounds)
        assertEquals(listOf("good-1", "good-2"), decoded.rounds.map { it.id })
        assertTrue(decoded.rounds.all { it.isValid() })
    }

    @Test
    fun `future schema version is rejected even with an unreadable round`() {
        val json = """
            {
              "schemaVersion": 2,
              "exportedAt": 1,
              "rounds": [{"id": "bad"}]
            }
        """.trimIndent()

        try {
            BackupJson.decode(json)
            fail("Expected unsupported version failure")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("Unsupported backup version"))
        }
    }

    @Test
    fun `non-array rounds are rejected`() {
        listOf(
            """{"schemaVersion": 1, "exportedAt": 1, "rounds": {"id": "r"}}""",
            """{"schemaVersion": 1, "exportedAt": 1, "rounds": null}"""
        ).forEach { json ->
            try {
                BackupJson.decode(json)
                fail("Expected rejection for $json")
            } catch (expected: IllegalArgumentException) {
                assertFalse(expected.message.orEmpty().contains("Unsupported backup version"))
            }
        }
    }

    @Test
    fun `non-object root is rejected`() {
        listOf("[]", "\"just a string\"", "null").forEach { json ->
            try {
                BackupJson.decode(json)
                fail("Expected rejection for $json")
            } catch (expected: IllegalArgumentException) {
                assertTrue(expected.message.orEmpty().isNotEmpty())
            }
        }
    }

    @Test
    fun `missing rounds decodes as empty list`() {
        val decoded = BackupJson.decode("""{"schemaVersion": 1, "exportedAt": 1}""")

        assertTrue(decoded.rounds.isEmpty())
        assertEquals(0, decoded.unreadableRounds)
    }

    @Test
    fun `encode never emits the unreadable round counter`() {
        val encoded = BackupJson.encode(listOf(round()), exportedAt = 1L)

        assertFalse(encoded.contains("unreadableRounds"))
        assertEquals(1, BackupJson.decode(encoded).rounds.size)
    }

    @Test
    fun `validation rejects malformed rounds`() {
        assertFalse(round(holeCount = 0).isValid())
        assertFalse(round(startingHole = 3).isValid())
        assertFalse(round(players = emptyList()).isValid())
        assertFalse(
            round(
                players = listOf(
                    PlayerDto("p", "Alex", 0, listOf(HoleScoreDto(1, 3)))
                )
            ).isValid()
        )
        assertFalse(
            round(
                players = listOf(
                    PlayerDto("p", "Alex", 0, listOf(HoleScoreDto(1, 0), HoleScoreDto(2, 3)))
                )
            ).isValid()
        )
        assertFalse(
            round(
                players = listOf(
                    PlayerDto("p", "Alex", 0, listOf(HoleScoreDto(1, 3), HoleScoreDto(1, 3)))
                )
            ).isValid()
        )
        assertFalse(
            round(
                players = listOf(
                    PlayerDto("p", "Alex", 0, listOf(HoleScoreDto(1, 3), HoleScoreDto(2, 100)))
                )
            ).isValid()
        )
    }

    @Test
    fun `draft exports become completed rounds using start time`() {
        val draft = round().copy(finishedAt = null)
        assertEquals(1_000L, draft.normalizedForImport().finishedAt)
    }

    @Test
    fun `import normalization trims player names`() {
        val padded = round(
            players = listOf(
                PlayerDto("p1", "  Alex  ", 0, listOf(HoleScoreDto(1, 3), HoleScoreDto(2, 4))),
                PlayerDto("p2", " Sam ", 1, listOf(HoleScoreDto(1, 3), HoleScoreDto(2, 3)))
            )
        )

        val normalized = padded.normalizedForImport()

        assertEquals(listOf("Alex", "Sam"), normalized.players.map { it.name })
        assertTrue(normalized.isValid())
    }

    @Test
    fun `whitespace only player name stays invalid after normalization`() {
        val blank = round(
            players = listOf(
                PlayerDto("p1", "   ", 0, listOf(HoleScoreDto(1, 3), HoleScoreDto(2, 4)))
            )
        )

        val normalized = blank.normalizedForImport()

        assertEquals("", normalized.players.single().name)
        assertFalse(normalized.isValid())
    }

    @Test
    fun `tags survive encode decode and toEntities`() {
        val tagged = round().copy(tags = listOf("club", "singles"))

        val encoded = BackupJson.encode(listOf(tagged), exportedAt = 1L)
        val restored = BackupJson.decode(encoded).rounds.single()

        assertEquals(listOf("club", "singles"), restored.tags)
        assertTrue(restored.isValid())

        val (entity, _, _) = restored.toEntities()
        assertEquals("singles,club", entity.tags)
        assertEquals(
            setOf(RoundTag.SINGLES, RoundTag.CLUB),
            parseTags(entity.tags)
        )
    }

    @Test
    fun `v1 round without tags decodes to empty tags and stays valid`() {
        val json = """
            {
              "schemaVersion": 1,
              "exportedAt": 1,
              "rounds": [
                {
                  "id": "r1",
                  "courseName": "Oak Ridge",
                  "startedAt": 10,
                  "holeCount": 1,
                  "players": [
                    {"id": "p", "name": "Alex", "scores": [{"hole": 1, "strokes": 3}]}
                  ]
                }
              ]
            }
        """.trimIndent()

        val restored = BackupJson.decode(json).rounds.single()

        assertTrue(restored.tags.isEmpty())
        assertTrue(restored.isValid())
        assertEquals("", restored.toEntities().first.tags)
    }

    @Test
    fun `unknown and mixed case tags are normalized or dropped on import`() {
        val tagged = round().copy(tags = listOf("Singles", "nope", " PDGA ", "team"))

        val (entity, _, _) = tagged.toEntities()

        assertEquals("singles,team,pdga", entity.tags)
        assertEquals(
            setOf(RoundTag.SINGLES, RoundTag.TEAM, RoundTag.PDGA),
            parseTags(entity.tags)
        )
    }

    @Test
    fun `entities keep round id and generate local player ids`() {
        val (entity, players, scores) = round().toEntities()

        assertEquals("round-1", entity.id)
        assertEquals(2, players.size)
        assertEquals(4, scores.size)
        assertEquals(players.map { it.id }.toSet(), scores.map { it.playerId }.toSet())
        assertTrue(players.all { it.roundId == entity.id })
        assertNotNull(players.first().id)
    }
}
