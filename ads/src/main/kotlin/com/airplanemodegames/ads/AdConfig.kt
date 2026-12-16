package com.airplanemodegames.ads

/**
 * Central AdMob configuration.
 *
 * Currently configured with Google's official Android TEST Ad Unit IDs so you can safely
 * verify Interstitial and Rewarded ads on any device without risking policy violations.
 *
 * Before releasing to Google Play Production:
 * 1. Replace `com.google.android.gms.ads.APPLICATION_ID` in `app/src/main/AndroidManifest.xml`
 *    with your real AdMob App ID.
 * 2. Replace [INTERSTITIAL_AD_UNIT_ID] and [REWARDED_AD_UNIT_ID] below with your real Ad Unit IDs.
 * 3. Set [IS_USING_TEST_IDS] to `false` (hides the Ad Test Lab controls in Settings).
 */
object AdConfig {
    val IS_USING_TEST_IDS: Boolean = BuildConfig.IS_TEST_ADS

    val INTERSTITIAL_AD_UNIT_ID: String = BuildConfig.INTERSTITIAL_AD_UNIT_ID
    val REWARDED_AD_UNIT_ID: String = BuildConfig.REWARDED_AD_UNIT_ID

    /** Show a between-match interstitial every N completed matches (when online & loaded). */
    const val INTERSTITIAL_EVERY_N_MATCHES: Int = 2
}

/**
 * Pure-Kotlin cooldown policy for between-match interstitials (easy to unit test).
 */
class InterstitialPolicy(
    private val everyNMatches: Int = AdConfig.INTERSTITIAL_EVERY_N_MATCHES
) {
    private var completedMatches: Int = 0

    fun recordMatchAndShouldShow(): Boolean {
        completedMatches += 1
        return everyNMatches > 0 && completedMatches % everyNMatches == 0
    }

    fun reset() {
        completedMatches = 0
    }
}
