package com.jootaanim.kidsvideoenglish

import android.app.Application
import android.os.Build
import com.google.android.gms.ads.MobileAds
import com.jootaanim.kidsvideoenglish.ui.Ads

class KidsVideoEnglishApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // v1.1.1: child-safe ad configuration (child-directed, under-age-of-consent, G rating) must
        // be set BEFORE MobileAds.initialize so it applies to every ad request in the app.
        Ads.applyChildSafeAdConfig()
        if (!isRobolectric()) {
            try {
                MobileAds.initialize(this) { }
            } catch (t: Throwable) {
                // Ads are optional; the app works without them.
            }
        }
    }

    companion object {
        fun isRobolectric(): Boolean {
            val fp = Build.FINGERPRINT ?: ""
            return fp.contains("robolectric", ignoreCase = true) ||
                "robolectric".equals(Build.MANUFACTURER, ignoreCase = true)
        }
    }
}
