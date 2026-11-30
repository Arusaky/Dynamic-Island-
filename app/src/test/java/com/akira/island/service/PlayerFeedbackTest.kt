package com.akira.island.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerFeedbackTest {
    @Test fun audioBandsDistinguishBassAndTrebleAndStayShortInSilence() {
        val fft = ByteArray(1024)
        assertEquals(List(5) { 0.15f }, spectrumLevels(fft, 48_000))
        fft[4] = -110 // Bin 2 is about 94 Hz.
        val bass = spectrumLevels(fft, 48_000)
        assertTrue(bass.first() > bass.last())
        fft[4] = 0
        fft[170] = 110 // Bin 85 is about 4 kHz.
        val treble = spectrumLevels(fft, 48_000)
        assertTrue(treble.last() > treble.first())
    }

    @Test fun spotifyLibraryActionsRecognizeBothSaveStates() {
        assertEquals(false, spotifySavedState("com.spotify.music.ADD_TO_COLLECTION", ""))
        assertEquals(true, spotifySavedState("com.spotify.music.REMOVE_FROM_COLLECTION", ""))
        assertEquals(false, spotifySavedState("", "Add to Liked Songs"))
        assertEquals(true, spotifySavedState("", "Видалити з медіатеки"))
        assertEquals(true, spotifySavedState("", "Remove from collection"))
    }

    @Test fun spotifyQueuePlaylistAndMenuAreNotLikes() {
        assertNull(spotifySavedState("com.spotify.music.ADD_TO_PLAYLIST", "Add to playlist"))
        assertNull(spotifySavedState("", "Go to Liked Songs"))
        assertNull(spotifySavedState("", "More options"))
        assertNull(spotifySavedState("", "Added to your library"))
    }
}
