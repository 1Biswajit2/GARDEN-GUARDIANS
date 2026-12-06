package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class AdRuntimeState(
    val canRequestAds: Boolean = false,
    val isMobileAdsInitialized: Boolean = false,
    val isPrivacyOptionsRequired: Boolean = false
)

/**
 * Coordinates Google User Messaging Platform (UMP) consent gathering, audience/Families
 * [com.google.android.gms.ads.RequestConfiguration], and one-time background initialization
 * of the Google Mobile Ads SDK.
 */
class AdConsentManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val isMobileAdsInitializeCalled = AtomicBoolean(false)
    private val isRequestConfigApplied = AtomicBoolean(false)

    private val _adState = MutableStateFlow(AdRuntimeState())
    val adState: StateFlow<AdRuntimeState> = _adState.asStateFlow()

    /**
     * Applies [AdMobConfig.buildRequestConfiguration] before any Google Mobile Ads request.
     */
    fun applyRequestConfiguration() {
        if (!isRequestConfigApplied.compareAndSet(false, true)) return
        try {
            MobileAds.setRequestConfiguration(AdMobConfig.buildRequestConfiguration())
        } catch (t: Throwable) {
            isRequestConfigApplied.set(false)
            Log.w(TAG, "Unable to apply MobileAds RequestConfiguration: ${t.message}")
        }
    }

    /**
     * Runs the Google UMP consent check and initializes [MobileAds] as soon as consent permits
     * requesting ads (either from a prior session or immediately after form completion).
     * Never blocks or crashes offline gameplay.
     */
    fun gatherConsentAndInitializeAds(activity: Activity) {
        applyRequestConfiguration()
        val appContext = activity.applicationContext

        try {
            val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(AdMobConfig.TARGETS_CHILDREN_AUDIENCE)
                .build()

            consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                {
                    if (activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) {
                            Log.w(TAG, "UMP consent form warning (${formError.errorCode}): ${formError.message}")
                        }
                        syncConsentAndMaybeInit(appContext, consentInformation)
                    }
                },
                { requestError ->
                    Log.w(TAG, "UMP consent update failed (${requestError.errorCode}): ${requestError.message}")
                    syncConsentAndMaybeInit(appContext, consentInformation)
                }
            )

            // If consent was already obtained in a previous session, initialize immediately.
            if (consentInformation.canRequestAds()) {
                syncConsentAndMaybeInit(appContext, consentInformation)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Consent flow skipped safely: ${t.message}")
        }
    }

    /**
     * Presents Google's UMP privacy options form from the Settings screen when required by
     * regional regulations (EEA/UK/US states).
     */
    fun showPrivacyOptionsForm(
        activity: Activity,
        onComplete: (shown: Boolean, errorMessage: String?) -> Unit
    ) {
        try {
            val consentInformation = UserMessagingPlatform.getConsentInformation(activity)
            val required = consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            if (!required) {
                onComplete(false, null)
                return
            }

            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                syncConsentAndMaybeInit(activity.applicationContext, consentInformation)
                if (formError != null) {
                    Log.w(TAG, "Privacy options form error (${formError.errorCode}): ${formError.message}")
                    onComplete(true, formError.message)
                } else {
                    onComplete(true, null)
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Privacy options form unavailable: ${t.message}")
            onComplete(false, t.message)
        }
    }

    private fun syncConsentAndMaybeInit(
        appContext: Context,
        consentInformation: ConsentInformation
    ) {
        val canRequest = consentInformation.canRequestAds()
        val privacyRequired = consentInformation.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

        _adState.update {
            it.copy(
                canRequestAds = canRequest,
                isPrivacyOptionsRequired = privacyRequired
            )
        }

        if (canRequest) {
            initializeMobileAdsOnce(appContext)
        }
    }

    private fun initializeMobileAdsOnce(appContext: Context) {
        if (!isMobileAdsInitializeCalled.compareAndSet(false, true)) return
        scope.launch {
            try {
                applyRequestConfiguration()
                MobileAds.initialize(appContext) {
                    _adState.update { it.copy(isMobileAdsInitialized = true) }
                    Log.d(TAG, "Google Mobile Ads SDK initialized.")
                }
            } catch (t: Throwable) {
                isMobileAdsInitializeCalled.set(false)
                Log.w(TAG, "MobileAds initialization skipped safely: ${t.message}")
            }
        }
    }

    companion object {
        private const val TAG = "AdConsentManager"
    }
}
