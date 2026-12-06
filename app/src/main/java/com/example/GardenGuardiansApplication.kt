package com.example

import android.app.Application
import com.example.ads.AdConsentManager

/**
 * Application entry point for Garden Guardians.
 * Holds the process-wide [AdConsentManager] and applies AdMob audience/content-rating
 * [com.google.android.gms.ads.RequestConfiguration] early before any ad SDK call.
 */
class GardenGuardiansApplication : Application() {

    val adConsentManager: AdConsentManager by lazy { AdConsentManager() }

    override fun onCreate() {
        super.onCreate()
        adConsentManager.applyRequestConfiguration()
    }
}
