package com.waveskein.data.hiddenstations

import android.content.Context
import com.waveskein.BuildConfig
import com.waveskein.domain.model.HiddenStations
import kotlinx.serialization.json.Json

/** The list that was published when this version of the app was built. */
class BuiltInHiddenStations(val appVersion: Int, load: () -> HiddenStations) {
    val list: HiddenStations by lazy(load)

    companion object {
        /** The build copies docs/blocked-stations.json here, and a test checks that file. */
        private const val ASSET = "blocked-stations.json"

        fun from(context: Context) = BuiltInHiddenStations(BuildConfig.VERSION_CODE) {
            val json = context.assets.open(ASSET).bufferedReader().use { it.readText() }
            Json.decodeFromString<HiddenStationsDto>(json).toDomain()
        }
    }
}
