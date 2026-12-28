package com.akira.island.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FeatureDiscoveryDeviceTest {
    @Test
    fun acknowledgementsPersistIndependentlyAndDoNotHideOtherFeatures() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("feature_discovery_test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        preferences.edit().putStringSet("seen_new_features", setOf("WIFI_EVENT", "GOOGLE_SCORE")).commit()
        try {
            val discovery = FeatureDiscovery().apply { load(preferences) }
            assertTrue(discovery.seen.value.isEmpty())

            discovery.acknowledge(NewFeature.GOOGLE_SCORE)
            assertFalse(NewFeature.FLIGHTS.name in discovery.seen.value)
            discovery.acknowledge(NewFeature.EARBUD_SOURCE)
            discovery.acknowledge(NewFeature.GOOGLE_SCORE)

            val reopened = FeatureDiscovery().apply { load(preferences) }
            assertEquals(
                setOf(NewFeature.GOOGLE_SCORE.name, NewFeature.EARBUD_SOURCE.name),
                reopened.seen.value,
            )
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
