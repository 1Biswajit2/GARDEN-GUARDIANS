package com.example

import com.example.ads.AdMobConfig
import com.example.game.engine.BattleMode
import com.example.ui.AppScreen
import com.google.android.gms.ads.RequestConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdMobConfigTest {

    @Test
    fun appIdAndBannerUnitIdsMatchConfiguredValues() {
        assertEquals("ca-app-pub-5403094095032084~1039929432", AdMobConfig.APP_ID)
        assertEquals("ca-app-pub-5403094095032084/3759647453", AdMobConfig.PRODUCTION_BANNER_AD_UNIT_ID)
        assertEquals("ca-app-pub-3940256099942544/9214589741", AdMobConfig.TEST_BANNER_AD_UNIT_ID)
    }

    @Test
    fun debugBuildAlwaysUsesOfficialTestBannerIdAndReleaseUsesProductionId() {
        assertEquals(
            AdMobConfig.TEST_BANNER_AD_UNIT_ID,
            AdMobConfig.resolveBannerAdUnitId(isDebugBuild = true)
        )
        assertEquals(
            AdMobConfig.PRODUCTION_BANNER_AD_UNIT_ID,
            AdMobConfig.resolveBannerAdUnitId(isDebugBuild = false)
        )
    }

    @Test
    fun bannerIsEligibleOnlyOnMenuScreensAndNeverDuringActiveGameplay() {
        assertTrue(AdMobConfig.isBannerEligibleScreen(AppScreen.Home))
        assertTrue(AdMobConfig.isBannerEligibleScreen(AppScreen.AdventureMap))
        assertTrue(AdMobConfig.isBannerEligibleScreen(AppScreen.PlantCollection))
        assertTrue(AdMobConfig.isBannerEligibleScreen(AppScreen.DailyRewards))
        assertTrue(AdMobConfig.isBannerEligibleScreen(AppScreen.Achievements))
        assertTrue(AdMobConfig.isBannerEligibleScreen(AppScreen.Settings))

        assertFalse(AdMobConfig.isBannerEligibleScreen(AppScreen.Battle(BattleMode.ADVENTURE, 1)))
        assertFalse(AdMobConfig.isBannerEligibleScreen(AppScreen.Battle(BattleMode.SURVIVAL, 1)))
    }

    @Test
    fun retryBackoffCapsAtConfiguredAttempts() {
        assertEquals(30_000L, AdMobConfig.retryDelayMillisForAttempt(1))
        assertEquals(60_000L, AdMobConfig.retryDelayMillisForAttempt(2))
        assertEquals(120_000L, AdMobConfig.retryDelayMillisForAttempt(3))
        assertNull(AdMobConfig.retryDelayMillisForAttempt(4))
        assertNull(AdMobConfig.retryDelayMillisForAttempt(0))
    }

    @Test
    fun requestConfigurationRespectsGeneralAndChildDirectedModes() {
        val generalConfig = AdMobConfig.buildRequestConfiguration(targetsChildren = false)
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, generalConfig.maxAdContentRating)
        assertEquals(
            RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_UNSPECIFIED,
            generalConfig.tagForChildDirectedTreatment
        )

        val childConfig = AdMobConfig.buildRequestConfiguration(targetsChildren = true)
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, childConfig.maxAdContentRating)
        assertEquals(
            RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE,
            childConfig.tagForChildDirectedTreatment
        )
        assertEquals(
            RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE,
            childConfig.tagForUnderAgeOfConsent
        )
    }
}
