package com.jootaanim.kidsvideoenglish.ui

import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration

/**
 * Free + AdMob banner only. No in-app billing, no paid app, no "remove ads" product.
 *
 * v1.1.1: the app is used by children, so every ad request is globally limited to child-directed,
 * under-age-of-consent, and G (general audiences) content ratings. This is applied once before
 * MobileAds.initialize so no adult-rated ad can ever be requested.
 */
object Ads {
    // TODO(psdus0331@gmail.com): replace with the real "banner_main" AdMob banner unit ID
    // issued for com.jootaanim.kidsvideoenglish before publishing to Google Play.
    // The ID below is Google's official TEST banner unit ID, safe for development builds.
    const val BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    /** The child-safe global ad request configuration (COPPA / G-rated content). */
    fun childSafeRequestConfiguration(): RequestConfiguration =
        RequestConfiguration.Builder()
            .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
            .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
            .build()

    /** Last configuration passed to [MobileAds.setRequestConfiguration] (checked by unit tests). */
    @Volatile
    var appliedConfiguration: RequestConfiguration? = null
        private set

    /**
     * Applies the child-safe configuration to every ad request. Must be called before
     * `MobileAds.initialize(...)`.
     */
    fun applyChildSafeAdConfig() {
        val config = childSafeRequestConfiguration()
        appliedConfiguration = config
        try {
            MobileAds.setRequestConfiguration(config)
        } catch (_: Throwable) {
            // Ads are optional; the app keeps working even if the ads SDK is unavailable.
        }
    }
}
