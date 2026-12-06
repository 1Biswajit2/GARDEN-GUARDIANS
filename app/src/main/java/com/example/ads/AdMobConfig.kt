package com.example.ads

import com.example.BuildConfig
import com.example.ui.AppScreen
import com.google.android.gms.ads.RequestConfiguration

/**
 * Centralized Google AdMob configuration and Play/AdMob policy settings for Garden Guardians.
 *
 * Audience & Families Policy Configuration:
 * - [MAX_AD_CONTENT_RATING] is pinned to [RequestConfiguration.MAX_AD_CONTENT_RATING_G] so all
 *   served creatives remain suitable for general and family audiences.
 * - Set [TARGETS_CHILDREN_AUDIENCE] to `true` if your Google Play Console Target Audience
 *   declaration includes children under 13 (or Designed for Families), which enables COPPA
 *   child-directed treatment and under-age-of-consent flags automatically.
 * - Debug builds ALWAYS resolve to Google's official adaptive banner test ad unit ID to prevent
 *   invalid traffic policy violations; the supplied production ID is used only in release builds.
 */
object AdMobConfig {

    /** AdMob Application ID (also declared in AndroidManifest.xml). */
    const val APP_ID = "ca-app-pub-5403094095032084~1039929432"

    /** Google's official Adaptive Banner test ad unit ID for debug/testing builds. */
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"

    /** Supplied Garden Guardians production Banner Ad Unit ID (used in release builds only). */
    const val PRODUCTION_BANNER_AD_UNIT_ID = "ca-app-pub-5403094095032084/3759647453"

    /**
     * Audience flag matching your Google Play Console target audience declaration.
     * - `false`: General / Everyone audience with G-rated content filtering and UMP consent.
     * - `true`: Child-directed / Families audience (enables COPPA + TFUA + G-rated ads).
     */
    const val TARGETS_CHILDREN_AUDIENCE: Boolean = false

    /** Maximum retry attempts per banner mount after a load failure (e.g., temporary offline). */
    const val MAX_BANNER_RETRY_ATTEMPTS: Int = 3

    /** Base delay in milliseconds for capped exponential backoff on banner load failure. */
    const val BASE_RETRY_DELAY_MS: Long = 30_000L

    /**
     * Resolves the active Banner Ad Unit ID:
     * - Debug builds always use Google's official test banner ID.
     * - Release builds use the supplied production banner ID.
     */
    fun resolveBannerAdUnitId(isDebugBuild: Boolean = BuildConfig.DEBUG): String {
        return if (isDebugBuild) TEST_BANNER_AD_UNIT_ID else PRODUCTION_BANNER_AD_UNIT_ID
    }

    /**
     * Returns true ONLY on non-gameplay menu screens where a dedicated bottom banner area
     * can be displayed safely without obstructing gameplay or touch controls.
     */
    fun isBannerEligibleScreen(screen: AppScreen): Boolean {
        return when (screen) {
            is AppScreen.Home,
            is AppScreen.AdventureMap,
            is AppScreen.PlantCollection,
            is AppScreen.DailyRewards,
            is AppScreen.Achievements,
            is AppScreen.Settings -> true

            is AppScreen.Battle -> false
        }
    }

    /**
     * Computes capped exponential backoff delay (30s, 60s, 120s) for failed banner requests.
     * Returns null once [MAX_BANNER_RETRY_ATTEMPTS] has been reached.
     */
    fun retryDelayMillisForAttempt(attemptNumber: Int): Long? {
        if (attemptNumber < 1 || attemptNumber > MAX_BANNER_RETRY_ATTEMPTS) return null
        val multiplier = 1L shl (attemptNumber - 1)
        return BASE_RETRY_DELAY_MS * multiplier
    }

    /**
     * Builds the [RequestConfiguration] applied before [com.google.android.gms.ads.MobileAds.initialize].
     */
    fun buildRequestConfiguration(
        targetsChildren: Boolean = TARGETS_CHILDREN_AUDIENCE
    ): RequestConfiguration {
        val childDirectedTag = if (targetsChildren) {
            RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE
        } else {
            RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_UNSPECIFIED
        }
        val underAgeTag = if (targetsChildren) {
            RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE
        } else {
            RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_UNSPECIFIED
        }

        return RequestConfiguration.Builder()
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            .setTagForChildDirectedTreatment(childDirectedTag)
            .setTagForUnderAgeOfConsent(underAgeTag)
            .build()
    }
}
