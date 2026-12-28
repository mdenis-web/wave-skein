package com.waveskein.data

import com.waveskein.data.appearance.AppearanceStore
import com.waveskein.data.disclaimer.DataStoreDisclaimerRepository
import com.waveskein.data.errorlog.DataStoreErrorLogRepository
import com.waveskein.data.hiddenstations.CachedHiddenStationRepository
import com.waveskein.data.stationfailure.DataStoreStationFailureRepository
import com.waveskein.domain.repository.AlertVoiceRepository
import com.waveskein.domain.repository.AppearanceRepository
import com.waveskein.domain.repository.CacheRepository
import com.waveskein.domain.repository.DisclaimerRepository
import com.waveskein.domain.repository.ErrorLogRepository
import com.waveskein.domain.repository.HiddenStationRepository
import com.waveskein.domain.repository.StationFailureRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Appearance, consent, cache and marks that the app keeps about itself. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceDataModule {
    @Binds
    abstract fun stationFailureRepository(implementation: DataStoreStationFailureRepository): StationFailureRepository

    @Binds
    abstract fun appearanceRepository(implementation: AppearanceStore): AppearanceRepository

    @Binds
    abstract fun alertVoiceRepository(implementation: DataStoreAlertVoiceRepository): AlertVoiceRepository

    @Binds
    abstract fun disclaimerRepository(implementation: DataStoreDisclaimerRepository): DisclaimerRepository

    @Binds
    abstract fun hiddenStationRepository(implementation: CachedHiddenStationRepository): HiddenStationRepository

    @Binds
    abstract fun errorLogRepository(implementation: DataStoreErrorLogRepository): ErrorLogRepository

    @Binds
    abstract fun cacheRepository(implementation: AppCacheRepository): CacheRepository
}
