package com.jootaanim.kidsvideoenglish

import com.google.android.gms.ads.RequestConfiguration
import com.jootaanim.kidsvideoenglish.ui.Ads
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * v1.1.1: the app is for children, so every ad request must be child-directed, under-age-of-consent,
 * and limited to G (general audiences) content.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdsChildSafetyTest {

    @Test
    fun childSafeConfigurationSetsAllThreeRestrictions() {
        val config = Ads.childSafeRequestConfiguration()
        assertEquals(
            RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE,
            config.tagForChildDirectedTreatment
        )
        assertEquals(
            RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE,
            config.tagForUnderAgeOfConsent
        )
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, config.maxAdContentRating)
    }

    @Test
    fun applyChildSafeAdConfigPassesThatConfigurationToMobileAds() {
        Ads.applyChildSafeAdConfig()
        val applied = Ads.appliedConfiguration
        assertNotNull("applyChildSafeAdConfig must record what it passed to MobileAds", applied)
        assertEquals(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE, applied!!.tagForChildDirectedTreatment)
        assertEquals(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE, applied.tagForUnderAgeOfConsent)
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, applied.maxAdContentRating)
    }
}
