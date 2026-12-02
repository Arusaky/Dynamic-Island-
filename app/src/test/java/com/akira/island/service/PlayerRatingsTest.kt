package com.akira.island.service

import com.akira.island.service.PlayerRatings.Button
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerRatingsTest {
    // Настоящие кнопки YouTube Music на испанском (dumpsys media_session + имена их значков)
    private val shuffle = Button("shuffle", "Reproducción aleatoria desactivada", "yt_outline_shuffle_vd_theme_24")
    private val repeat = Button("repeat", "Repetición desactivada", "yt_outline_repeat_vd_theme_24")

    @Test fun youTubeMusicSpanishNotLiked() {
        val (like, dislike) = PlayerRatings.classify(listOf(
            Button("a1", "Me gusta", "yt_outline_experimental_thumb_up_vd_theme_24"), shuffle, repeat,
            Button("a2", "No me gusta", "yt_outline_experimental_thumb_down_vd_theme_24"),
        ))
        assertEquals("a1", like?.action)
        assertEquals(false, like?.on)
        assertEquals("a2", dislike?.action)
        assertEquals(false, dislike?.on)
    }

    @Test fun youTubeMusicSpanishLiked() {
        val (like, dislike) = PlayerRatings.classify(listOf(
            Button("a1", "Deshacer \"me gusta\"", "yt_fill_experimental_thumb_up_vd_theme_24"), shuffle, repeat,
            Button("a2", "No me gusta", "yt_outline_experimental_thumb_down_vd_theme_24"),
        ))
        assertEquals(true, like?.on)
        assertEquals(false, dislike?.on)
    }

    @Test fun likedReadFromIconEvenWithUnknownLanguage() {
        val (like, _) = PlayerRatings.classify(listOf(Button("a1", "いいね", "yt_fill_experimental_thumb_up_vd_theme_24")))
        assertEquals(true, like?.on)
    }

    @Test fun likedReadFromTextWhenIconUnknown() {
        assertEquals(true, PlayerRatings.classify(listOf(Button("x", "Deshacer \"me gusta\""))).first?.on)
        assertEquals(true, PlayerRatings.classify(listOf(Button("x", "Ya no me gusta"))).first?.on)
        assertEquals(true, PlayerRatings.classify(listOf(Button("x", "Unlike"))).first?.on)
        assertEquals(false, PlayerRatings.classify(listOf(Button("x", "Like"))).first?.on)
    }

    @Test fun dislikedSpanish() {
        val (like, dislike) = PlayerRatings.classify(listOf(
            Button("a1", "Me gusta", "yt_outline_experimental_thumb_up_vd_theme_24"),
            Button("a2", "Deshacer \"no me gusta\"", "yt_fill_experimental_thumb_down_vd_theme_24"),
        ))
        assertEquals(false, like?.on)
        assertEquals(true, dislike?.on)
    }

    @Test fun outlinedHeartIsNotOn() {
        assertEquals(false, PlayerRatings.classify(listOf(Button("fav", "Favorite", "ic_favorite_border"))).first?.on)
    }

    @Test fun unrelatedButtonsIgnored() {
        val (like, dislike) = PlayerRatings.classify(listOf(shuffle, repeat))
        assertNull(like)
        assertNull(dislike)
    }
}
