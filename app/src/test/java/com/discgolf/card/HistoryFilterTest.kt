package com.discgolf.card

import com.discgolf.card.data.RoundTag
import com.discgolf.card.ui.history.HistoryRow
import com.discgolf.card.ui.history.HistoryUiState
import com.discgolf.card.ui.history.historyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFilterTest {

    private fun row(
        id: String,
        tags: Set<RoundTag> = emptySet()
    ) = HistoryRow(
        id = id,
        courseName = "Course $id",
        layoutName = "",
        dateText = "Nov 12, 2026",
        winnerNames = listOf("Alex"),
        total = 52,
        delta = -2,
        tags = tags
    )

    @Test
    fun `no filter keeps every row in order`() {
        val rows = listOf(
            row("1", setOf(RoundTag.SINGLES)),
            row("2"),
            row("3", setOf(RoundTag.CLUB))
        )

        val state = historyState(rows, null, isTransferring = false)

        assertEquals(listOf("1", "2", "3"), state.rows.map { it.id })
        assertNull(state.selectedTag)
        assertTrue(state.showTagFilter)
        assertFalse(state.isLoading)
        assertFalse(state.isTransferring)
    }

    @Test
    fun `filter keeps only matching rows in order`() {
        val rows = listOf(
            row("1", setOf(RoundTag.SINGLES)),
            row("2", setOf(RoundTag.CLUB)),
            row("3", setOf(RoundTag.SINGLES, RoundTag.PDGA))
        )

        val state = historyState(rows, RoundTag.SINGLES, isTransferring = true)

        assertEquals(listOf("1", "3"), state.rows.map { it.id })
        assertEquals(RoundTag.SINGLES, state.selectedTag)
        assertTrue(state.showTagFilter)
        assertTrue(state.isTransferring)
    }

    @Test
    fun `row with several tags matches any of them`() {
        val rows = listOf(row("1", setOf(RoundTag.TEAM, RoundTag.SKINS)))

        assertEquals(
            listOf("1"),
            historyState(rows, RoundTag.SKINS, false).rows.map { it.id }
        )
        assertEquals(
            listOf("1"),
            historyState(rows, RoundTag.TEAM, false).rows.map { it.id }
        )
    }

    @Test
    fun `no matches keeps the chips and the selection`() {
        val rows = listOf(row("1", setOf(RoundTag.SINGLES)))

        val state = historyState(rows, RoundTag.PDGA, false)

        assertTrue(state.rows.isEmpty())
        assertEquals(RoundTag.PDGA, state.selectedTag)
        assertTrue(state.showTagFilter)
    }

    @Test
    fun `history without tags hides the chips`() {
        val rows = listOf(row("1"), row("2"))

        val state = historyState(rows, null, false)

        assertEquals(2, state.rows.size)
        assertFalse(state.showTagFilter)
        assertNull(state.selectedTag)
    }

    @Test
    fun `empty history hides the chips and clears the selection`() {
        val state = historyState(emptyList(), RoundTag.CLUB, false)

        assertTrue(state.rows.isEmpty())
        assertNull(state.selectedTag)
        assertFalse(state.showTagFilter)
        assertFalse(state.isLoading)
    }

    @Test
    fun `selecting a tag twice is representable as all rounds`() {
        val rows = listOf(row("1", setOf(RoundTag.CLUB)))

        val all: HistoryUiState = historyState(rows, null, false)

        assertEquals(listOf("1"), all.rows.map { it.id })
        assertNull(all.selectedTag)
        assertTrue(all.showTagFilter)
    }
}
