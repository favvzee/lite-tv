package com.litetv.launcher

import android.app.Application
import android.os.StrictMode
import com.litetv.launcher.core.data.AppDiscoveryRepository
import com.litetv.launcher.core.data.ArtworkCacheManager
import com.litetv.launcher.core.data.PreferencesStore
import com.litetv.launcher.core.system.AppLaunchHelper

class LiteTvApp : Application() {

    lateinit var preferencesStore: PreferencesStore
        private set

    lateinit var artworkCacheManager: ArtworkCacheManager
        private set

    lateinit var appDiscoveryRepository: AppDiscoveryRepository
        private set

    lateinit var appLaunchHelper: AppLaunchHelper
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .detectLeakedRegistrationObjects()
                    .penaltyLog()
                    .build()
            )
        }
        preferencesStore = PreferencesStore(this)
        artworkCacheManager = ArtworkCacheManager(this)
        appDiscoveryRepository = AppDiscoveryRepository(this, preferencesStore)
        appLaunchHelper = AppLaunchHelper(this)
    }
}
