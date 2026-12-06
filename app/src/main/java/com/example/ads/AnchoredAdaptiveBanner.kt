package com.example.ads

import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.CedarBarkDark
import com.example.ui.theme.CedarWood
import com.example.ui.theme.WarmParchment
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.delay

enum class BannerAdLoadState {
    IDLE,
    LOADING,
    LOADED,
    FAILED
}

/**
 * Policy-compliant Jetpack Compose Anchored Adaptive Banner container.
 *
 * Placement & Lifecycle Guarantees:
 * - Mounted ONLY inside a dedicated bottom slot on non-gameplay menu screens.
 * - Never overlaps game buttons, cards, or active battle touch controls.
 * - Uses SDK v25+ [AdSize.getLargeAnchoredAdaptiveBannerAdSize] sized dynamically from
 *   [BoxWithConstraints] container width in DP.
 * - Keeps the [AdView] attached cleanly while collapsing visual height to 0dp on loading/failure
 *   or offline states, with capped exponential backoff retries.
 * - Pauses/resumes with [Lifecycle.Event] and destroys [AdView] cleanly on disposal.
 */
@Composable
fun AnchoredAdaptiveBannerSlot(
    canRequestAds: Boolean,
    isMobileAdsInitialized: Boolean,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current) return
    if (!canRequestAds || !isMobileAdsInitialized) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val adUnitId = remember { AdMobConfig.resolveBannerAdUnitId() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("menu_banner_ad_container")
    ) {
        val availableWidthDp = maxWidth.value.toInt().coerceAtLeast(320)

        var loadState by remember(adUnitId, availableWidthDp) {
            mutableStateOf(BannerAdLoadState.IDLE)
        }
        var failedAttempts by remember(adUnitId, availableWidthDp) {
            mutableIntStateOf(0)
        }
        var isResumed by remember { mutableStateOf(true) }

        val adView = remember(adUnitId, availableWidthDp) {
            AdView(context).apply {
                this.adUnitId = adUnitId
                val adaptiveSize = AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, availableWidthDp)
                setAdSize(adaptiveSize)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
        }

        // Attach AdListener, trigger initial load, forward Activity lifecycle, and destroy on dispose
        DisposableEffect(adView, lifecycleOwner) {
            adView.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    loadState = BannerAdLoadState.LOADED
                    failedAttempts = 0
                    Log.d(TAG, "Anchored adaptive banner loaded ($adUnitId, width=${availableWidthDp}dp).")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    loadState = BannerAdLoadState.FAILED
                    failedAttempts += 1
                    Log.w(
                        TAG,
                        "Banner failed to load (attempt $failedAttempts, code=${loadAdError.code}): ${loadAdError.message}"
                    )
                }
            }

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        isResumed = true
                        try {
                            adView.resume()
                        } catch (_: Throwable) {
                        }
                    }

                    Lifecycle.Event.ON_PAUSE -> {
                        isResumed = false
                        try {
                            adView.pause()
                        } catch (_: Throwable) {
                        }
                    }

                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

            loadState = BannerAdLoadState.LOADING
            try {
                adView.loadAd(AdRequest.Builder().build())
            } catch (t: Throwable) {
                loadState = BannerAdLoadState.FAILED
                failedAttempts += 1
                Log.w(TAG, "Initial banner load skipped safely: ${t.message}")
            }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                try {
                    adView.adListener = object : AdListener() {}
                    (adView.parent as? ViewGroup)?.removeView(adView)
                    adView.destroy()
                } catch (_: Throwable) {
                }
            }
        }

        // Capped exponential backoff retry when offline or temporarily unfilled
        LaunchedEffect(loadState, failedAttempts, isResumed, adView) {
            if (loadState == BannerAdLoadState.FAILED && isResumed) {
                val retryDelay = AdMobConfig.retryDelayMillisForAttempt(failedAttempts)
                if (retryDelay != null) {
                    delay(retryDelay)
                    loadState = BannerAdLoadState.LOADING
                    try {
                        adView.loadAd(AdRequest.Builder().build())
                    } catch (t: Throwable) {
                        loadState = BannerAdLoadState.FAILED
                        failedAttempts += 1
                        Log.w(TAG, "Banner retry skipped safely: ${t.message}")
                    }
                }
            }
        }

        val isLoaded = loadState == BannerAdLoadState.LOADED
        val containerModifier = if (isLoaded) {
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(CedarBarkDark.copy(alpha = 0.96f))
                .navigationBarsPadding()
        } else {
            Modifier
                .fillMaxWidth()
                .height(0.dp)
                .alpha(0f)
        }

        Column(
            modifier = containerModifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoaded) {
                HorizontalDivider(
                    thickness = 1.5.dp,
                    color = CedarWood.copy(alpha = 0.9f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.label_ad_disclosure),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = WarmParchment.copy(alpha = 0.65f)
                    )
                }
            }
            AndroidView(
                factory = {
                    (adView.parent as? ViewGroup)?.removeView(adView)
                    adView
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .background(Color(0xFF121C10))
            )
        }
    }
}

private const val TAG = "AnchoredAdaptiveBanner"
