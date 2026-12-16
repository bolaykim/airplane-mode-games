package com.airplanemodegames.hub

import android.app.Application
import com.airplanemodegames.ads.AdManager
import com.airplanemodegames.ads.RewardStore
import com.airplanemodegames.i18n.LanguageManager

class AirplaneModeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        LanguageManager.init(this)
        RewardStore.init(this)
        AdManager.init(this)
    }
}
