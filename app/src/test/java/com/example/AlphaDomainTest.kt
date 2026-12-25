package com.example

import com.example.data.EntryType
import com.example.data.MatchType
import com.example.data.Tournament
import com.example.data.TournamentMode
import com.example.data.TournamentStatus
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatInr
import org.junit.Assert.assertEquals
import org.junit.Test

class AlphaDomainTest {

    @Test
    fun tournamentAvailableSlotsClampsToZero() {
        val t = Tournament(totalSlots = 48L, registeredCount = 52L)
        assertEquals(0L, t.availableSlots)
        val open = Tournament(totalSlots = 48L, registeredCount = 12L)
        assertEquals(36L, open.availableSlots)
    }

    @Test
    fun safeEnumDeserializersNeverThrowOnUnknownValues() {
        assertEquals(TournamentMode.SQUAD, TournamentMode.safeValueOf("UNKNOWN_MODE"))
        assertEquals(MatchType.BATTLE_ROYALE, MatchType.safeValueOf(null))
        assertEquals(EntryType.FREE, EntryType.safeValueOf("PROMO"))
        assertEquals(TournamentStatus.UPCOMING, TournamentStatus.safeValueOf("DRAFT"))
    }

    @Test
    fun localizedTitleFallsBackToEnglishWhenHindiBlank() {
        val t = Tournament(title = "Bermuda Rush", titleHi = "")
        assertEquals("Bermuda Rush", t.localizedTitle("hi"))
        val tHi = Tournament(title = "Bermuda Rush", titleHi = "बरमूडा रश")
        assertEquals("बरमूडा रश", tHi.localizedTitle("hi"))
        assertEquals("Bermuda Rush", tHi.localizedTitle("en"))
    }

    @Test
    fun countdownFormatsCorrectly() {
        assertEquals("STARTING", formatCountdown(1000L, 2000L))
        assertEquals("05m 30s", formatCountdown(330_000L, 0L))
        assertEquals("02h 01m 05s", formatCountdown(7_265_000L, 0L))
    }

    @Test
    fun formatInrFormatsWholeAndDecimalAmounts() {
        val whole = formatInr(500.0)
        assert(whole.contains("500"))
        val dec = formatInr(99.5)
        assert(dec.contains("99.50"))
    }
}
