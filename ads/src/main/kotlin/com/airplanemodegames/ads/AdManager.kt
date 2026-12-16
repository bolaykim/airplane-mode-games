package com.airplanemodegames.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Offline-safe AdMob manager for Interstitial and Rewarded ads across the hub and all 6 games.
 *
 * When the device is offline / in Airplane Mode, ad loads fail silently and every game flow
 * continues immediately with zero delay or broken UI.
 */
object AdManager {
    private const val TAG = "AirplaneModeAds"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val policy = InterstitialPolicy()

    @Volatile
    private var initialized = false

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        val appContext = context.applicationContext
        initialized = true
        initScope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    preloadInterstitial(appContext)
                    preloadRewarded(appContext)
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds init skipped (likely offline): ${err.message}")
            }
        }
    }

    fun preloadInterstitial(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            if (interstitialAd != null || isLoadingInterstitial) return@post
            isLoadingInterstitial = true
            runCatching {
                val request = AdRequest.Builder().build()
                InterstitialAd.load(
                    appContext,
                    AdConfig.INTERSTITIAL_AD_UNIT_ID,
                    request,
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            interstitialAd = ad
                            isLoadingInterstitial = false
                            _isInterstitialReady.value = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            interstitialAd = null
                            isLoadingInterstitial = false
                            _isInterstitialReady.value = false
                            Log.d(TAG, "Interstitial unavailable (${error.code}): ${error.message}")
                        }
                    }
                )
            }.onFailure {
                isLoadingInterstitial = false
                _isInterstitialReady.value = false
            }
        }
    }

    fun preloadRewarded(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            if (rewardedAd != null || isLoadingRewarded) return@post
            isLoadingRewarded = true
            runCatching {
                val request = AdRequest.Builder().build()
                RewardedAd.load(
                    appContext,
                    AdConfig.REWARDED_AD_UNIT_ID,
                    request,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            rewardedAd = ad
                            isLoadingRewarded = false
                            _isRewardedReady.value = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            rewardedAd = null
                            isLoadingRewarded = false
                            _isRewardedReady.value = false
                            Log.d(TAG, "Rewarded ad unavailable (${error.code}): ${error.message}")
                        }
                    }
                )
            }.onFailure {
                isLoadingRewarded = false
                _isRewardedReady.value = false
            }
        }
    }

    /**
     * Call at a natural break between matches (e.g. "Play Again" or "Next Round").
     * Respects [AdConfig.INTERSTITIAL_EVERY_N_MATCHES] and always invokes [onContinue]
     * immediately if offline, not loaded, or on cooldown.
     */
    fun onMatchCompleted(activity: Activity?, onContinue: () -> Unit) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onContinue()
            return
        }
        if (RewardStore.isFlightPassActive()) {
            onContinue()
            return
        }
        val shouldShow = policy.recordMatchAndShouldShow()
        if (!shouldShow) {
            preloadInterstitial(activity)
            onContinue()
            return
        }
        showInterstitialNow(activity = activity, onComplete = onContinue)
    }

    /**
     * Shows a preloaded interstitial ad immediately (ignores match cooldown).
     * Always invokes [onComplete] after the ad closes, fails, or if none is loaded.
     */
    fun showInterstitialNow(activity: Activity, onComplete: () -> Unit = {}) {
        mainHandler.post {
            val ad = interstitialAd
            if (ad == null || activity.isFinishing || activity.isDestroyed) {
                preloadInterstitial(activity)
                onComplete()
                return@post
            }
            interstitialAd = null
            _isInterstitialReady.value = false

            var completed = false
            fun finishOnce() {
                if (!completed) {
                    completed = true
                    preloadInterstitial(activity)
                    onComplete()
                }
            }

            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() = finishOnce()
                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.d(TAG, "Interstitial failed to show: ${adError.message}")
                    finishOnce()
                }
            }
            ad.show(activity)
        }
    }

    /**
     * Shows a preloaded rewarded ad. Calls [onRewardEarned] only when the user completes
     * watching the ad, [onDismissed] when the ad closes, or [onUnavailable] if offline/unloaded.
     */
    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (amount: Int, type: String) -> Unit,
        onDismissed: () -> Unit = {},
        onUnavailable: () -> Unit = {}
    ) {
        mainHandler.post {
            val ad = rewardedAd
            if (ad == null || activity.isFinishing || activity.isDestroyed) {
                preloadRewarded(activity)
                onUnavailable()
                return@post
            }
            rewardedAd = null
            _isRewardedReady.value = false

            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded(activity)
                    onDismissed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.d(TAG, "Rewarded ad failed to show: ${adError.message}")
                    preloadRewarded(activity)
                    onUnavailable()
                }
            }

            ad.show(activity) { rewardItem ->
                onRewardEarned(rewardItem.amount, rewardItem.type)
            }
        }
    }
}
