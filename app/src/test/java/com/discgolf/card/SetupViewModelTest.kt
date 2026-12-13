package com.discgolf.card

import com.discgolf.card.data.HoleScoreEntity
import com.discgolf.card.data.PlayerEntity
import com.discgolf.card.data.PlayerWithScores
import com.discgolf.card.data.RoundDao
import com.discgolf.card.data.RoundEntity
import com.discgolf.card.data.RoundRepository
import com.discgolf.card.data.RoundWithPlayers
import com.discgolf.card.ui.setup.SetupViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SetupViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `prefilled par is dropped on hole preset change`() = runTest(dispatcher.scheduler) {
        val dao = FakeRoundDao().apply { history.value = listOf(round(overallPar = 54)) }
        val viewModel = SetupViewModel(RoundRepository(dao))
        advanceUntilIdle()

        assertEquals("54", viewModel.state.value.overallParText)
        assertTrue(viewModel.state.value.isParPrefilled)

        viewModel.onHolePreset(9)

        assertEquals("9", viewModel.state.value.holeCountText)
        assertEquals("", viewModel.state.value.overallParText)
        assertFalse(viewModel.state.value.isParPrefilled)
        assertFalse(viewModel.state.value.isPrefilled)
    }

    @Test
    fun `prefilled par is dropped on hole count change`() = runTest(dispatcher.scheduler) {
        val dao = FakeRoundDao().apply { history.value = listOf(round(overallPar = 54)) }
        val viewModel = SetupViewModel(RoundRepository(dao))
        advanceUntilIdle()

        viewModel.onHoleCountChange("27")

        assertEquals("27", viewModel.state.value.holeCountText)
        assertEquals("", viewModel.state.value.overallParText)
        assertFalse(viewModel.state.value.isParPrefilled)
    }

    @Test
    fun `typed par is kept on hole count change`() = runTest(dispatcher.scheduler) {
        val dao = FakeRoundDao().apply { history.value = listOf(round(overallPar = 54)) }
        val viewModel = SetupViewModel(RoundRepository(dao))
        advanceUntilIdle()

        viewModel.onOverallParChange("60")
        viewModel.onHoleCountChange("27")

        assertEquals("27", viewModel.state.value.holeCountText)
        assertEquals("60", viewModel.state.value.overallParText)
        assertFalse(viewModel.state.value.isParPrefilled)
    }

    @Test
    fun `re-selecting the same hole count keeps the prefilled par`() = runTest(dispatcher.scheduler) {
        val dao = FakeRoundDao().apply { history.value = listOf(round(overallPar = 54, holeCount = 18)) }
        val viewModel = SetupViewModel(RoundRepository(dao))
        advanceUntilIdle()

        viewModel.onHolePreset(18)

        assertEquals("18", viewModel.state.value.holeCountText)
        assertEquals("54", viewModel.state.value.overallParText)
        assertTrue(viewModel.state.value.isParPrefilled)
    }

    @Test
    fun `form is seeded when history becomes non-empty later`() = runTest(dispatcher.scheduler) {
        val dao = FakeRoundDao()
        val viewModel = SetupViewModel(RoundRepository(dao))
        advanceUntilIdle()

        assertFalse(viewModel.state.value.isPrefilled)
        assertEquals("", viewModel.state.value.courseName)

        dao.history.value = listOf(round(courseName = "Birch Park", overallPar = 54))
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isPrefilled)
        assertEquals("Birch Park", viewModel.state.value.courseName)
        assertEquals("54", viewModel.state.value.overallParText)
    }

    private fun round(
        courseName: String = "Birch Park",
        overallPar: Int? = 54,
        holeCount: Int = 18
    ) = RoundWithPlayers(
        round = RoundEntity(
            id = "round-1",
            courseName = courseName,
            layoutName = "Blue",
            startedAt = 1_000L,
            finishedAt = 2_000L,
            overallPar = overallPar,
            holeCount = holeCount,
            startingHole = 1
        ),
        players = listOf("Alex", "Sam").mapIndexed { index, name ->
            PlayerWithScores(
                player = PlayerEntity(
                    id = "player-$index",
                    roundId = "round-1",
                    name = name,
                    position = index
                ),
                scores = emptyList()
            )
        }
    )

    /** Only the history/draft flows are read by [SetupViewModel]; everything else is unused. */
    private class FakeRoundDao : RoundDao() {
        val history = MutableStateFlow<List<RoundWithPlayers>>(emptyList())
        val draft = MutableStateFlow<RoundEntity?>(null)

        override fun observeHistory(): Flow<List<RoundWithPlayers>> = history

        override fun observeDraft(): Flow<RoundEntity?> = draft

        override fun observeRound(id: String): Flow<RoundWithPlayers?> = unused()

        override suspend fun getFinishedRounds(): List<RoundWithPlayers> = unused()

        override suspend fun insertRound(round: RoundEntity) = unused()

        override suspend fun insertRoundIgnore(round: RoundEntity): Long = unused()

        override suspend fun insertPlayers(players: List<PlayerEntity>) = unused()

        override suspend fun insertScoresIgnore(scores: List<HoleScoreEntity>) = unused()

        override suspend fun markFinished(id: String, finishedAt: Long) = unused()

        override suspend fun updateLastHole(id: String, index: Int) = unused()

        override suspend fun updateTags(id: String, tags: String) = unused()

        override suspend fun adjustStrokes(roundId: String, playerId: String, hole: Int, delta: Int) =
            unused()

        override suspend fun deleteRound(id: String) = unused()

        override suspend fun deleteDrafts() = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException("Not used by SetupViewModel")
    }
}
