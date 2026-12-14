package com.example

import com.example.game.model.PlayerProgress
import com.example.game.model.TrialId
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleRobolectricTest {

    @Test
    fun playerProgressDefaultStatsAreValid() {
        val progress = PlayerProgress()
        assertEquals(1, progress.highestUnlockedTrial)
        assertEquals(140f, progress.maxHealth(), 0.01f)
        assertEquals(7, TrialId.entries.size)
    }
}
