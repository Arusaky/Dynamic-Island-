package com.akira.island.ui

import com.akira.island.ui.screens.offsetKeepingCenter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SizeCenterTest {
    @Test fun heightGrowsEquallyUpAndDown() {
        // Отступ 11, высота 31: центр в 26,5 dp
        val center2 = 2 * 11 + 31
        assertEquals(10, offsetKeepingCenter(center2, 33))
        assertEquals(12, offsetKeepingCenter(center2, 29))
        assertEquals(1, offsetKeepingCenter(center2, 51))
    }
    @Test fun oneDpStepsNeverDriftMoreThanHalfADp() {
        val center2 = 2 * 11 + 31
        for (h in 18..90) {
            val drift = 2 * offsetKeepingCenter(center2, h) + h - center2
            assertTrue("h=$h drift=$drift", drift in 0..1)
        }
    }
}
