package com.waveskein.data.catalogcopy

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Streaming

interface CatalogCopyApi {
    /** Made every day by scripts/build-catalog-copy.py of this repository. */
    @Streaming
    @GET("https://mdenis-web.github.io/wave-skein/catalog/stations.jsonl.gz")
    suspend fun load(): ResponseBody
}
