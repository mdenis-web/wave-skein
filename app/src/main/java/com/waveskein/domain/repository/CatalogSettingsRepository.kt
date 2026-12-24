package com.waveskein.domain.repository

import com.waveskein.domain.model.CatalogSettings

interface CatalogSettingsRepository {
    suspend fun load(): CatalogSettings

    suspend fun save(settings: CatalogSettings)
}
